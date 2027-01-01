const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettings(userId, now) {
  return {
    userId,
    selectedModel: "gemini-4-hydrogen",
    companionModeEnabled: false,
    desktopBaseUrl: "",
    autoSpeakResponses: true,
    speechRate: 1.0,
    speechPitch: 1.0,
    avatarDensity: "balanced",
    avatarGlowIntensity: 0.8,
    themeAccent: "cyan",
    contextWindowTurns: 12,
    activityLoggingEnabled: true,
    languageCode: "en-US",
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

test("Unauthenticated users cannot read or write any ROXY AI collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(db.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "Hello Roxy",
      modelUsed: "gemini-4-hydrogen",
      sourceMode: "cloud_gemini",
      createdAt: now,
    })
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("permissions").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("activity_logs").get());
});

test("Messages: owner can create, list, delete; cannot spoof id, mutate, or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Empty list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("messages").get());

  // Valid create payload (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "What is my schedule?",
      modelUsed: "user",
      sourceMode: "cloud_gemini",
      createdAt: now,
    })
  );

  // Reject ghost field / @DocumentId `id`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      id: "msg_2",
      userId: ALICE_UID,
      role: "user",
      content: "Extra ID",
      modelUsed: "user",
      sourceMode: "cloud_gemini",
      createdAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_future").set({
      userId: ALICE_UID,
      role: "user",
      content: "Future timestamp",
      modelUsed: "user",
      sourceMode: "cloud_gemini",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Reject update (messages are immutable)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({
      content: "Tampered",
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").delete());

  // Owner can delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").delete()
  );
});

test("Settings: owner can create and partially update preferences while preserving createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set(
      validSettings(ALICE_UID, created)
    )
  );

  // Wrong document ID rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other").set(
      validSettings(ALICE_UID, created)
    )
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      selectedModel: "gemini-3.5-flash-lite",
      themeAccent: "violet",
      updatedAt: updated,
    })
  );

  // Reject invalid enum or out-of-range numeric
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      selectedModel: "gemini-1.5-pro",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      speechRate: 9.0,
      updatedAt: updated,
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
});

test("Permissions: capabilityKey must match doc id and immutable fields protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("permissions").doc("device_control").set({
      userId: ALICE_UID,
      capabilityKey: "device_control",
      enabled: false,
      requiresConfirmation: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mismatched capabilityKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("permissions").doc("file_access").set({
      userId: ALICE_UID,
      capabilityKey: "device_control",
      enabled: false,
      requiresConfirmation: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid toggle update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("permissions").doc("device_control").update({
      enabled: true,
      requiresConfirmation: true,
      updatedAt: updated,
    })
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("permissions").doc("device_control").update({
      enabled: true,
      updatedAt: updated,
    })
  );
});

test("Activity logs: owner can create/list/delete; immutable after creation; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").set({
      userId: ALICE_UID,
      category: "security",
      action: "Permission toggle blocked pending confirmation",
      status: "blocked",
      details: "Capability: device_control",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").get());

  // Logs cannot be tampered with via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").update({
      status: "info",
    })
  );

  // Unknown category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_2").set({
      userId: ALICE_UID,
      category: "shell_exec",
      action: "Bad",
      status: "info",
      details: "",
      createdAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("activity_logs").get()
  );
});
