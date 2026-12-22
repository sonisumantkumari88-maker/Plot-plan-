const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "creator_admin_1";
const ADMIN_EMAIL = "sonisumantkumari88@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, handle = "alice") {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Alice Sharma",
    handle,
    bio: "BTech student",
    activeTier: "FREE",
    selectedTheme: "EMERALD_CYBER",
    streakDays: 3,
    level: 2,
    completedToday: 1,
    totalToday: 4,
    energyLevel: "MEDIUM",
    fixedHoursText: "College 08:00-14:00",
    dailyGoalsText: "Finish DSA sheet",
    irlNotebookCode: "",
    createdAt: past,
    updatedAt: past,
  };
}

function validBlock(uid) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Deep Work: Physics Numericals",
    startTime: "16:30",
    endTime: "18:00",
    category: "DEEP_WORK",
    energyTag: "HIGH",
    completed: false,
    aiGenerated: true,
    notes: "Focus timer 45/10",
    orderIndex: 0,
    createdAt: past,
    updatedAt: past,
  };
}

function validOrder(uid) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    buyerName: "Alice Sharma",
    buyerEmail: "alice@example.com",
    itemType: "IRL_PLANNER",
    itemCode: "IRL_NOTEBOOK",
    itemName: "PlotPlan IRL Pocket Notebook",
    amountInr: 79,
    upiPhoneUsed: "9899999228",
    utrReference: "UTR1234567890",
    screenshotBase64: "data_base64_valid_placeholder_jpeg_bytes_0123456789",
    shippingName: "Alice Sharma",
    shippingPhone: "9876543210",
    shippingAddress: "42 MG Road, Sector 15, Noida",
    shippingPincode: "201301",
    status: "PENDING_VERIFICATION",
    deliveryEtaText: "7-10 days after order confirmation",
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("appConfig").doc("payment").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("publicProfiles").get());
  await assertFails(db.collection("paymentOrders").get());
  await assertFails(db.collection("adminNotifications").get());
});

test("Users can manage own profile & private blocks, cannot self-upgrade tier or read others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocks").doc("blk_1").set(validBlock(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocks").get());

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocks").get());

  // Self-tier escalation blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeTier: "EMERALD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid owner update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      energyLevel: "HIGH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Future timestamp blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      energyLevel: "LOW",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
  // @DocumentId `id` field blocked
  const withId = { ...validBlock(ALICE_UID), id: "blk_2" };
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("blocks").doc("blk_2").set(withId));
});

test("Public profiles allow handle search without exposing private tasks or self-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice",
      displayName: "Alice Sharma",
      bio: "Study mode",
      activeTier: "FREE",
      selectedTheme: "EMERALD_CYBER",
      streakDays: 3,
      level: 2,
      completedToday: 1,
      totalToday: 4,
      updatedAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("publicProfiles").where("handle", "==", "alice").get());
  await assertFails(bobDb.collection("publicProfiles").doc(ALICE_UID).update({ streakDays: 99, updatedAt: past }));
});

test("Payment orders, creator notifications, and dynamic UPI config enforce zero-trust RBAC", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const spoofedDb = testEnv.authenticatedContext(BOB_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const paymentConfig = {
    upiPhone: "9899999228",
    upiId: "9899999228@ybl",
    merchantName: "PlotPlan Official",
    qrImageBase64: "",
    irlDeliveryText: "7-10 days after order confirmation",
    updatedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 3000),
  };

  // Spoofed email (email_verified: false) CANNOT update payment config
  await assertFails(spoofedDb.collection("appConfig").doc("payment").set(paymentConfig));
  await assertFails(aliceDb.collection("appConfig").doc("payment").set(paymentConfig));
  await assertSucceeds(adminDb.collection("appConfig").doc("payment").set(paymentConfig));
  await assertSucceeds(aliceDb.collection("appConfig").doc("payment").get());

  // Buyer submits IRL Planner order + admin notification
  await assertSucceeds(aliceDb.collection("paymentOrders").doc("ord_1").set(validOrder(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("adminNotifications").doc("notif_1").set({
      orderId: "ord_1",
      buyerUserId: ALICE_UID,
      buyerName: "Alice Sharma",
      itemType: "IRL_PLANNER",
      title: "New IRL Planner Order",
      message: "Alice ordered PlotPlan IRL Planner (₹79).",
      amountInr: 79,
      read: false,
      createdAt: new Date(Date.now() - 3000),
    })
  );

  // Buyer queries own orders; cannot read others or notifications or confirm own order
  await assertSucceeds(aliceDb.collection("paymentOrders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("paymentOrders").get());
  await assertFails(bobDb.collection("paymentOrders").doc("ord_1").get());
  await assertFails(aliceDb.collection("adminNotifications").get());
  await assertFails(
    aliceDb.collection("paymentOrders").doc("ord_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified creator admin can list all orders/notifications, confirm order, and upgrade user tier
  await assertSucceeds(adminDb.collection("paymentOrders").get());
  await assertSucceeds(adminDb.collection("adminNotifications").get());
  await assertSucceeds(
    adminDb.collection("paymentOrders").doc("ord_1").update({
      status: "CONFIRMED",
      deliveryEtaText: "Confirmed! Ships in 7-10 days.",
      adminNote: "Screenshot verified",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("adminNotifications").doc("notif_1").update({
      read: true,
    })
  );

  // Admin can upgrade buyer's tier after verifying payment
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
  });
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      activeTier: "PLATINUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
