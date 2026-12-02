#!/usr/bin/env python3
"""
Self-healing CI/CD auto-fix script for FluentPath.
Parses Kotlin/Gradle compilation errors from build.log, sends implicated files
to Gemini (gemini-2.5-flash), and applies the returned JSON file fixes in place.
Uses Python standard library only.
"""

from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

GEMINI_ENDPOINT = (
    "https://generativelanguage.googleapis.com/v1beta/models/"
    "gemini-2.5-flash:generateContent"
)

ALLOWED_EXTENSIONS = {".kt", ".java", ".kts", ".xml", ".toml", ".pro", ".json"}
EXCLUDED_DIR_PARTS = {".git", ".github", ".gradle", "build", ".kotlin"}
MAX_FILES = 8
MAX_LOG_CHARS = 14000
MAX_FILE_CHARS = 45000

FILE_ERROR_PATTERNS = [
    # e: file:///.../path/File.kt:12:34 ...  or  e: /.../File.kt: (12, 34): ...
    re.compile(r"(?:^|\s)e:\s*(?:file://)?([^\s:]+\.(?:kt|java|gradle\.kts|kts))(?::\s*\(?\d+|\b)"),
    # Build file '/.../app/build.gradle.kts' line: 42
    re.compile(r"Build file '([^']+\.(?:gradle\.kts|kts|gradle))'"),
    # Script compilation error(s) in file '/.../app/build.gradle.kts'
    re.compile(r"in file '([^']+\.(?:kt|kts|gradle\.kts))'"),
    # Generic Kotlin/Java/XML path with line number e.g. app/src/main/.../Foo.kt:15:9
    re.compile(r"((?:[A-Za-z0-9_.-]+/)+[A-Za-z0-9_.-]+\.(?:kt|java|gradle\.kts|kts|xml)):\d+"),
]

ERROR_LINE_PATTERN = re.compile(
    r"(^e:\s|FAILURE:|^\* What went wrong:|Build file |Script compilation|"
    r"Unresolved reference|Type mismatch|Expecting |Syntax error|"
    r"Compilation error|Execution failed for task|^> )",
    re.IGNORECASE,
)


def resolve_repo_file(raw_path: str, repo_root: Path) -> Path | None:
    cleaned = urllib.parse.unquote(raw_path.strip())
    if cleaned.startswith("file://"):
        cleaned = cleaned[len("file://") :]

    # Normalize Windows-style or repeated slashes if any
    cleaned = cleaned.replace("\\", "/")
    repo_root_resolved = repo_root.resolve()

    candidates: list[Path] = []
    raw_p = Path(cleaned)
    if raw_p.is_absolute():
        candidates.append(raw_p)
        # Try stripping CI workspace prefix (e.g., /home/runner/work/Repo/Repo/app/...)
        repo_posix = repo_root_resolved.as_posix().rstrip("/") + "/"
        if cleaned.startswith(repo_posix):
            candidates.append(repo_root_resolved / cleaned[len(repo_posix) :])
        for marker in ("/app/", "/gradle/", "/buildSrc/", "/settings.gradle.kts", "/build.gradle.kts"):
            idx = cleaned.find(marker)
            if idx != -1:
                candidates.append(repo_root_resolved / cleaned[idx + 1 :])
    else:
        candidates.append(repo_root_resolved / cleaned.lstrip("./"))

    for cand in candidates:
        try:
            resolved = cand.resolve()
        except OSError:
            continue
        if not resolved.exists() or not resolved.is_file():
            continue
        try:
            rel = resolved.relative_to(repo_root_resolved)
        except ValueError:
            continue
        if any(part in EXCLUDED_DIR_PARTS for part in rel.parts):
            continue
        if resolved.suffix not in ALLOWED_EXTENSIONS and not resolved.name.endswith(".gradle.kts"):
            continue
        return resolved
    return None


def extract_implicated_files(log_text: str, repo_root: Path) -> list[Path]:
    found: list[Path] = []
    seen: set[Path] = set()
    for line in log_text.splitlines():
        for pattern in FILE_ERROR_PATTERNS:
            for match in pattern.finditer(line):
                resolved = resolve_repo_file(match.group(1), repo_root)
                if resolved and resolved not in seen:
                    seen.add(resolved)
                    found.append(resolved)
                    if len(found) >= MAX_FILES:
                        return found
    return found


def extract_error_context(log_text: str) -> str:
    lines = log_text.splitlines()
    selected_indices: set[int] = set()

    for idx, line in enumerate(lines):
        if ERROR_LINE_PATTERN.search(line):
            start = max(0, idx - 1)
            end = min(len(lines), idx + 4)
            for j in range(start, end):
                selected_indices.add(j)

    if not selected_indices:
        # Fall back to tail of log if no specific markers matched
        snippet = "\n".join(lines[-120:])
        return snippet[-MAX_LOG_CHARS:]

    blocks: list[str] = []
    prev = -2
    for idx in sorted(selected_indices):
        if idx > prev + 1 and blocks:
            blocks.append("...")
        blocks.append(lines[idx])
        prev = idx

    joined = "\n".join(blocks)
    if len(joined) > MAX_LOG_CHARS:
        joined = joined[:MAX_LOG_CHARS] + "\n...[truncated]"
    return joined


def call_gemini(prompt: str, api_key: str) -> str:
    payload = {
        "contents": [{"role": "user", "parts": [{"text": prompt}]}],
        "generationConfig": {
            "temperature": 0.1,
            "responseMimeType": "application/json",
        },
    }
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        GEMINI_ENDPOINT,
        data=data,
        method="POST",
        headers={
            "Content-Type": "application/json",
            "x-goog-api-key": api_key,
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            body = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        detail = err.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"Gemini HTTP {err.code}: {detail}") from err
    except urllib.error.URLError as err:
        raise RuntimeError(f"Gemini network error: {err.reason}") from err

    candidates = body.get("candidates") or []
    if not candidates:
        raise RuntimeError(f"Gemini returned no candidates: {body}")

    parts = candidates[0].get("content", {}).get("parts", [])
    text_chunks = [p.get("text", "") for p in parts if isinstance(p, dict)]
    raw_text = "".join(text_chunks).strip()
    if not raw_text:
        raise RuntimeError("Gemini returned empty text response.")
    return raw_text


def parse_json_response(raw_text: str) -> dict:
    cleaned = raw_text.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
        cleaned = re.sub(r"\s*```$", "", cleaned)
    return json.loads(cleaned)


def main() -> int:
    api_key = os.environ.get("GEMINI_API_KEY", "").strip()
    if not api_key:
        print("❌ GEMINI_API_KEY is missing or empty.", file=sys.stderr)
        return 1

    log_path = Path(sys.argv[1] if len(sys.argv) > 1 else os.environ.get("BUILD_LOG_PATH", "build.log"))
    if not log_path.exists():
        print(f"❌ Build log not found: {log_path}", file=sys.stderr)
        return 1

    repo_root = Path.cwd().resolve()
    log_text = log_path.read_text(encoding="utf-8", errors="replace")

    implicated_files = extract_implicated_files(log_text, repo_root)
    if not implicated_files:
        print("❌ Could not locate any Kotlin/Gradle source files in build.log errors.", file=sys.stderr)
        return 1

    error_summary = extract_error_context(log_text)
    file_sections: list[str] = []
    allowed_rel_paths: set[str] = set()

    for file_path in implicated_files:
        rel_path = file_path.relative_to(repo_root).as_posix()
        content = file_path.read_text(encoding="utf-8", errors="replace")
        if len(content) > MAX_FILE_CHARS:
            print(f"⚠️ Skipping oversized file ({len(content)} chars): {rel_path}")
            continue
        allowed_rel_paths.add(rel_path)
        file_sections.append(f"=== FILE: {rel_path} ===\n{content}\n=== END FILE ===")

    if not allowed_rel_paths:
        print("❌ No readable implicated files within size limits.", file=sys.stderr)
        return 1

    prompt = (
        "You are an expert Android (Kotlin / Jetpack Compose / Gradle Kotlin DSL) build-fix engineer.\n"
        "The Android release build failed with the compiler/build errors below.\n"
        "Fix ONLY the build/compilation errors in the provided files while preserving all existing "
        "features, package names, imports that are valid, and business logic.\n\n"
        "STRICT OUTPUT REQUIREMENT:\n"
        "Return ONLY valid JSON matching this exact schema:\n"
        '{"files": [{"path": "relative/path/from/repo/root", "content": "complete fixed file text"}]}\n'
        "- Only include files that actually need changes.\n"
        "- Each `content` must be the FULL file content (never truncate or use placeholders).\n"
        "- Only modify paths from the provided files.\n\n"
        f"BUILD ERRORS:\n{error_summary}\n\n"
        "IMPLICATED FILES:\n" + "\n\n".join(file_sections)
    )

    print(f"🔍 Implicated files ({len(allowed_rel_paths)}): {', '.join(sorted(allowed_rel_paths))}")
    print("🤖 Requesting automated fix from Gemini (gemini-2.5-flash)...")

    raw_response = call_gemini(prompt, api_key)
    parsed = parse_json_response(raw_response)

    files_out = parsed.get("files")
    if not isinstance(files_out, list) or not files_out:
        print("❌ Gemini response did not contain a non-empty 'files' array.", file=sys.stderr)
        return 1

    updated_count = 0
    for entry in files_out:
        if not isinstance(entry, dict):
            continue
        rel = str(entry.get("path", "")).strip().lstrip("./").replace("\\", "/")
        new_content = entry.get("content")
        if not rel or not isinstance(new_content, str) or not new_content.strip():
            continue

        target = resolve_repo_file(rel, repo_root)
        if target is None:
            print(f"⚠️ Ignoring unsafe or non-existent target path from AI: {rel}")
            continue
        target_rel = target.relative_to(repo_root).as_posix()
        if target_rel not in allowed_rel_paths:
            print(f"⚠️ Ignoring unrequested file path from AI: {target_rel}")
            continue

        if not new_content.endswith("\n"):
            new_content += "\n"
        target.write_text(new_content, encoding="utf-8")
        print(f"✅ Applied AI fix to: {target_rel}")
        updated_count += 1

    if updated_count == 0:
        print("❌ No valid files were updated.", file=sys.stderr)
        return 1

    print(f"🎉 Updated {updated_count} file(s) successfully.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
