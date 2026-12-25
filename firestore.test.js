const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "sardari1319@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("vault_items").where("visibility", "==", "all").get());
  await assertFails(unauth.collection("app_config").doc("payment").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("vault_secrets").doc("item1").get());
});

test("Email spoofing attack with unverified admin email is rejected", async () => {
  const spoof = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoof.collection("app_config").doc("payment").set({
      botimNumber: "+971500000000",
      eAndMoneyNumber: "+971500000001",
      accountHolderName: "Spoofer",
      defaultAmount: 50,
      currency: "AED",
      instructions: "Pay here",
      updatedAt: now,
    })
  );
  await assertFails(
    spoof.collection("vault_items").doc("item_spoof").set({
      title: "Fake",
      locationName: "Dubai",
      locationUrl: "https://maps.google.com/?q=25.2,55.2",
      priceAmount: 100,
      currency: "AED",
      hasPhoto: true,
      hasVideo: false,
      hasAudio: false,
      locked: true,
      visibility: "all",
      assignedUserId: "",
      createdBy: "spoof_999",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile self-create enforces role=user and PII isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Reject self-assigned admin role
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phone: "+971501112222",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phone: "+971501112222",
      role: "user",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read blocked
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  // Self update allowed without changing role
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Singh",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Self role escalation blocked
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin creates vault item, secret, and payment config; user reads only assigned preview until unlocked", async () => {
  const admin = adminContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    admin.collection("app_config").doc("payment").set({
      botimNumber: "+971501234567",
      eAndMoneyNumber: "+971551234567",
      accountHolderName: "Admin Owner",
      defaultAmount: 100,
      currency: "AED",
      instructions: "Send screenshot after payment",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("vault_items").doc("item_public").set({
      title: "Locker Key",
      locationName: "Deira Market Gate 3",
      locationUrl: "https://maps.google.com/?q=25.27,55.30",
      priceAmount: 100,
      currency: "AED",
      hasPhoto: true,
      hasVideo: true,
      hasAudio: true,
      locked: true,
      visibility: "all",
      assignedUserId: "",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("vault_items").doc("item_bob").set({
      title: "Private Parcel",
      locationName: "Al Nahda Parking B2",
      locationUrl: "https://maps.google.com/?q=25.29,55.37",
      priceAmount: 150,
      currency: "AED",
      hasPhoto: true,
      hasVideo: false,
      hasAudio: false,
      locked: true,
      visibility: "specific",
      assignedUserId: BOB_UID,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("vault_secrets").doc("item_public").set({
      itemId: "item_public",
      secretNote: "Behind pillar 4",
      locationUrl: "https://maps.google.com/?q=25.27,55.30",
      photoBase64: "dGVzdA==",
      photoUrl: "",
      videoUrl: "https://example.com/v.mp4",
      videoChunkCount: 0,
      audioUrl: "",
      audioChunkCount: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("media_chunks").doc("item_public_audio_0").set({
      itemId: "item_public",
      kind: "audio",
      chunkIndex: 0,
      mimeType: "audio/mp4",
      dataBase64: "YXVkaW8=",
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );

  // Payment config readable by signed-in user
  await assertSucceeds(alice.collection("app_config").doc("payment").get());

  // Aligned list queries succeed; unfiltered list fails for non-admin
  await assertSucceeds(alice.collection("vault_items").where("visibility", "==", "all").get());
  await assertSucceeds(bob.collection("vault_items").where("assignedUserId", "==", BOB_UID).get());
  await assertFails(alice.collection("vault_items").get());
  await assertFails(alice.collection("vault_items").doc("item_bob").get());

  // Secret & media chunk DENIED before unlock
  await assertFails(alice.collection("vault_secrets").doc("item_public").get());
  await assertFails(alice.collection("media_chunks").doc("item_public_audio_0").get());

  // User submits payment screenshot (cannot self-approve)
  await assertFails(
    alice.collection("payment_requests").doc("req_bad").set({
      itemId: "item_public",
      itemTitle: "Locker Key",
      locationName: "Deira Market Gate 3",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 100,
      currency: "AED",
      paymentMethod: "BOTIM",
      transactionRef: "TXN1",
      screenshotBase64: "c2NyZWVu",
      status: "approved",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("payment_requests").doc("req_1").set({
      itemId: "item_public",
      itemTitle: "Locker Key",
      locationName: "Deira Market Gate 3",
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      amount: 100,
      currency: "AED",
      paymentMethod: "BOTIM",
      transactionRef: "TXN123",
      screenshotBase64: "c2NyZWVu",
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot read Bob's payment requests or unfiltered list
  await assertFails(bob.collection("payment_requests").doc("req_1").get());
  await assertFails(alice.collection("payment_requests").get());
  await assertSucceeds(alice.collection("payment_requests").where("userId", "==", ALICE_UID).get());

  // User cannot self-approve payment or create unlock
  await assertFails(
    alice.collection("payment_requests").doc("req_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("vault_unlocks").doc(`item_public_${ALICE_UID}`).set({
      itemId: "item_public",
      userId: ALICE_UID,
      paymentRequestId: "req_1",
      approvedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin approves request + grants unlock
  await assertSucceeds(
    admin.collection("payment_requests").doc("req_1").update({
      status: "approved",
      adminNote: "Verified on Botim",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    admin.collection("vault_unlocks").doc(`item_public_${ALICE_UID}`).set({
      itemId: "item_public",
      userId: ALICE_UID,
      paymentRequestId: "req_1",
      approvedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can NOW read the secret & media chunk, Bob still CANNOT!
  await assertSucceeds(alice.collection("vault_secrets").doc("item_public").get());
  await assertSucceeds(alice.collection("media_chunks").doc("item_public_audio_0").get());
  await assertFails(bob.collection("vault_secrets").doc("item_public").get());
  await assertFails(bob.collection("media_chunks").doc("item_public_audio_0").get());
});
