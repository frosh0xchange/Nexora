const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nexora_123";
const BOB_UID = "bob_nexora_456";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized task",
        notes: "",
        category: "Work",
        priority: "HIGH",
        completed: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("User profile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Vance",
      roleTitle: "AI Architect",
      defaultAiTone: "Balanced",
      compactMode: false,
      aiQueriesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roleTitle: "Principal Strategist",
      defaultAiTone: "Executive",
      aiQueriesCount: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Tasks subcollection: Kotlin payloads, partial update, @DocumentId guard & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Architect Nexora Dashboard",
        notes: "Include telemetry widget",
        category: "Build",
        priority: "HIGH",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject @DocumentId `id` field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_2")
      .set({
        id: "task_2",
        userId: ALICE_UID,
        title: "Invalid extra id",
        notes: "",
        category: "Work",
        priority: "LOW",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_3")
      .set({
        userId: ALICE_UID,
        title: "Future timestamp",
        notes: "",
        category: "Work",
        priority: "LOW",
        completed: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Owner list succeeds, cross-user list/get fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .get()
  );
});

test("Transactions, Documents, AI Messages, Activities: valid creates and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Finance transaction
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        title: "Cloud Compute",
        category: "Software",
        txType: "EXPENSE",
        amountCents: 4900,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject negative or zero amountCents
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad")
      .set({
        userId: ALICE_UID,
        title: "Bad amount",
        category: "Software",
        txType: "EXPENSE",
        amountCents: 0,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Workspace Document
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("documents")
      .doc("doc_1")
      .set({
        userId: ALICE_UID,
        title: "Kotlin Coroutines Guide",
        content: "Structured concurrency ensures safe cancellation.",
        workspace: "STUDY",
        tag: "Android",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // AI Message (append-only: update must fail)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Summarize my Q4 priorities",
        mode: "Strategy",
        createdAt: ts,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_messages")
      .doc("msg_1")
      .update({ text: "Tampered" })
  );

  // Activity Entry
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .set({
        userId: ALICE_UID,
        module: "Assistant",
        summary: "Generated strategic brief",
        createdAt: ts,
      })
  );

  // Cross-user isolation check
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("documents").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("AI Conversations, nested messages, savings goal, and SAVINGS transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // User profile with savingsGoalCents
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Vance",
      roleTitle: "Strategist",
      defaultAiTone: "Balanced",
      compactMode: false,
      aiQueriesCount: 0,
      savingsGoalCents: 150000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // SAVINGS transaction
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("sav_1")
      .set({
        userId: ALICE_UID,
        title: "Emergency Vault Deposit",
        category: "Savings",
        txType: "SAVINGS",
        amountCents: 50000,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // AI Conversation create & update
  const convRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("conversations")
    .doc("conv_1");

  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Q4 Architecture Review",
      mode: "Strategy",
      lastMessagePreview: "Let's review service boundaries",
      messageCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    convRef.collection("messages").doc("m_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Let's review service boundaries",
      mode: "Strategy",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    convRef.update({
      lastMessagePreview: "Suggested clean modular separation.",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user conversation isolation
  await assertFails(convRef.collection("messages").doc("m_1").update({ text: "Edit" }));
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .get()
  );
});
