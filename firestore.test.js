const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_upsc_01";
const BOB_UID = "bob_upsc_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write any user profile, attempts, or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("attempts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Owner can create and update UserProfile; cross-user and ghost-field writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      email: "aarav@example.com",
      preferredLanguage: "Hindi",
      targetExamYear: 2027,
      streakDays: 1,
      totalAnswered: 0,
      totalCorrect: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "Tamil",
      totalAnswered: 5,
      totalCorrect: 4,
      streakDays: 2,
      lastPracticeDate: "2026-12-22",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "English",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject totalCorrect > totalAnswered
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalAnswered: 2,
      totalCorrect: 5,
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
});

test("Owner can create and list PYQ attempts; cross-user and invalid year/option rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attempts").doc("pyq_2024_01").set({
      userId: ALICE_UID,
      questionId: "pyq_2024_01",
      year: 2024,
      subject: "Polity",
      selectedOption: 2,
      correctOption: 2,
      correct: true,
      practiceDate: "2026-12-22",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("attempts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("attempts").get());

  // Invalid year outside 2001-2025
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attempts").doc("pyq_1990_01").set({
      userId: ALICE_UID,
      questionId: "pyq_1990_01",
      year: 1990,
      subject: "History",
      selectedOption: 0,
      correctOption: 1,
      correct: false,
      practiceDate: "2026-12-22",
      createdAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attempts").doc("pyq_2023_02").set({
      id: "pyq_2023_02",
      userId: ALICE_UID,
      questionId: "pyq_2023_02",
      year: 2023,
      subject: "Economy",
      selectedOption: 1,
      correctOption: 1,
      correct: true,
      practiceDate: "2026-12-22",
      createdAt: now,
    })
  );
});

test("Owner can manage bookmarks and translations; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("art_pib_01").set({
      userId: ALICE_UID,
      itemType: "ARTICLE",
      title: "Union Cabinet approves National Green Hydrogen Mission Phase II",
      summary: "Key incentive targets and export hubs relevant to GS III.",
      source: "PIB",
      gsPaper: "GS III",
      articleUrl: "https://pib.gov.in",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("art_pib_01").update({
      translatedText: "केंद्रीय मंत्रिमंडल ने राष्ट्रीय हरित हाइड्रोजन मिशन चरण II को मंजूरी दी।",
      translatedLang: "Hindi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("art_pib_01").delete());
});
