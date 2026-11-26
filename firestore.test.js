const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_caregiver_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeSettings(uid, ts) {
  return {
    userId: uid,
    caregiverName: "نرگس",
    monthlyBaseSalary: 15000000,
    fridayMultiplier: 1.5,
    currencyUnit: "تومان",
    paydayDayOfMonth: 1,
    dailyReminderEnabled: true,
    dailyReminderHour: 20,
    dailyReminderMinute: 0,
    paydayReminderEnabled: true,
    themeStyle: "PERSIAN_TEAL_LIGHT",
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeShift(uid, dateKey, yearMonth, y, m, d, fridayShift, status, ts) {
  return {
    userId: uid,
    dateKey,
    yearMonth,
    jalaliYear: y,
    jalaliMonth: m,
    jalaliDay: d,
    fridayShift,
    status,
    bonusAmount: 0,
    penaltyAmount: 0,
    substituteCost: 0,
    substituteName: "",
    note: "",
    caregiverName: "نرگس",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/shifts`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/settings/profile`).get()
  );
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/settings/profile`)
      .set(makeSettings(ALICE_UID, now))
  );
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/shifts/1405-09-05`)
      .set(makeShift(ALICE_UID, "1405-09-05", "1405-09", 1405, 9, 5, false, "PRESENT", now))
  );
});

test("Owner settings: create, partial update, theme update succeed; shadow fields and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).set(makeSettings(ALICE_UID, created))
  );

  // Partial update preserves immutable userId & createdAt
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      monthlyBaseSalary: 18000000,
      themeStyle: "MIDNIGHT_GOLD_DARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow write
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid theme value
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      themeStyle: "INVALID_THEME",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/profile`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/settings/profile`).update({
      monthlyBaseSalary: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner shifts: create, update bonus/penalty/status, list query, delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/shifts`).get());

  // Create regular shift
  await assertSucceeds(
    aliceDb
      .doc(`users/${ALICE_UID}/shifts/1405-09-05`)
      .set(makeShift(ALICE_UID, "1405-09-05", "1405-09", 1405, 9, 5, false, "PRESENT", created))
  );

  // Create Friday shift
  await assertSucceeds(
    aliceDb
      .doc(`users/${ALICE_UID}/shifts/1405-09-07`)
      .set(makeShift(ALICE_UID, "1405-09-07", "1405-09", 1405, 9, 7, true, "PRESENT", created))
  );

  // Update status, bonus, penalty, substituteCost, substituteName, note
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/shifts/1405-09-05`).update({
      status: "UNPAID_LEAVE",
      bonusAmount: 0,
      penaltyAmount: 0,
      substituteCost: 1000000,
      substituteName: "پرستار جایگزین",
      note: "مرخصی با پرستار جایگزین",
      caregiverName: "نرگس",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative substituteCost
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/shifts/1405-09-05`).update({
      substituteCost: -10000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query by yearMonth succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/shifts`).where("yearMonth", "==", "1405-09").get()
  );

  // Reject @DocumentId 'id' injected in body
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/shifts/1405-09-08`).set({
      id: "1405-09-08",
      ...makeShift(ALICE_UID, "1405-09-08", "1405-09", 1405, 9, 8, false, "PRESENT", created),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/shifts/1405-09-09`)
      .set(
        makeShift(
          ALICE_UID,
          "1405-09-09",
          "1405-09",
          1405,
          9,
          9,
          false,
          "PRESENT",
          new Date(Date.now() + 60000)
        )
      )
  );

  // Reject negative bonus
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/shifts/1405-09-05`).update({
      bonusAmount: -5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user list/read/delete
  await assertFails(bobDb.collection(`users/${ALICE_UID}/shifts`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/shifts/1405-09-05`).delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/shifts/1405-09-05`).delete());
});

test("Owner backups: create, list, delete succeed; updates and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/backups/backup_1`).set({
      userId: ALICE_UID,
      label: "۱۴۰۵/۰۹/۰۵ - ۲۰:۰۰",
      shiftCount: 12,
      totalNetPayable: 16500000,
      source: "AUTO",
      createdAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/backups`).get());

  // Backups are immutable
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/backups/backup_1`).update({
      shiftCount: 99,
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/backups`).get());
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/backups/backup_1`).delete());
});

test("Family sharing: invite code join, shared shifts/settings, outsider denial, and instant revocation", async () => {
  const CHARLIE_UID = "charlie_outsider_789";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const INVITE_CODE = "A7K9M2P4";

  // Alice creates her payroll settings & an initial shift
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/profile`).set(makeSettings(ALICE_UID, now))
  );
  await assertSucceeds(
    aliceDb
      .doc(`users/${ALICE_UID}/shifts/1405-09-10`)
      .set(makeShift(ALICE_UID, "1405-09-10", "1405-09", 1405, 9, 10, false, "PRESENT", now))
  );

  // Alice creates an 8-char family invite code
  await assertSucceeds(
    aliceDb.doc(`familyInvites/${INVITE_CODE}`).set({
      ownerUid: ALICE_UID,
      ownerName: "سپهر",
      inviteCode: INVITE_CODE,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unscoped list on familyInvites fails; owner-scoped query succeeds
  await assertFails(bobDb.collection("familyInvites").get());
  await assertSucceeds(
    aliceDb.collection("familyInvites").where("ownerUid", "==", ALICE_UID).get()
  );

  // Bob cannot join with a bogus invite code
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/familyMembers/${BOB_UID}`).set({
      ownerUid: ALICE_UID,
      memberUid: BOB_UID,
      memberName: "خواهر",
      inviteCode: "ZZZZ9999",
      joinedAt: now,
    })
  );

  // Bob looks up exact invite code and joins Alice's familyMembers
  await assertSucceeds(bobDb.doc(`familyInvites/${INVITE_CODE}`).get());
  await assertSucceeds(
    bobDb.doc(`users/${ALICE_UID}/familyMembers/${BOB_UID}`).set({
      ownerUid: ALICE_UID,
      memberUid: BOB_UID,
      memberName: "خواهر",
      inviteCode: INVITE_CODE,
      joinedAt: now,
    })
  );

  // Bob saves his private workspace link pointing to Alice
  await assertSucceeds(
    bobDb.doc(`users/${BOB_UID}/workspace/active`).set({
      userId: BOB_UID,
      activeOwnerUid: ALICE_UID,
      ownerName: "سپهر",
      inviteCode: INVITE_CODE,
      updatedAt: now,
    })
  );

  // Bob can now read Alice's settings & shifts and log/edit a shift with updatedByUid = BOB_UID
  await assertSucceeds(bobDb.doc(`users/${ALICE_UID}/settings/profile`).get());
  await assertSucceeds(bobDb.collection(`users/${ALICE_UID}/shifts`).get());
  await assertSucceeds(
    bobDb.doc(`users/${ALICE_UID}/shifts/1405-09-11`).set({
      ...makeShift(ALICE_UID, "1405-09-11", "1405-09", 1405, 9, 11, false, "UNPAID_LEAVE", now),
      substituteCost: 900000,
      substituteName: "سارا",
      updatedByUid: BOB_UID,
    })
  );

  // Bob cannot spoof updatedByUid as Alice
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/shifts/1405-09-12`).set({
      ...makeShift(ALICE_UID, "1405-09-12", "1405-09", 1405, 9, 12, false, "PRESENT", now),
      updatedByUid: ALICE_UID,
    })
  );

  // Bob cannot delete Alice's settings or invite code
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/profile`).delete());
  await assertFails(bobDb.doc(`familyInvites/${INVITE_CODE}`).delete());

  // Outsider Charlie is still denied everything on Alice's workspace
  await assertFails(charlieDb.doc(`users/${ALICE_UID}/settings/profile`).get());
  await assertFails(charlieDb.collection(`users/${ALICE_UID}/shifts`).get());
  await assertFails(charlieDb.doc(`users/${BOB_UID}/workspace/active`).get());

  // Alice revokes Bob's access -> Bob immediately loses read/write access
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/familyMembers/${BOB_UID}`).delete());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/profile`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/shifts`).get());
});

