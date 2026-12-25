const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-ibosmerc-f4c5cff5-b720-43b6-bc2c-086ec8a80f8a";

let testEnv;

function nowDate() {
  return new Date(Date.now() - 1000);
}

function futureDate() {
  return new Date(Date.now() + 24 * 60 * 60 * 1000);
}

function validProfile(overrides = {}) {
  const ts = nowDate();
  return {
    fullName: "Thabo Mokoena",
    businessName: "Kasi Fresh Mart",
    category: "Spaza & FMCG",
    region: "Soweto",
    phone: "+27821234567",
    email: "thabo@example.com",
    operatorCode: "OP-12345",
    openingFloatZar: 500,
    monthlyTurnoverEstZar: 25000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides
  };
}

function validInventory(userId, overrides = {}) {
  const ts = nowDate();
  return {
    userId,
    name: "White Bread 700g",
    costPriceZar: 13.5,
    sellingPriceZar: 18,
    quantity: 20,
    lowStockThreshold: 5,
    unit: "loaf",
    createdAt: ts,
    updatedAt: ts,
    ...overrides
  };
}

function validSale(userId, overrides = {}) {
  return {
    userId,
    totalZar: 36,
    itemCount: 2,
    paymentMethod: "CASH",
    itemsJson: '[{"skuId":"sku_1","name":"Bread","qty":2,"price":18}]',
    currencyDisplayed: "ZAR",
    createdAt: nowDate(),
    ...overrides
  };
}

function validExpense(userId, overrides = {}) {
  return {
    userId,
    title: "Electricity Prepaid",
    category: "Utilities",
    amountZar: 300,
    notes: "Meter #4421",
    createdAt: nowDate(),
    ...overrides
  };
}

function validDebtor(userId, overrides = {}) {
  return {
    userId,
    customerName: "Nomsa Dlamini",
    phone: "+27839876543",
    amountZar: 120,
    note: "Pay on Friday",
    settled: false,
    updatedAt: nowDate(),
    ...overrides
  };
}

function validStokvel(userId, overrides = {}) {
  return {
    userId,
    circleName: "Gauteng Traders Circle #4",
    amountZar: 500,
    cycleMonth: "2026-12",
    status: "PAID",
    createdAt: nowDate(),
    ...overrides
  };
}

function validLoan(borrowerId, overrides = {}) {
  const ts = nowDate();
  return {
    borrowerId,
    amountZar: 5000,
    purpose: "Restock dry goods",
    durationDays: 60,
    repaymentType: "Daily",
    dailyAmountZar: 95,
    avgDailySalesZar: 850,
    inventoryValueZar: 14000,
    trustScore: 72,
    hasVoicePitch: false,
    status: "UNDER_REVIEW",
    createdAt: ts,
    updatedAt: ts,
    ...overrides
  };
}

function validCompliance(userId, overrides = {}) {
  return {
    userId,
    stageKey: "cipc_reg",
    title: "CIPC Business Registration",
    description: "Register trading entity",
    referenceNumber: "2026/123456/07",
    expiryLabel: "Annual Return",
    completed: true,
    sortOrder: 0,
    updatedAt: nowDate(),
    ...overrides
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      rules: fs.readFileSync("firestore.rules", "utf8")
    }
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test("unauthenticated access is denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(db.doc("users/alice").get());
  await assertFails(db.doc("users/alice").set(validProfile()));
  await assertFails(db.collection("users/alice/inventory").get());
  await assertFails(db.doc("users/alice/sales/s1").set(validSale("alice")));
});

test("root users collection listing is denied", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile()));
  await assertFails(aliceDb.collection("users").get());
});

test("owner can create, read, update, and delete profile while keeping createdAt immutable", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const created = nowDate();
  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile({ createdAt: created, updatedAt: created })));
  await assertSucceeds(aliceDb.doc("users/alice").get());
  await assertSucceeds(
    aliceDb.doc("users/alice").update({
      businessName: "Kasi Super Mart",
      updatedAt: nowDate()
    })
  );
  // Attempting to mutate createdAt must fail
  await assertFails(
    aliceDb.doc("users/alice").update({
      createdAt: new Date(created.getTime() - 5000),
      updatedAt: nowDate()
    })
  );
  // Extra / sensitive field (pinHash) must fail
  await assertFails(
    aliceDb.doc("users/alice").set(validProfile({ pinHash: "secret" }))
  );
  await assertSucceeds(aliceDb.doc("users/alice").delete());
});

test("cross-user read/write isolation is strictly enforced", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile()));
  await assertSucceeds(aliceDb.doc("users/alice/inventory/sku_1").set(validInventory("alice")));
  await assertSucceeds(aliceDb.doc("users/alice/sales/sale_1").set(validSale("alice")));
  await assertSucceeds(aliceDb.doc("users/alice/loans/LN-100001").set(validLoan("alice")));

  await assertFails(bobDb.doc("users/alice").get());
  await assertFails(bobDb.doc("users/alice/inventory/sku_1").get());
  await assertFails(bobDb.collection("users/alice/inventory").get());
  await assertFails(bobDb.doc("users/alice/inventory/sku_2").set(validInventory("alice")));
  await assertFails(bobDb.doc("users/alice/inventory/sku_2").set(validInventory("bob")));
  await assertFails(bobDb.doc("users/alice/sales/sale_1").delete());
  await assertFails(bobDb.doc("users/alice/loans/LN-100001").get());
});

test("inventory supports owner CRUD and rejects invalid bounds and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const col = aliceDb.collection("users/alice/inventory");

  // Empty list allowed
  await assertSucceeds(col.get());

  // Valid create
  const created = nowDate();
  await assertSucceeds(col.doc("sku_1").set(validInventory("alice", { createdAt: created, updatedAt: created })));

  // Valid update
  await assertSucceeds(col.doc("sku_1").update({ quantity: 15, updatedAt: nowDate() }));

  // Negative quantity rejected
  await assertFails(col.doc("sku_neg").set(validInventory("alice", { quantity: -1 })));

  // Future timestamp rejected
  await assertFails(col.doc("sku_fut").set(validInventory("alice", { createdAt: futureDate() })));

  // Delete allowed
  await assertSucceeds(col.doc("sku_1").delete());
});

test("sales, expenses, and stokvel are append-only (update denied) and deletable by owner", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);

  await assertSucceeds(aliceDb.doc("users/alice/sales/s1").set(validSale("alice")));
  await assertFails(aliceDb.doc("users/alice/sales/s1").update({ totalZar: 1 }));
  await assertFails(aliceDb.doc("users/alice/sales/s2").set(validSale("alice", { paymentMethod: "BITCOIN" })));
  await assertSucceeds(aliceDb.doc("users/alice/sales/s1").delete());

  await assertSucceeds(aliceDb.doc("users/alice/expenses/e1").set(validExpense("alice")));
  await assertFails(aliceDb.doc("users/alice/expenses/e1").update({ amountZar: 10 }));
  await assertSucceeds(aliceDb.doc("users/alice/expenses/e1").delete());

  await assertSucceeds(aliceDb.doc("users/alice/stokvel_contributions/k1").set(validStokvel("alice")));
  await assertFails(aliceDb.doc("users/alice/stokvel_contributions/k1").update({ amountZar: 100 }));
  await assertFails(aliceDb.doc("users/alice/stokvel_contributions/k2").set(validStokvel("alice", { status: "LATE" })));
  await assertSucceeds(aliceDb.doc("users/alice/stokvel_contributions/k1").delete());
});

test("debtors and compliance items allow full owner updates", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);

  await assertSucceeds(aliceDb.doc("users/alice/debtors/d1").set(validDebtor("alice")));
  await assertSucceeds(aliceDb.doc("users/alice/debtors/d1").update({ settled: true, updatedAt: nowDate() }));
  await assertSucceeds(aliceDb.doc("users/alice/debtors/d1").delete());

  await assertSucceeds(aliceDb.doc("users/alice/compliance_items/c1").set(validCompliance("alice")));
  await assertSucceeds(
    aliceDb.doc("users/alice/compliance_items/c1").update({
      completed: false,
      referenceNumber: "PENDING",
      updatedAt: nowDate()
    })
  );
  await assertSucceeds(aliceDb.doc("users/alice/compliance_items/c1").delete());
});

test("loans enforce UNDER_REVIEW on create and block client self-approval", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);

  // Cannot create directly as APPROVED
  await assertFails(aliceDb.doc("users/alice/loans/LN-1").set(validLoan("alice", { status: "APPROVED" })));

  // Valid UNDER_REVIEW create
  await assertSucceeds(aliceDb.doc("users/alice/loans/LN-1").set(validLoan("alice")));

  // Owner can update purpose / hasVoicePitch
  await assertSucceeds(
    aliceDb.doc("users/alice/loans/LN-1").update({
      purpose: "Buy cold drinks fridge",
      hasVoicePitch: true,
      updatedAt: nowDate()
    })
  );

  // Owner cannot self-approve or alter trustScore
  await assertFails(
    aliceDb.doc("users/alice/loans/LN-1").update({
      status: "APPROVED",
      updatedAt: nowDate()
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/loans/LN-1").update({
      trustScore: 100,
      updatedAt: nowDate()
    })
  );
});

test("unknown subcollections are denied by catch-all rule", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  await assertFails(aliceDb.doc("users/alice/admin/flags").set({ isAdmin: true }));
  await assertFails(aliceDb.doc("global_settings/app").get());
});
