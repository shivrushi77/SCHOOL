const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_123";
const BOB_UID = "bob_other_456";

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

test("Unauthenticated user cannot read or write any school collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").doc("reg_3095").set({
      userId: ALICE_UID,
      regNo: "3095",
      studentName: "भाग्यश्री रामदास फलके",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, and list student records with Kotlin-aligned fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("reg_3095").set({
      userId: ALICE_UID,
      regNo: "3095",
      serialNo: "01",
      penId: "20232704060",
      aadhaar: "656047751434",
      prefix: "कु.",
      studentName: "भाग्यश्री रामदास फलके",
      fatherName: "रामदास फलके",
      motherName: "मंगला",
      parentMobile: "9823249442",
      currentClass: "४ थी",
      createdAt: now,
      updatedAt: now,
    })
  );

  // List works cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").get()
  );

  // Partial update preserving createdAt & userId succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("reg_3095").update({
      progress: "उत्तम",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("reg_3095").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId "id" ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("reg_3096").set({
      id: "reg_3096",
      userId: ALICE_UID,
      regNo: "3096",
      studentName: "राधिका खरात",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's students, attendance, poshan, or custom reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026-12-19").set({
      userId: ALICE_UID,
      dateKey: "2026-12-19",
      records: { reg_3095: "P", reg_3097: "A" },
      presentCount: 1,
      absentCount: 1,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026-12-19").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customReports").get());
});

test("Owner can save PM Poshan month, custom report template, AI application, and notice", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("poshanMonths").doc("2026_11_1to5").set({
      userId: ALICE_UID,
      monthKey: "2026_11_1to5",
      fundOp: 1200.5,
      fundRec: 500.0,
      demandDays: 20,
      stock: { rice: { opening: 50.0, received: 100.0 } },
      days: { "1": { day: 1, dow: 2, type: "working", pat: 113, beneficiaries: 95, recipeId: "w1d2", saved: true } },
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customReports").doc("rep_1").set({
      userId: ALICE_UID,
      title: "शिष्यवृत्ती व उपस्थिती अहवाल",
      orientation: "landscape",
      dataSource: "students",
      columns: [{ key: "regNo", label: "र.नं." }, { key: "studentName", label: "विद्यार्थी नाव" }],
      rows: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").set({
      userId: ALICE_UID,
      title: "रजा अर्ज",
      subject: "वैयक्तिक रजेबाबत अर्ज",
      bodyText: "महोदय, मला दिनांक २०/१२/२०२६ रोजी रजा मिळावी ही विनंती.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notices").doc("not_1").set({
      userId: ALICE_UID,
      title: "पालक सभा सूचना",
      content: "सर्व पालकांनी उद्या सकाळी १० वाजता उपस्थित राहावे.",
      noticeDate: "19/12/2026",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete teachers, bhattaRegisters, and jatvarReports with cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Teachers (A Namuna)
  const teacherRef = aliceDb.collection("users").doc(ALICE_UID).collection("teachers").doc("tch_1");
  await assertSucceeds(
    teacherRef.set({
      userId: ALICE_UID,
      serialNo: "1",
      fullName: "सुनंदा भिमराव इंगळे",
      designation: "सहाय्यक शिक्षक",
      currentPostJoinDate: "14.12.2023",
      basicPay: "-",
      caste: "महार",
      dob: "27.10.1968",
      msCit: "होय",
      disabilityType: "नाही",
      staysAtHq: "होय",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherRef.update({
      eduQualification: "B.A. 1967",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("teachers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("teachers").get());

  // 2. Bhatta Registers
  const bhattaRef = aliceDb.collection("users").doc(ALICE_UID).collection("bhattaRegisters").doc("bhatta_vjnt_1");
  await assertSucceeds(
    bhattaRef.set({
      userId: ALICE_UID,
      title: "सप्टेंबर २०२६ व ऑक्टोबर २०२६",
      accountHead: "VJNT (विमुक्त जाती व भटक्या जमाती)",
      accountHeadShort: "VJNT",
      month1Label: "सप्टेंबर २०२६ दिवस",
      month2Label: "ऑक्टोबर २०२६ दिवस",
      ratePerDay: 1.0,
      rows: [
        { id: "vj1", studentName: "कु. शिवानी रामदास फुलेके", studentClass: "१ ला", caste: "धनगर", month1Days: 18, month2Days: 20, parentSignature: "" }
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bhattaRef.update({
      ratePerDay: 2.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bhattaRegisters").doc("bhatta_vjnt_1").delete());

  // 3. Jatvar Reports
  const jatvarRef = aliceDb.collection("users").doc(ALICE_UID).collection("jatvarReports").doc("jatvar_2026");
  await assertSucceeds(
    jatvarRef.set({
      userId: ALICE_UID,
      title: "जातवार विद्यार्थी संख्या व अल्पसंख्याक अहवाल",
      academicYear: "२०२६-२०२७",
      noteText: "* टीप: अल्पसंख्याक विद्यार्थी मुख्य प्रवर्गांमध्ये समाविष्ट असल्याने एकूण पटसंख्येत दुहेरी बेरीज केलेली नाही.",
      casteRows: [
        { className: "१ ला", scBoys: 1, scGirls: 4, stBoys: 0, stGirls: 0, ntBoys: 0, ntGirls: 3, vjBoys: 0, vjGirls: 0, obcBoys: 4, obcGirls: 9, openBoys: 1, openGirls: 1 }
      ],
      minorityRows: [
        { className: "१ ला", minorityBoys: 1, minorityGirls: 4, remark: "" }
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("jatvarReports").get());
  await assertSucceeds(teacherRef.delete());
});

