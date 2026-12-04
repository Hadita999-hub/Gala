const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/customers`).doc("c1").set({
      name: "Cliente",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, and list settings, customers, products, orders, payments, and expenses", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Settings
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).set({
      businessName: "Boutique Luna",
      businessSlogan: "Hecho a mano",
      currencySymbol: "$",
      defaultMarginPercent: 45.0,
      defaultTaxPercent: 0.0,
      paletteId: "emerald",
      themeModeId: "system",
      cornerStyleId: "soft",
      businessIconId: "STOREFRONT",
      invoiceAccentHex: 0xFF0A7065,
      invoiceShowPayments: true,
      invoiceShowSlogan: true,
      catalogColumns: 2,
      autoDeductStock: true,
      backgroundStyleId: "aurora",
      backgroundOpacity: 0.25,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      paletteId: "terracotta",
      backgroundStyleId: "dots",
      backgroundOpacity: 0.45,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      backgroundOpacity: 1.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/customers/cust_1`).set({
      name: "María López",
      phone: "5512345678",
      address: "Centro",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Product
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).set({
      name: "Vela Aromática",
      category: "Hogar",
      description: "Aroma vainilla",
      materialCost: 40.0,
      laborCost: 20.0,
      packagingCost: 10.0,
      desiredMarginPercent: 50.0,
      taxOrFeePercent: 0.0,
      pricingMethod: "MARKUP",
      stock: 15,
      minStockAlert: 3,
      showInCatalog: true,
      iconId: "FLAME",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Order
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).set({
      orderNumber: "PED-0001",
      customerId: "cust_1",
      customerName: "María López",
      customerPhone: "5512345678",
      subtotal: 210.0,
      discountAmount: 0.0,
      shippingFee: 30.0,
      totalAmount: 240.0,
      deliveryStatus: "PENDING",
      items: [
        {
          productId: "prod_1",
          productName: "Vela Aromática",
          quantity: 2,
          unitCost: 70.0,
          unitPrice: 105.0,
          lineTotal: 210.0,
        },
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      deliveryStatus: "DELIVERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Payment
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/payments/pay_1`).set({
      orderId: "ord_1",
      amount: 120.0,
      method: "TRANSFER",
      note: "Anticipo 50%",
      paidAt: Date.now() - 2000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Expense
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set({
      title: "Cajas de envío",
      category: "Empaque",
      amount: 150.0,
      dateMillis: Date.now() - 2000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List queries succeed
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/payments`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/products`).get());
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}/customers/c1`).set({
      name: "Privado",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/customers/c1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/customers/c1`).update({
      name: "Hack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/products/p2`).set({
      name: "Injected",
      category: "General",
      materialCost: 10,
      laborCost: 0,
      packagingCost: 0,
      desiredMarginPercent: 40,
      taxOrFeePercent: 0,
      pricingMethod: "MARKUP",
      stock: 1,
      minStockAlert: 1,
      showInCatalog: true,
      iconId: "STAR",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects @DocumentId 'id' field, ghost fields, immutable createdAt change, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Reject 'id' field on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/c_id`).set({
      id: "c_id",
      name: "Con ID prohibido",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/c_ghost`).set({
      name: "Ghost",
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/c_future`).set({
      name: "Futuro",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid customer, then fail modifying createdAt
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/customers/c_imm`).set({
      name: "Original",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/c_imm`).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
