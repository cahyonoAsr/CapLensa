const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_UID = "super_user_001";
const SUPER_EMAIL = "saputragadel@gmail.com";
const ALICE_UID = "alice_user_123";
const ALICE_EMAIL = "alice.tester@gmail.com";
const BOB_UID = "bob_user_456";
const BOB_EMAIL = "bob@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function emailDocId(email) {
  return email.trim().toLowerCase().replace(/[^a-z0-9_-]/g, "_");
}

function superDb() {
  return testEnv
    .authenticatedContext(SUPER_UID, {
      email: SUPER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedSuperDb() {
  return testEnv
    .authenticatedContext("spoof_uid_999", {
      email: SUPER_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function aliceDb() {
  return testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function bobDb() {
  return testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function makeSelfCreatePayload(uid, email, displayName) {
  const now = new Date(Date.now() - 2000);
  return {
    email: email.toLowerCase(),
    displayName,
    blocked: false,
    allowEditTimeAndLocation: false,
    authUid: uid,
    createdAt: now,
    updatedAt: now,
    lastLoginAt: now,
  };
}

function makeSuperAddPayload(
  email,
  displayName,
  allowEditTimeAndLocation = true,
  note = ""
) {
  const now = new Date(Date.now() - 2000);
  const data = {
    email: email.toLowerCase(),
    displayName,
    blocked: false,
    allowEditTimeAndLocation,
    createdAt: now,
    updatedAt: now,
  };
  if (note) data.note = note;
  return data;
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

test("Unauthenticated user cannot read, list, or write /users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceKey = emailDocId(ALICE_EMAIL);
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(aliceKey).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(aliceKey)
      .set(makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"))
  );
});

test("Super User can add user with allowEditTimeAndLocation on/off, toggle it, and user can sync heartbeat", async () => {
  const sDb = superDb();
  const aliceKey = emailDocId(ALICE_EMAIL);

  // Super User adds Alice with allowEditTimeAndLocation = true
  await assertSucceeds(
    sDb
      .collection("users")
      .doc(aliceKey)
      .set(makeSuperAddPayload(ALICE_EMAIL, "Alice Lapangan", true, "Tim A"))
  );

  // Super User toggles allowEditTimeAndLocation off and on
  await assertSucceeds(
    sDb.collection("users").doc(aliceKey).update({
      allowEditTimeAndLocation: false,
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    sDb.collection("users").doc(aliceKey).update({
      allowEditTimeAndLocation: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice signs in, reads her doc, and sends heartbeat
  const aDb = aliceDb();
  await assertSucceeds(aDb.collection("users").doc(aliceKey).get());
  await assertSucceeds(
    aDb.collection("users").doc(aliceKey).update({
      authUid: ALICE_UID,
      lastLoginAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Regular user cannot self-grant allowEditTimeAndLocation on create or update", async () => {
  const aDb = aliceDb();
  const aliceKey = emailDocId(ALICE_EMAIL);

  // Self-create with allowEditTimeAndLocation: true MUST fail
  await assertFails(
    aDb.collection("users").doc(aliceKey).set({
      ...makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"),
      allowEditTimeAndLocation: true,
    })
  );

  // Valid self-create with allowEditTimeAndLocation: false succeeds
  await assertSucceeds(
    aDb
      .collection("users")
      .doc(aliceKey)
      .set(makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"))
  );

  // Regular user trying to update own allowEditTimeAndLocation to true MUST fail
  await assertFails(
    aDb.collection("users").doc(aliceKey).update({
      allowEditTimeAndLocation: true,
      authUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid type for allowEditTimeAndLocation (string instead of bool) rejected even for Super User
  const sDb = superDb();
  await assertFails(
    sDb.collection("users").doc(aliceKey).update({
      allowEditTimeAndLocation: "yes",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("PII Isolation & Anti-Bypass: blocked user cannot read other users, unblock self, edit name, or delete self", async () => {
  const aliceKey = emailDocId(ALICE_EMAIL);
  const bobKey = emailDocId(BOB_EMAIL);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(aliceKey)
      .set({
        ...makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"),
        blocked: true,
      });
    await adminDb
      .collection("users")
      .doc(bobKey)
      .set(makeSelfCreatePayload(BOB_UID, BOB_EMAIL, "Bob"));
  });

  const aDb = aliceDb();
  await assertFails(aDb.collection("users").doc(bobKey).get());
  await assertFails(aDb.collection("users").get());
  await assertFails(
    aDb.collection("users").doc(aliceKey).update({
      blocked: false,
      authUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aDb.collection("users").doc(aliceKey).delete());
});

test("Email Spoofing Red Team Test: unverified saputragadel@gmail.com is rejected", async () => {
  const aliceKey = emailDocId(ALICE_EMAIL);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(aliceKey)
      .set(makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"));
  });

  const db = spoofedSuperDb();
  await assertFails(db.collection("users").get());
  await assertFails(
    db.collection("users").doc(aliceKey).update({
      allowEditTimeAndLocation: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Super User can edit all managed fields, block/unblock, and delete non-super-users", async () => {
  const superKey = emailDocId(SUPER_EMAIL);
  const aliceKey = emailDocId(ALICE_EMAIL);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(superKey)
      .set(makeSelfCreatePayload(SUPER_UID, SUPER_EMAIL, "Super User"));
    await adminDb
      .collection("users")
      .doc(aliceKey)
      .set(makeSelfCreatePayload(ALICE_UID, ALICE_EMAIL, "Alice"));
  });

  const sDb = superDb();
  await assertSucceeds(sDb.collection("users").get());
  await assertSucceeds(
    sDb.collection("users").doc(aliceKey).update({
      displayName: "Alice Tim Lapangan",
      note: "Inspeksi",
      blocked: false,
      allowEditTimeAndLocation: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(sDb.collection("users").doc(superKey).delete());
  await assertSucceeds(sDb.collection("users").doc(aliceKey).delete());
});
