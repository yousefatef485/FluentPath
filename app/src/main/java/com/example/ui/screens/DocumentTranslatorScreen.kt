package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.TranslationEngineManager
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishText
import com.example.ui.theme.AppThemedCard
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class TranslatedDocSection(
    val sourceEn: String,
    val translatedAr: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentTranslatorScreen(
    translationEngine: TranslationEngineManager,
    onOpenInAudioReader: (title: String, bodyEn: String, bodyAr: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fileName by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusMessage by remember { mutableStateOf("اختر ملف Word (.docx) أو PowerPoint (.pptx) أو Excel (.xlsx) أو PDF / EPUB / SRT / TXT لترجمته مع الحفاظ على التنسيق.") }
    var sections by remember { mutableStateOf<List<TranslatedDocSection>>(emptyList()) }
    var outputFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            progress = 0.05f
            sections = emptyList()
            outputFile = null
            scope.launch {
                val displayName = resolveDisplayName(context, uri)
                fileName = displayName
                val ext = displayName.substringAfterLast('.', "").lowercase()
                statusMessage = "جاري تحليل وترجمة $displayName ..."

                val result = runCatching {
                    translateDocumentUri(
                        context = context,
                        uri = uri,
                        ext = ext,
                        fileName = displayName,
                        translationEngine = translationEngine,
                        onProgress = { progress = it }
                    )
                }

                isProcessing = false
                result.onSuccess { (items, outFile) ->
                    sections = items
                    outputFile = outFile
                    progress = 1f
                    statusMessage = "تمت الترجمة بنجاح (${items.size} مقطع). يمكنك القراءة الصوتية أو تصدير الملف المترجم."
                }.onFailure { err ->
                    statusMessage = "تعذر معالجة الملف: ${err.localizedMessage ?: "تنسيق غير مدعوم"}"
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مترجم المستندات الذكي", fontWeight = FontWeight.Bold)
                        Text("PDF · DOCX · PPTX · XLSX · EPUB · SRT · TXT", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("doc_translator_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (fileName.isBlank()) "لم يتم اختيار ملف بعد" else fileName, fontWeight = FontWeight.Bold)
                            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (isProcessing) {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }

                    Button(
                        onClick = {
                            picker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/epub+zip",
                                    "text/plain",
                                    "application/x-subrip",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("doc_pick_file_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار مستند للترجمة (SAF الآمن)")
                    }

                    if (sections.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val fullEn = sections.joinToString("\n\n") { it.sourceEn }
                                    val fullAr = sections.joinToString("\n\n") { it.translatedAr }
                                    onOpenInAudioReader(fileName.ifBlank { "Translated Doc" }, fullEn, fullAr)
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("doc_open_reader_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("القارئ الصوتي", style = MaterialTheme.typography.labelMedium)
                            }
                            outputFile?.let { file ->
                                FilledTonalButton(
                                    onClick = { shareGeneratedFile(context, file) },
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("doc_share_btn")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("مشاركة الملف", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sections) { sec ->
                    AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EnglishText(sec.sourceEn, style = MaterialTheme.typography.bodyMedium)
                            ArabicTextBlock(sec.translatedAr, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) return c.getString(0).orEmpty().ifBlank { "document.txt" }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"
}

private fun shareGeneratedFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val mime = when (file.extension.lowercase()) {
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        else -> "text/plain"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة المستند المترجم"))
}

private suspend fun translateDocumentUri(
    context: Context,
    uri: Uri,
    ext: String,
    fileName: String,
    translationEngine: TranslationEngineManager,
    onProgress: (Float) -> Unit
): Pair<List<TranslatedDocSection>, File> = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "translated_docs").apply { mkdirs() }
    val baseName = fileName.substringBeforeLast('.')

    when (ext) {
        "docx", "pptx", "xlsx" -> {
            val xmlTargets = when (ext) {
                "docx" -> { p: String -> p == "word/document.xml" }
                "pptx" -> { p: String -> p.startsWith("ppt/slides/slide") && p.endsWith(".xml") }
                else -> { p: String -> p == "xl/sharedStrings.xml" }
            }
            val tagName = when (ext) {
                "docx" -> "w:t"
                "pptx" -> "a:t"
                else -> "t"
            }
            val collected = mutableListOf<TranslatedDocSection>()
            val outFile = File(exportDir, "${baseName}_ar.$ext")

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Cannot read Office archive")

            val regex = Regex("<($tagName)(?:\\s[^>]*)?>([^<]+)</$tagName>")
            val entries = mutableListOf<Pair<String, ByteArray>>()
            ZipInputStream(rawBytes.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val content = zis.readBytes()
                        entries.add(entry.name to content)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                entries.forEachIndexed { idx, (name, bytes) ->
                    onProgress((idx + 1f) / entries.size.coerceAtLeast(1))
                    if (xmlTargets(name)) {
                        val xml = bytes.toString(Charsets.UTF_8)
                        val sb = StringBuilder()
                        var lastEnd = 0
                        for (m in regex.findAll(xml)) {
                            sb.append(xml, lastEnd, m.range.first)
                            val orig = m.groupValues[2]
                            val trimmed = orig.trim()
                            val replaced = if (trimmed.length >= 2 && trimmed.any { it.isLetter() }) {
                                val ar = translationEngine.translateEnToAr(trimmed, preferContextualAi = false)
                                if (collected.size < 80) collected.add(TranslatedDocSection(trimmed, ar))
                                xmlEscape(ar)
                            } else orig
                            val openTagEnd = xml.indexOf('>', m.range.first) + 1
                            sb.append(xml, m.range.first, openTagEnd)
                            sb.append(replaced)
                            sb.append("</$tagName>")
                            lastEnd = m.range.last + 1
                        }
                        sb.append(xml, lastEnd, xml.length)
                        zos.putNextEntry(ZipEntry(name))
                        zos.write(sb.toString().toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                    } else {
                        zos.putNextEntry(ZipEntry(name))
                        zos.write(bytes)
                        zos.closeEntry()
                    }
                }
            }
            collected to outFile
        }

        "pdf" -> {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val collected = mutableListOf<TranslatedDocSection>()
            val outFile = File(exportDir, "${baseName}_ar.pdf")
            val pdfOut = PdfDocument()

            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val maxPages = renderer.pageCount.coerceAtMost(20)
                    for (i in 0 until maxPages) {
                        onProgress((i + 1f) / maxPages.coerceAtLeast(1))
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 1.5f).toInt().coerceAtLeast(600),
                                (page.height * 1.5f).toInt().coerceAtLeast(800),
                                Bitmap.Config.ARGB_8888
                            )
                            val c = Canvas(bmp)
                            c.drawColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val ocrText = runCatching {
                                recognizer.process(InputImage.fromBitmap(bmp, 0)).await().text
                            }.getOrDefault("").trim()
                            bmp.recycle()

                            if (ocrText.isNotBlank()) {
                                val arText = translationEngine.translateEnToAr(ocrText.take(2200), preferContextualAi = true)
                                collected.add(TranslatedDocSection(ocrText, arText))
                                writeArabicPdfPage(pdfOut, i + 1, arText)
                            }
                        }
                    }
                }
            }
            runCatching { recognizer.close() }
            FileOutputStream(outFile).use { pdfOut.writeTo(it) }
            pdfOut.close()
            collected to outFile
        }

        "epub" -> {
            val htmlTagRegex = Regex("<[^>]+>")
            val chunks = mutableListOf<String>()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && (entry.name.endsWith(".xhtml") || entry.name.endsWith(".html"))) {
                            val plain = zis.readBytes().toString(Charsets.UTF_8)
                                .replace(htmlTagRegex, " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                            if (plain.length > 40) chunks.add(plain.take(1500))
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            val limited = chunks.take(20)
            val sections = limited.mapIndexed { idx, txt ->
                onProgress((idx + 1f) / limited.size.coerceAtLeast(1))
                TranslatedDocSection(txt, translationEngine.translateEnToAr(txt, preferContextualAi = false))
            }
            val outFile = File(exportDir, "${baseName}_ar.txt")
            outFile.writeText(sections.joinToString("\n\n") { "${it.sourceEn}\n→ ${it.translatedAr}" })
            sections to outFile
        }

        else -> { // .srt / .txt
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val blocks = raw.split(Regex("\\r?\\n\\r?\\n")).map { it.trim() }.filter { it.isNotBlank() }.take(60)
            val sections = blocks.mapIndexed { idx, blk ->
                onProgress((idx + 1f) / blocks.size.coerceAtLeast(1))
                val lines = blk.lines()
                if (ext == "srt" && lines.size >= 3 && lines[1].contains("-->")) {
                    val spoken = lines.drop(2).joinToString(" ")
                    val ar = translationEngine.translateEnToAr(spoken, preferContextualAi = false)
                    TranslatedDocSection(spoken, "${lines[0]}\n${lines[1]}\n$ar")
                } else {
                    TranslatedDocSection(blk, translationEngine.translateEnToAr(blk, preferContextualAi = false))
                }
            }
            val outFile = File(exportDir, "${baseName}_ar.$ext")
            outFile.writeText(sections.joinToString("\n\n") { it.translatedAr })
            sections to outFile
        }
    }
}

private fun writeArabicPdfPage(pdf: PdfDocument, pageNumber: Int, arabicText: String) {
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
    val page = pdf.startPage(pageInfo)
    val canvas = page.canvas
    canvas.drawColor(AndroidColor.WHITE)

    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        textSize = 14f
    }
    val layout = StaticLayout.Builder.obtain(arabicText, 0, arabicText.length, paint, 515)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(4f, 1.25f)
        .build()

    canvas.save()
    canvas.translate(40f, 44f)
    layout.draw(canvas)
    canvas.restore()
    pdf.finishPage(page)
}

private fun xmlEscape(text: String): String = text
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
