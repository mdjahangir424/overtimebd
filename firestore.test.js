const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_worker_1";
const BOB_UID = "bob_worker_2";
const ADMIN_UID = "admin_user_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 1000) {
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

test("Unauthenticated user cannot read or write any user data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("overtime_records").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Test Worker",
      basicSalary: 8000,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(unauth.collection("app_config").doc("salary_structures").get());
});

test("User profile create, partial update, cross-user isolation, and ghost-field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  // Valid profile create matching Kotlin UserProfile.toCreateMap()
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "রহিমা বেগম",
      phoneNumber: "01711000000",
      factoryName: "ঢাকা অ্যাপারেলস লিঃ",
      factoryLocation: "গাজীপুর",
      designation: "সুইং অপারেটর",
      employeeId: "RMG-1042",
      joiningDate: "01-03-2022",
      salaryGrade: "Grade 3",
      basicSalary: 8000,
      houseRentAllowance: 4000,
      medicalAllowance: 750,
      conveyanceAllowance: 450,
      foodAllowance: 1250,
      dearnessAllowance: 0,
      otherAllowance: 0,
      dailyOtLimitHours: 2,
      monthlyOtLimitHours: 48,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      basicSalary: 9500,
      updatedAt: pastTime(500),
    })
  );

  // Ghost field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(200),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      basicSalary: 10000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: pastTime(100),
    })
  );
});

test("Overtime, attendance, income, expense, and salary records enforce ownership and bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(5000);

  // Overtime create & list
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("overtime_records").doc("2026-11-27").set({
      userId: ALICE_UID,
      date: "27-11-2026",
      monthKey: "2026-11",
      hours: 2,
      minutes: 30,
      totalMinutes: 150,
      hourlyRate: 76.9230769,
      earnings: 192.31,
      notes: "শিফট বি",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("overtime_records").get()
  );

  // @DocumentId `id` field inside payload must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("overtime_records").doc("ot_bad").set({
      id: "ot_bad",
      userId: ALICE_UID,
      date: "27-11-2026",
      monthKey: "2026-11",
      hours: 1,
      minutes: 0,
      totalMinutes: 60,
      hourlyRate: 76.92,
      earnings: 76.92,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user overtime list rejected
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("overtime_records").get()
  );

  // Attendance create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("attendance_records").doc("2026-11-27").set({
      userId: ALICE_UID,
      date: "27-11-2026",
      monthKey: "2026-11",
      status: "PRESENT",
      notes: "নিয়মিত উপস্থিতি",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid attendance enum rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("attendance_records").doc("2026-11-28").set({
      userId: ALICE_UID,
      date: "28-11-2026",
      monthKey: "2026-11",
      status: "UNKNOWN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Income & Expense create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("income_records").doc("inc_1").set({
      userId: ALICE_UID,
      category: "SALARY",
      title: "নভেম্বর বেতন",
      amount: 16500,
      date: "05-12-2026",
      monthKey: "2026-12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("expense_records").doc("exp_1").set({
      userId: ALICE_UID,
      category: "FOOD",
      title: "বাজার খরচ",
      amount: 450,
      date: "27-11-2026",
      monthKey: "2026-11",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative expense rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("expense_records").doc("exp_bad").set({
      userId: ALICE_UID,
      category: "FOOD",
      title: "Invalid",
      amount: -50,
      date: "27-11-2026",
      monthKey: "2026-11",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shop credit atomic batch write and personal loan rules work cleanly", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime(4000);

  // Atomic batch creating shop + transaction (matches existsAfter)
  const batch = alice.batch();
  const shopRef = alice.collection("users").doc(ALICE_UID).collection("shops").doc("shop_rahim");
  const txRef = alice.collection("users").doc(ALICE_UID).collection("shop_transactions").doc("tx_1");
  batch.set(shopRef, {
    userId: ALICE_UID,
    shopName: "রহিম স্টোর",
    shopkeeperName: "মোঃ রহিম",
    openingBalance: 0,
    currentBalance: 400,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(txRef, {
    userId: ALICE_UID,
    shopId: "shop_rahim",
    shopName: "রহিম স্টোর",
    txType: "PURCHASE",
    date: "27-11-2026",
    monthKey: "2026-11",
    productName: "চাল ও তেল",
    quantity: 1,
    unitPrice: 500,
    totalAmount: 500,
    paidAmount: 100,
    remainingDelta: 400,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Orphaned shop transaction without existing shop must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("shop_transactions").doc("tx_orphan").set({
      userId: ALICE_UID,
      shopId: "nonexistent_shop",
      shopName: "Ghost",
      txType: "PURCHASE",
      date: "27-11-2026",
      monthKey: "2026-11",
      totalAmount: 200,
      paidAmount: 0,
      remainingDelta: 200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Personal loan & atomic repayment
  const loanBatch = alice.batch();
  const loanRef = alice.collection("users").doc(ALICE_UID).collection("personal_loans").doc("loan_1");
  const repayRef = alice.collection("users").doc(ALICE_UID).collection("loan_transactions").doc("repay_1");
  loanBatch.set(loanRef, {
    userId: ALICE_UID,
    loanType: "LENT",
    personName: "করিম মিয়া",
    principalAmount: 2000,
    interestAmount: 0,
    repaidAmount: 500,
    remainingAmount: 1500,
    loanDate: "20-11-2026",
    expectedReturnDate: "05-12-2026",
    status: "PARTIAL",
    createdAt: ts,
    updatedAt: ts,
  });
  loanBatch.set(repayRef, {
    userId: ALICE_UID,
    loanId: "loan_1",
    loanType: "LENT",
    personName: "করিম মিয়া",
    amount: 500,
    date: "27-11-2026",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(loanBatch.commit());
});

test("App config salary_structures is readable by signed-in workers and writable only by admins", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ role: "admin" });
    await db.collection("app_config").doc("salary_structures").set({
      configType: "salary_structures",
      updatedAt: pastTime(2000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();

  await assertSucceeds(alice.collection("app_config").doc("salary_structures").get());
  await assertFails(
    alice.collection("app_config").doc("salary_structures").update({
      configType: "hacked",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    admin.collection("app_config").doc("salary_structures").update({
      configType: "salary_structures",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    alice.collection("app_config").doc("new_config").set({
      configType: "hacked",
      updatedAt: pastTime(500),
    })
  );
});

test("Hardened rules reject negative shop balance, mismatched OT duration, bad dates, and loan sum anomalies", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(5000);

  // Negative shop balance rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("shops").doc("shop_neg").set({
      userId: ALICE_UID,
      shopName: "Negative Shop",
      openingBalance: 0,
      currentBalance: -50,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid shop created for transaction tests
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("shops").doc("shop_1").set({
      userId: ALICE_UID,
      shopName: "করিম স্টোর",
      openingBalance: 0,
      currentBalance: 300,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Overpaid shop purchase with negative delta rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("shop_transactions").doc("tx_over").set({
      userId: ALICE_UID,
      shopId: "shop_1",
      shopName: "করিম স্টোর",
      txType: "PURCHASE",
      date: "27-11-2026",
      monthKey: "2026-11",
      totalAmount: 100,
      paidAmount: 200,
      remainingDelta: -100,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial shop payment succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("shop_transactions").doc("tx_pay").set({
      userId: ALICE_UID,
      shopId: "shop_1",
      shopName: "করিম স্টোর",
      txType: "PAYMENT",
      date: "27-11-2026",
      monthKey: "2026-11",
      totalAmount: 0,
      paidAmount: 150,
      remainingDelta: -150,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // OT record with hours*60 + minutes != totalMinutes rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("overtime_records").doc("2026-11-27").set({
      userId: ALICE_UID,
      date: "27-11-2026",
      monthKey: "2026-11",
      hours: 2,
      minutes: 30,
      totalMinutes: 300,
      hourlyRate: 76.92,
      earnings: 384.6,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid date format rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("expense_records").doc("exp_bad_date").set({
      userId: ALICE_UID,
      category: "FOOD",
      title: "Bad date",
      amount: 100,
      date: "2026-11-27",
      monthKey: "2026-11",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Loan with repaid + remaining > principal + interest rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("personal_loans").doc("loan_bad_sum").set({
      userId: ALICE_UID,
      loanType: "LENT",
      personName: "Test Person",
      principalAmount: 1000,
      interestAmount: 0,
      repaidAmount: 600,
      remainingAmount: 600,
      loanDate: "20-11-2026",
      status: "PARTIAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation on shops, loans, and salary records
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("shops").doc("shop_1").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("shops").doc("shop_1").update({
      currentBalance: 0,
      updatedAt: pastTime(100),
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("salary_records").get()
  );
});

