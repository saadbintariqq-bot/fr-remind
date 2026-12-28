const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_fr_123";
const BOB_UID = "bob_fr_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("leads").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("capturedChats").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("connectedApps").get());
});

test("Owner can create, update, list, and delete reminders matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const remRef = aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1");

  await assertSucceeds(
    remRef.set({
      userId: ALICE_UID,
      clientName: "Apex Studio",
      title: "Send UI design quotation",
      notes: "Requested via WhatsApp",
      category: "QUOTATION",
      priority: "HIGH",
      status: "PENDING",
      sourceApp: "WhatsApp",
      dueAtMillis: Date.now() + 3600000,
      amountLabel: "$1,500",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    remRef.update({
      status: "DONE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_2").set({
      id: "rem_2",
      userId: ALICE_UID,
      clientName: "Bad",
      title: "Extra id field",
      category: "PAYMENT",
      priority: "HIGH",
      status: "PENDING",
      sourceApp: "WhatsApp",
      dueAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    remRef.update({
      status: "PENDING",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject invalid enum
  await assertFails(
    remRef.update({
      category: "INVALID_CAT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List own subcollection
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get());

  // Cross-user read & write must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({ status: "DONE" }));

  // Delete own
  await assertSucceeds(remRef.delete());
});

test("Owner can manage leads, capturedChats, and connectedApps with strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Lead
  const leadRef = aliceDb.collection("users").doc(ALICE_UID).collection("leads").doc("lead_1");
  await assertSucceeds(
    leadRef.set({
      userId: ALICE_UID,
      name: "Nova Commerce",
      phone: "+923001234567",
      sourceApp: "WhatsApp",
      projectSummary: "Need Shopify redesign before Friday",
      priority: "HIGH",
      potentialScore: 92,
      stage: "HOT",
      pendingAction: "Send quotation ($2,200)",
      suggestedReply: "Hi! Sharing the detailed quote shortly.",
      lastMessageSnippet: "Can you share pricing today?",
      dealValueLabel: "$2,200",
      nextFollowUpMillis: Date.now() + 7200000,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Reject score > 100
  await assertFails(leadRef.update({ potentialScore: 150, updatedAt: new Date(Date.now() - 1000) }));

  // CapturedChat
  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("capturedChats").doc("chat_1");
  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      senderName: "Nova Commerce",
      sourceApp: "WhatsApp",
      messageText: "Hey, please send quotation for the landing page.",
      capturedAtMillis: Date.now() - 1000,
      analyzed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    chatRef.update({
      analyzed: true,
      aiSummary: "High-intent lead requesting quotation",
      aiScore: 90,
      aiPriority: "HIGH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // ConnectedApp
  const appRef = aliceDb.collection("users").doc(ALICE_UID).collection("connectedApps").doc("com.whatsapp");
  await assertSucceeds(
    appRef.set({
      userId: ALICE_UID,
      packageName: "com.whatsapp",
      displayName: "WhatsApp",
      enabled: true,
      category: "Messaging",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(appRef.update({ enabled: false, updatedAt: new Date(Date.now() - 1000) }));

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("leads").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("capturedChats").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("connectedApps").get());
});
