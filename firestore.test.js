const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";
const OWNER_UID = "owner_admin_001";
const OWNER_EMAIL = "supaullaudh07@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, email = "alice@example.com", role = "user") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Sharma",
    email,
    preferredLanguage: "bilingual",
    darkModeStyle: "obsidian",
    voiceAutoSpeak: true,
    accountStatus: "active",
    role,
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("app_config").doc("branding").get());
});

test("Owner can create, read, and partially update own UserProfile but cannot self-assign admin role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Reject self-assigned admin role on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "alice@example.com", "admin"))
  );

  // Reject @DocumentId 'id' field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      ...validProfilePayload(ALICE_UID),
    })
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Valid partial update of preferences succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice S.",
      preferredLanguage: "hi",
      darkModeStyle: "amoled",
      voiceAutoSpeak: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject privilege escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("PII Isolation: regular user cannot read, list, or modify another user's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob@example.com"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hacked" }));
});

test("Email Spoofing Guard: unverified admin email is denied admin access", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
  });

  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofedDb.collection("users").get());
  await assertFails(
    spoofedDb.collection("app_config").doc("branding").set({
      appName: "Spoofed",
      tagline: "Fake",
      ownerName: "Spoofer",
      ownerTitle: "Fake",
      ownerBio: "Fake",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified App Owner Admin can list users, update user status/role, and manage app branding", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
  });

  const adminDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    adminDb.collection("app_config").doc("branding").set({
      appName: "Arman AI",
      tagline: "One AI. Every Task.",
      welcomeMessage: "Hello! How can I help you today?",
      ownerName: "Arman Founder",
      ownerTitle: "Creator & Admin",
      ownerBio: "Building the next generation AI super assistant.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user can read branding but cannot modify it
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(aliceDb.collection("app_config").doc("branding").get());
  await assertFails(
    aliceDb.collection("app_config").doc("branding").update({
      appName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chat sessions and messages enforce strict user isolation and parent existence", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Empty chat list query succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chats").get());

  // Orphaned message without parent chat fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("missing_chat")
      .collection("messages").doc("msg_1")
      .set({
        sender: "user",
        content: "Hello",
        language: "en",
        createdAt: now,
      })
  );

  // Create chat session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("chat_1")
      .set({
        title: "Hindi & English AI Chat",
        featureMode: "assistant",
        lastMessagePreview: "Namaste!",
        messageCount: 1,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Create message under existing chat succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("chat_1")
      .collection("messages").doc("msg_1")
      .set({
        sender: "user",
        content: "Namaste! Explain quantum computing simply.",
        language: "bilingual",
        createdAt: new Date(Date.now() - 2000),
      })
  );

  // List messages succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("chat_1")
      .collection("messages").get()
  );

  // Partial chat update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("chat_1")
      .update({
        lastMessagePreview: "Quantum computing uses qubits...",
        messageCount: 2,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Messages are immutable (update denied)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID)
      .collection("chats").doc("chat_1")
      .collection("messages").doc("msg_1")
      .update({ content: "Tampered" })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").get()
  );
});
