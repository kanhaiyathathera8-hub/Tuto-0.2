const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      level: "BEGINNER",
      dailyGoalMinutes: 15,
      streakDays: 0,
      totalXp: 0,
      completedLessons: 0,
      totalMinutes: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update UserProfile; shadow fields & cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      level: "BEGINNER",
      dailyGoalMinutes: 15,
      streakDays: 1,
      lastPracticeDay: "2026-12-14",
      totalXp: 50,
      completedLessons: 1,
      totalMinutes: 10,
      weeklyMinutes: [10, 0, 0, 0, 0, 0, 0],
      weakTopics: ["Tenses"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: "INTERMEDIATE",
      totalXp: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      level: "BEGINNER",
      dailyGoalMinutes: 15,
      streakDays: 0,
      totalXp: 0,
      completedLessons: 0,
      totalMinutes: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalXp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("ChatSessions and Messages enforce ownership, schema, and @DocumentId exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chatSessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        title: "Daily Grammar Help",
        topic: "Grammar",
        lastMessage: "Let's practice past tense",
        messageCount: 1,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject @DocumentId `id` field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chatSessions")
      .doc("sess_bad")
      .set({
        id: "sess_bad",
        userId: ALICE_UID,
        title: "Bad Session",
        messageCount: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chatSessions")
      .doc("sess_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Mera sentence check karo: I am go to market.",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chatSessions")
      .doc("sess_1")
      .collection("messages")
      .get()
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chatSessions")
      .doc("sess_1")
      .collection("messages")
      .get()
  );
});

test("Vocabulary, TestResults, and LessonProgress enforce owner isolation and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("word_1")
      .set({
        userId: ALICE_UID,
        word: "Eloquent",
        phonetic: "/ˈel.ə.kwənt/",
        partOfSpeech: "Adjective",
        englishMeaning: "Fluent or persuasive in speaking or writing",
        hindiMeaning: "वाक्पटु / प्रभावशाली बोलने वाला",
        exampleSentence: "She gave an eloquent speech.",
        level: "INTERMEDIATE",
        mastered: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("word_1")
      .update({
        mastered: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testResults")
      .doc("res_1")
      .set({
        userId: ALICE_UID,
        topic: "Tenses",
        level: "BEGINNER",
        score: 4,
        totalQuestions: 5,
        percentage: 80,
        weakArea: "Future Perfect",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessonProgress")
      .doc("lesson_beginner_1")
      .set({
        userId: ALICE_UID,
        moduleId: "beginner",
        title: "Beginner Greetings & Introductions",
        level: "BEGINNER",
        completed: true,
        score: 100,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testResults")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .get()
  );
});
