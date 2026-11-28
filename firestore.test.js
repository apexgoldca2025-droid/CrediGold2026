const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "belandrialfredo@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 1000) {
  return new Date(Date.now() - msOffset);
}

function validConfigPayload() {
  return {
    companyName: "ApexGold",
    brandDisplayName: "CREDIGOLD",
    adminContactEmail: ADMIN_EMAIL,
    minAmountBs: 500,
    maxAmountBs: 50000,
    weeklyCommissionPercent: 5.0,
    moraDailyPercent: 2.5,
    lateFeePercent: 5.0,
    graceDays: 2,
    tier1Percent: 8.0,
    tier2Percent: 15.0,
    tier3Percent: 22.0,
    tier4Percent: 15.0,
    tier6Percent: 22.0,
    tier8Percent: 30.0,
    tier12Percent: 42.0,
    pagoMovilBank: "Banco de Venezuela",
    pagoMovilPhone: "04141234567",
    pagoMovilId: "J-50123456-0",
    contractFooterNote: "Contrato digital emitido por ApexGold.",
    updatedAt: pastDate(1000),
  };
}

function validBorrowerPayload(uid) {
  return {
    userId: uid,
    fullName: "Maria Fernanda Perez",
    username: "mariafp",
    cedula: "V-24567890",
    email: "maria@example.com",
    phone: "04145556677",
    bankName: "0134 - Banesco",
    address: "Av. Libertador, Caracas",
    pinHash: "a".repeat(64),
    pinSalt: "0123456789abcdef0123456789abcdef",
    biometricEnabled: true,
    status: "ACTIVE",
    createdAt: pastDate(5000),
    updatedAt: pastDate(1000),
  };
}

function validLoanPayload(uid) {
  return {
    userId: uid,
    borrowerName: "Maria Fernanda Perez",
    borrowerCedula: "V-24567890",
    borrowerEmail: "maria@example.com",
    borrowerPhone: "04145556677",
    borrowerBank: "0134 - Banesco",
    principalBs: 4000,
    installmentCount: 3,
    frequency: "MONTHLY",
    weeklyCommissionPercent: 5.0,
    chargePercent: 33.0,
    profitBs: 600,
    totalPayableBs: 4600,
    installmentAmountBs: 1150,
    paidAmountBs: 0,
    remainingBalanceBs: 4600,
    paidInstallments: 0,
    moraDailyPercent: 2.5,
    lateFeePercent: 5.0,
    moraAccruedBs: 0,
    status: "PENDING_DISBURSEMENT",
    startDateEpochMs: Date.now() - 10000,
    nextDueDateEpochMs: Date.now() + 7 * 86400000,
    disbursedAtEpochMs: 0,
    disbursementRef: "",
    disbursementNotified: false,
    contractNumber: "AG-20261127-1001",
    contractText: "CONTRATO DIGITAL DE FINANCIAMIENTO APEXGOLD CREDIGOLD...",
    contractEmailSentAtMs: Date.now(),
    createdAt: pastDate(5000),
    updatedAt: pastDate(1000),
  };
}

function validInstallmentPayload(loanId, uid, num = 1) {
  return {
    loanId,
    userId: uid,
    installmentNumber: num,
    dueDateEpochMs: Date.now() + num * 7 * 86400000,
    amountBs: 1150,
    lateFeeBs: 0,
    paidAmountBs: 0,
    status: "PENDING",
    paidAtEpochMs: 0,
    lastPaymentId: "",
    createdAt: pastDate(5000),
    updatedAt: pastDate(1000),
  };
}

function validPaymentPayload(loanId, installmentId, uid) {
  return {
    loanId,
    installmentId,
    installmentNumber: 1,
    userId: uid,
    borrowerName: "Maria Fernanda Perez",
    borrowerCedula: "V-24567890",
    expectedAmountBs: 1150,
    reportedAmountBs: 1150,
    referenceNumber: "987654321",
    bankName: "Banesco",
    receiptImageBase64: "data_base64_sample_payload_12345",
    aiValidationStatus: "AUTO_APPROVED",
    aiSummary: "Comprobante validado por monto exacto Bs. 1150.00",
    aiConfidence: 0.96,
    adminStatus: "APPROVED",
    adminNotes: "",
    createdAt: pastDate(5000),
    updatedAt: pastDate(1000),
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
  await assertFails(unauthDb.collection("config").doc("lending_settings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("loans").get());
  await assertFails(unauthDb.collection("payments").get());
  await assertFails(unauthDb.collection("identity_claims").doc("cedula_test").get());
});

test("Identity claims enforce unique cedula/email/username/phone and block listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("identity_claims").doc("cedula_hash_1").set({
      ownerUid: ALICE_UID,
      claimType: "CEDULA",
      createdAt: pastDate(1000),
    })
  );

  // Duplicate claim by Bob must fail
  await assertFails(
    bobDb.collection("identity_claims").doc("cedula_hash_1").set({
      ownerUid: BOB_UID,
      claimType: "CEDULA",
      createdAt: pastDate(1000),
    })
  );

  // Listing claims must fail to prevent scraping
  await assertFails(bobDb.collection("identity_claims").get());
});

test("Borrower profiles enforce PII isolation, field immutability, and admin spoofing check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Registration without a bankName must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validBorrowerPayload(BOB_UID),
      bankName: "",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validBorrowerPayload(ALICE_UID))
  );

  // Bob cannot read or list Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Spoofed admin with unverified email cannot list users
  await assertFails(spoofAdminDb.collection("users").get());

  // Alice can update phone, bankName and biometricEnabled, but NOT cedula or status
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "04129998877",
      bankName: "0105 - Banco Mercantil",
      biometricEnabled: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cedula: "V-99999999",
      updatedAt: pastDate(500),
    })
  );

  // Verified Admin can list users and suspend borrower
  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );
});

test("Lending config is readable by signed-in borrowers and writable only by verified Admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    aliceDb.collection("config").doc("lending_settings").set(validConfigPayload())
  );
  await assertSucceeds(
    adminDb.collection("config").doc("lending_settings").set(validConfigPayload())
  );
  await assertSucceeds(aliceDb.collection("config").doc("lending_settings").get());
});

test("Loans & installments enforce query alignment, borrower payment updates, and admin full control", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const loanId = "loan_alice_1";
  const instId = "cuota_01";

  // Borrower cannot create an already-ACTIVE loan bypassing disbursement
  await assertFails(
    aliceDb.collection("loans").doc("loan_bypass").set({
      ...validLoanPayload(ALICE_UID),
      status: "ACTIVE",
    })
  );

  await assertSucceeds(
    aliceDb.collection("loans").doc(loanId).set(validLoanPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("loans").doc(loanId).collection("installments").doc(instId)
      .set(validInstallmentPayload(loanId, ALICE_UID, 1))
  );

  // Filtered query succeeds; unfiltered query fails for borrower
  await assertSucceeds(
    aliceDb.collection("loans").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("loans").get());
  await assertSucceeds(
    aliceDb.collection("loans").doc(loanId).collection("installments")
      .where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("loans").doc(loanId).get());

  // Borrower cannot self-activate PENDING_DISBURSEMENT loan
  await assertFails(
    aliceDb.collection("loans").doc(loanId).update({
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );

  // Admin confirms disbursement and activates the loan
  await assertSucceeds(
    adminDb.collection("loans").doc(loanId).update({
      status: "ACTIVE",
      disbursedAtEpochMs: Date.now(),
      disbursementRef: "PM-887766",
      updatedAt: pastDate(500),
    })
  );

  // Borrower cannot alter principalBs or contractText
  await assertFails(
    aliceDb.collection("loans").doc(loanId).update({
      principalBs: 100,
      updatedAt: pastDate(500),
    })
  );

  // Borrower can submit payment proof for own loan and update balance
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1")
      .set(validPaymentPayload(loanId, instId, ALICE_UID))
  );
  // Borrower can submit 4-digit reference-only payment without receipt image (in review)
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_ref_only").set({
      ...validPaymentPayload(loanId, instId, ALICE_UID),
      referenceNumber: "4821",
      receiptImageBase64: "",
      aiValidationStatus: "NEEDS_REVIEW",
      aiSummary: "Referencia terminada en 4821 enviada para revisión.",
      aiConfidence: 0.0,
      adminStatus: "PENDING",
    })
  );
  // Reference shorter than 4 digits must fail
  await assertFails(
    aliceDb.collection("payments").doc("pay_bad_ref").set({
      ...validPaymentPayload(loanId, instId, ALICE_UID),
      referenceNumber: "123",
      receiptImageBase64: "",
      adminStatus: "PENDING",
    })
  );
  await assertSucceeds(
    aliceDb.collection("loans").doc(loanId).collection("installments").doc(instId).update({
      status: "PAID",
      paidAmountBs: 1150,
      paidAtEpochMs: Date.now(),
      lastPaymentId: "pay_1",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("loans").doc(loanId).update({
      paidAmountBs: 1150,
      remainingBalanceBs: 3450,
      paidInstallments: 1,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot submit payment against Alice's loan
  await assertFails(
    bobDb.collection("payments").doc("pay_evil")
      .set(validPaymentPayload(loanId, instId, BOB_UID))
  );

  // Admin can list all loans/payments, edit loan principal/commission, and reject/approve payments
  await assertSucceeds(adminDb.collection("loans").get());
  await assertSucceeds(adminDb.collection("payments").get());
  await assertSucceeds(
    adminDb.collection("loans").doc(loanId).update({
      chargePercent: 18.0,
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      adminStatus: "REJECTED",
      adminNotes: "Comprobante duplicado",
      updatedAt: pastDate(200),
    })
  );
});
