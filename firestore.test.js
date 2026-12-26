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

test("Unauthenticated user cannot read or write any RaatCode collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("topics").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("2026-12-26").set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      minutesStudied: 60,
      targetMinutes: 120,
      penaltyActive: false,
      sessionsCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create and partially update preferences, invalid sound/time rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const prefsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("preferences");

  await assertSucceeds(
    prefsRef.set({
      userId: ALICE_UID,
      alarmHour: 22,
      alarmMinute: 0,
      alarmEnabled: true,
      selectedSound: "BOING",
      penaltyTestOverride: false,
      journeyStartDate: "2026-12-26",
      seeded: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    prefsRef.update({
      alarmHour: 21,
      alarmMinute: 30,
      selectedSound: "HORN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid sound enum
  await assertFails(
    prefsRef.update({
      selectedSound: "INVALID_SOUND",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    prefsRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    prefsRef.update({
      alarmHour: 23,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra ghost field
  await assertFails(
    prefsRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("DailyLogs enforce dateKey match and 120/240 target bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("dailyLogs")
    .doc("2026-12-26");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      minutesStudied: 90,
      targetMinutes: 120,
      penaltyActive: false,
      sessionsCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    logRef.update({
      minutesStudied: 150,
      targetMinutes: 240,
      penaltyActive: true,
      sessionsCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid targetMinutes rejected
  await assertFails(
    logRef.update({
      targetMinutes: 180,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mismatched dateKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("2026-12-25").set({
      userId: ALICE_UID,
      dateKey: "2026-12-24",
      minutesStudied: 0,
      targetMinutes: 120,
      penaltyActive: false,
      sessionsCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Topics, Categories, and Events: owner CRUD succeeds, @DocumentId id key rejected, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const catRef = aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_rust");
  await assertSucceeds(
    catRef.set({
      userId: ALICE_UID,
      name: "Rust",
      colorHex: "#FF9F1C",
      customCategory: true,
      sortOrder: 6,
      createdAt: created,
      updatedAt: created,
    })
  );

  const topicRef = aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("py_day_1");
  await assertSucceeds(
    topicRef.set({
      userId: ALICE_UID,
      title: "Day 1: Python Setup & Print",
      categoryId: "python",
      categoryName: "Python",
      dayNumber: 1,
      notes: "Install Python and run hello world",
      completed: false,
      quizPassed: false,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject storing redundant "id" field alongside @DocumentId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("py_bad").set({
      id: "py_bad",
      userId: ALICE_UID,
      title: "Bad Topic",
      categoryId: "python",
      categoryName: "Python",
      dayNumber: 2,
      notes: "",
      completed: false,
      quizPassed: false,
      sortOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Complete topic with quizPassed and completedAt
  await assertSucceeds(
    topicRef.update({
      completed: true,
      quizPassed: true,
      completedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Event creation
  const eventRef = aliceDb.collection("users").doc(ALICE_UID).collection("events").doc("ev_1");
  await assertSucceeds(
    eventRef.set({
      userId: ALICE_UID,
      name: "Smart India Hackathon",
      eventDate: "2027-01-15",
      eventLink: "https://sih.gov.in",
      imageRef: "",
      notes: "Team registration closes soon",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation checks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("topics").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("topics").doc("py_day_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("events").doc("ev_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_rust").update({
    name: "Hijacked",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Empty subcollection list works for owner
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("topics").get());
});

test("Topics accept codeSnippet and resourceLink within limits and reject oversized fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const topicRef = aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("py_snip_1");

  await assertSucceeds(
    topicRef.set({
      userId: ALICE_UID,
      title: "Day 5: Loops",
      categoryId: "python",
      categoryName: "Python",
      dayNumber: 5,
      notes: "Use range(n) cleanly",
      codeSnippet: "for i in range(5):\n    print(i)",
      resourceLink: "https://docs.python.org/3/tutorial/controlflow.html",
      completed: false,
      quizPassed: false,
      sortOrder: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    topicRef.update({
      codeSnippet: "print('updated')",
      resourceLink: "https://realpython.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Oversized codeSnippet (> 2000) rejected
  await assertFails(
    topicRef.update({
      codeSnippet: "x".repeat(2005),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("QuizHistory enforces owner isolation, valid source enum, and option bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const qRef = aliceDb.collection("users").doc(ALICE_UID).collection("quizHistory").doc("qh_001");

  await assertSucceeds(
    qRef.set({
      userId: ALICE_UID,
      questionId: "q_day1",
      topicHint: "Print",
      question: "What does print(2 ** 3) output?",
      codeSnippet: "print(2 ** 3)",
      options: ["6", "8", "9", "5"],
      correctIndex: 1,
      explanation: "** is exponentiation.",
      selectedIndex: 0,
      answeredCorrectly: false,
      source: "TOPIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner marks mastered via revision
  await assertSucceeds(
    qRef.update({
      selectedIndex: 1,
      answeredCorrectly: true,
      source: "REVISION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid source rejected
  await assertFails(
    qRef.update({
      source: "HACKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizHistory").doc("qh_001").get());
});

test("StudyRooms enforce creator/member scoping, join/sync/nudge/leave actions", async () => {
  const CHARLIE_UID = "charlie_789";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const roomRefAlice = aliceDb.collection("studyRooms").doc("ROOM42");
  const roomRefBob = bobDb.collection("studyRooms").doc("ROOM42");
  const roomRefCharlie = charlieDb.collection("studyRooms").doc("ROOM42");

  // Alice creates room with 1 member (self)
  await assertSucceeds(
    roomRefAlice.set({
      code: "ROOM42",
      name: "Night Owls",
      creatorUid: ALICE_UID,
      memberUids: [ALICE_UID],
      entries: {
        [ALICE_UID]: {
          displayName: "Alice",
          todayMinutes: 60,
          streakDays: 5,
          pythonDone: 10,
          updatedAtMs: Date.now() - 5000,
        },
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Member-scoped list works for Alice, denied for unjoined Charlie
  await assertSucceeds(
    aliceDb.collection("studyRooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("studyRooms").get());

  // Bob looks up room by invite code and joins
  await assertSucceeds(roomRefBob.get());
  await assertSucceeds(
    roomRefBob.update({
      memberUids: [ALICE_UID, BOB_UID],
      [`entries.${BOB_UID}`]: {
        displayName: "Bob",
        todayMinutes: 45,
        streakDays: 3,
        pythonDone: 7,
        updatedAtMs: Date.now() - 1000,
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice updates her own entry via dot path
  await assertSucceeds(
    roomRefAlice.update({
      [`entries.${ALICE_UID}`]: {
        displayName: "Alice",
        todayMinutes: 90,
        streakDays: 5,
        pythonDone: 12,
        updatedAtMs: Date.now() - 800,
      },
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Bob sends funny nudge to Alice
  await assertSucceeds(
    roomRefBob.update({
      nudgeTargetUid: ALICE_UID,
      nudgeSenderName: "Bob",
      nudgeSound: "HORN",
      nudgeToken: "tok_abc123",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Unjoined Charlie cannot nudge or delete
  await assertFails(
    roomRefCharlie.update({
      nudgeTargetUid: ALICE_UID,
      nudgeSenderName: "Charlie",
      nudgeSound: "RONA",
      nudgeToken: "tok_evil",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(roomRefBob.delete());

  // Bob leaves room
  await assertSucceeds(
    roomRefBob.update({
      memberUids: [ALICE_UID],
      entries: {
        [ALICE_UID]: {
          displayName: "Alice",
          todayMinutes: 90,
          streakDays: 5,
          pythonDone: 12,
          updatedAtMs: Date.now() - 400,
        },
      },
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Creator Alice can delete room
  await assertSucceeds(roomRefAlice.delete());
});
