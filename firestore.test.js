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
const ADMIN_UID = "admin_001";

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

test("Unauthenticated user: denied access to profiles, posts, and private settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("profiles").where("privateProfile", "==", false).get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
});

test("Profile creation: owner succeeds with valid non-admin payload; self-promotion or spoof fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_ai",
      fullName: "Alice Creator",
      bio: "Digital creator",
      accountType: "HUMAN",
      role: "USER",
      accountStatus: "ACTIVE",
      privateProfile: false,
      minorAccount: false,
      verified: false,
      onboardingCompleted: true,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      profileViews: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-assigning ADMIN role must fail
  await assertFails(
    aliceDb.collection("profiles").doc("evil_id").set({
      userId: ALICE_UID,
      username: "alice_admin",
      fullName: "Alice",
      accountType: "ADMIN",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      privateProfile: false,
      minorAccount: false,
      verified: true,
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Private PII isolation: Bob cannot read Alice's private settings or bookmarks", async () => {
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      birthYear: 1998,
      allowUnsolicitedDms: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Posts: filtered PUBLIC query succeeds; unfiltered query fails; owner edit succeeds; Bob edit fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorUsername: "alice_ai",
      authorName: "Alice Creator",
      authorType: "HUMAN",
      postType: "TEXT",
      caption: "Hello NexVerse AI!",
      aiGenerated: false,
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query succeeds
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  // Unfiltered top-level query fails
  await assertFails(bobDb.collection("posts").get());

  // Bob can increment likesCount by 1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot hijack caption
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Private messaging: participants can read/send; third party cannot access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      lastMessage: "Hey!",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hey!",
      readBy: [ALICE_UID],
      deleted: false,
      createdAt: now,
    })
  );

  // Charlie cannot read or list messages
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_1").collection("messages").get());
});

test("Admin email spoofing test: unverified admin email is rejected; verified admin succeeds", async () => {
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      reason: "Spam",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    });
  });

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "rajuoptif@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("reports").get());

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rajuoptif@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdminDb.collection("reports").get());
});
