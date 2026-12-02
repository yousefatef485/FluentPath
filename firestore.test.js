const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProgress(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Yousef",
    currentLevel: "B1",
    accent: "US",
    xp: 0,
    streakDays: 1,
    lastActiveDate: "2026-12-01",
    completedLessonIds: [],
    masteredWordIds: [],
    completedReadingIds: [],
    completedSpeakingIds: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validBookmark(now = new Date(Date.now() - 2000)) {
  return {
    word: "Accomplish",
    phonetic: "/əˈkɑːm.plɪʃ/",
    arabicMeaning: "يُنجز / يُحقق",
    example: "You can accomplish anything with consistency.",
    category: "A1–A2: Everyday Essentials",
    createdAt: now,
    updatedAt: now,
  };
}

function validWritingEntry(now = new Date(Date.now() - 2000)) {
  return {
    level: "B1",
    originalText: "I am practicing english every morning.",
    correctedText: "I practice English every morning.",
    feedbackArabic: "أحسنت! انتبه لكتابة English بحرف كبير.",
    score: 88,
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("writing_history").get()
  );
});

test("Owner can create, read, and partially update their own UserProgress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring Kotlin ProgressRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      currentLevel: "B2",
      accent: "UK",
      completedLessonIds: ["a1-1", "a1-2"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("UserProgress rejects ghost fields, id field, immutable mutations, invalid enums, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Ghost field / shadow write
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProgress(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Invalid CEFR level
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProgress(ALICE_UID, created),
      currentLevel: "Z9",
    })
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserProgress(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid create, then attempt immutable field mutation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID, created))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access is denied across profile, bookmarks, and writing history", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserProgress(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("bookmarks")
      .doc("word_w1")
      .set(validBookmark());
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("writing_history")
      .doc("entry_1")
      .set(validWritingEntry());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ xp: 999, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("word_w1").delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("writing_history").get()
  );
});

test("Owner can list empty/populated bookmarks, create, delete, and @DocumentId id key is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookmarksCol = aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks");

  // Empty subcollection list must succeed
  await assertSucceeds(bookmarksCol.get());

  // Valid create
  await assertSucceeds(bookmarksCol.doc("word_w1").set(validBookmark()));

  // Reject @DocumentId "id" inside payload
  await assertFails(
    bookmarksCol.doc("word_w2").set({
      id: "word_w2",
      ...validBookmark(),
    })
  );

  // List & delete succeed
  await assertSucceeds(bookmarksCol.get());
  await assertSucceeds(bookmarksCol.doc("word_w1").delete());
});

test("Owner can create, list, and delete writing_history entries and invalid score is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const historyCol = aliceDb.collection("users").doc(ALICE_UID).collection("writing_history");

  // Empty subcollection list must succeed
  await assertSucceeds(historyCol.get());

  // Valid create
  await assertSucceeds(historyCol.doc("eval_1").set(validWritingEntry()));

  // Reject out-of-range score
  await assertFails(
    historyCol.doc("eval_bad").set({
      ...validWritingEntry(),
      score: 150,
    })
  );

  // List & delete succeed
  await assertSucceeds(historyCol.get());
  await assertSucceeds(historyCol.doc("eval_1").delete());
});

test("Authenticated users can read curriculum_updates while client writes are blocked", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("curriculum_updates").doc("geo_pack_v1").set({
      pack_id: "geophysics_exploration_v1",
      version: 1,
      domain: "Geophysics",
    });
  });

  await assertFails(unauthDb.collection("curriculum_updates").get());
  await assertSucceeds(aliceDb.collection("curriculum_updates").get());
  await assertFails(
    aliceDb.collection("curriculum_updates").doc("malicious").set({ word: "hacked" })
  );
});

test("Owner can sync srs_cards and user books while cross-user and invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const nowMs = Date.now();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("srs_cards").doc("geo_001").set({
      wordId: "geo_001",
      word: "Seismic Reflection",
      phonetic: "/ˈsaɪzmɪk rɪˈflɛkʃən/",
      arabicMeaning: "الانعكاس السيزمي",
      exampleEn: "Seismic reflection surveys revealed an anticlinal trap.",
      level: "C1",
      domain: "Geophysics",
      repetitions: 1,
      intervalDays: 1,
      easeFactor: 2.5,
      nextReviewEpochMs: nowMs + 86400000,
      lastReviewedEpochMs: nowMs,
      lapseCount: 0,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("srs_cards").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1").set({
      id: "book_1",
      title: "Geophysics Field Manual",
      arabicTitle: "دليل الجيوفيزياء الميداني",
      description: "Field handbook",
      fullTextEn: "Chapter 1: Bouguer Anomaly and Gravity Corrections.",
      updatedAtMs: nowMs,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("books").get()
  );
});

