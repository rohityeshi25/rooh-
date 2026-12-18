const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_contractor_123";
const BOB_UID = "bob_contractor_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write sites, entries, or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/sites`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/entries`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/sites/site_bjb`).set({
      name: "BJB Site",
      shortCode: "BJB",
      iconType: "apartment",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner can create, update, list, and delete sites with valid Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`).set({
      name: "BJB Site",
      shortCode: "BJB",
      iconType: "apartment",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sites`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`).update({
      name: "BJB Tower Site",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / @DocumentId id key on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sites/site_ghost`).set({
      id: "site_ghost",
      name: "Ghost Site",
      shortCode: "Ghost",
      iconType: "apartment",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sites/site_future`).set({
      name: "Future Site",
      shortCode: "Future",
      iconType: "apartment",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`).delete());
});

test("Authenticated owner can create atomic batch of profile + sites + bill/payment entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(3000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.doc(`users/${ALICE_UID}`), {
    userId: ALICE_UID,
    seeded: true,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`), {
    name: "BJB Site",
    shortCode: "BJB",
    iconType: "apartment",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.doc(`users/${ALICE_UID}/entries/entry_reti_1`), {
    siteId: "site_bjb",
    siteName: "BJB",
    category: "रेती (Reti)",
    party: "rn",
    detail: "reti 4 trip",
    entryType: "BILL",
    billAmount: 10000,
    paidAmount: 500,
    entryTimeMillis: Date.now() - 3600000,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Record a Pay Baaki payment entry
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/pay_reti_1`).set({
      siteId: "site_bjb",
      siteName: "BJB",
      category: "रेती (Reti)",
      party: "rn",
      detail: "Baaki payment",
      entryType: "PAYMENT",
      billAmount: 0,
      paidAmount: 2000,
      entryTimeMillis: Date.now(),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // List entries query matches Kotlin repository
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/entries`).get());

  // Reject orphaned entry referencing nonexistent site
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/entries/orphan_1`).set({
      siteId: "nonexistent_site",
      siteName: "Ghost",
      category: "रेती (Reti)",
      party: "rn",
      detail: "orphan",
      entryType: "BILL",
      billAmount: 5000,
      paidAmount: 0,
      entryTimeMillis: Date.now(),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid math: paidAmount > billAmount on BILL
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/entries/bad_math`).set({
      siteId: "site_bjb",
      siteName: "BJB",
      category: "रेती (Reti)",
      party: "rn",
      detail: "overpaid",
      entryType: "BILL",
      billAmount: 1000,
      paidAmount: 2000,
      entryTimeMillis: Date.now(),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Sub-sites and soft deletes preserve legacy entries without deletion fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(5000);
  const siteRef = aliceDb.doc(`users/${ALICE_UID}/sites/site_bjb`);
  const legacyEntryRef = aliceDb.doc(`users/${ALICE_UID}/entries/legacy_entry`);

  await assertSucceeds(siteRef.set({
    name: "BJB Site",
    shortCode: "BJB",
    iconType: "apartment",
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(legacyEntryRef.set({
    siteId: "site_bjb",
    siteName: "BJB",
    category: "Cement",
    party: "Supplier",
    detail: "",
    entryType: "BILL",
    billAmount: 1000,
    paidAmount: 0,
    entryTimeMillis: Date.now() - 86400000,
    createdAt: created,
    updatedAt: created,
  }));

  const subSiteRef = aliceDb.doc(`users/${ALICE_UID}/sub_sites/sub_floor_1`);
  await assertSucceeds(subSiteRef.set({
    parentSiteId: "site_bjb",
    name: "Floor 1",
    createdAt: created,
  }));
  const subSiteEntryRef = aliceDb.doc(`users/${ALICE_UID}/entries/sub_site_entry`);
  await assertSucceeds(subSiteEntryRef.set({
    siteId: "site_bjb",
    siteName: "BJB",
    subSiteId: "sub_floor_1",
    subSiteName: "Floor 1",
    category: "Cement",
    party: "Supplier",
    detail: "Backdated delivery",
    entryType: "BILL",
    billAmount: 2000,
    paidAmount: 0,
    entryTimeMillis: Date.now() - 86400000,
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(siteRef.update({
    isDeleted: true,
    deletedAt: Date.now(),
    deletedBy: ALICE_UID,
  }));
  await assertSucceeds(subSiteRef.update({
    isDeleted: true,
    deletedAt: Date.now(),
    deletedBy: ALICE_UID,
  }));
  await assertSucceeds(subSiteEntryRef.update({
    isDeleted: true,
    deletedAt: Date.now(),
    deletedBy: ALICE_UID,
  }));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/entries`).get());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's sites or entries", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    const now = pastDate(5000);
    await adminDb.doc(`users/${ALICE_UID}/sites/site_bjb`).set({
      name: "BJB Site",
      shortCode: "BJB",
      iconType: "apartment",
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.doc(`users/${ALICE_UID}/entries/entry_1`).set({
      siteId: "site_bjb",
      siteName: "BJB",
      category: "खड़ी (Khadi)",
      party: "Local Supplier",
      detail: "khadi supply",
      entryType: "BILL",
      billAmount: 5000,
      paidAmount: 200,
      entryTimeMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/sites/site_bjb`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sites`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/entries`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/sites/site_bjb`).update({
      name: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/entries/entry_1`).delete());
});
