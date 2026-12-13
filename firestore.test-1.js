const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_mamunur";
const PARENT_UID = "parent_rahim";
const OTHER_UID = "parent_karim";

const ADMIN_TOKEN = {
  email: "mamunur399@gmail.com",
  email_verified: true,
};

const SPOOFED_ADMIN_TOKEN = {
  email: "mamunur399@gmail.com",
  email_verified: false,
};

const PARENT_TOKEN = {
  email: "rahim@example.com",
  email_verified: true,
};

function portalKeyFor(roll, phone) {
  return crypto.createHash("sha256").update(`${roll.trim()}_${phone.trim()}`).digest("hex");
}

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("notices").where("visibility", "==", "school_public").get());
  await assertFails(unauthDb.collection("staff").where("visibility", "==", "school_public").get());
  await assertFails(unauthDb.collection("admissions").get());
  await assertFails(unauthDb.collection("parent_portals").doc(portalKeyFor("6-01", "01711000000")).get());
});

test("Email spoofing test: unverified admin email cannot write admin collections", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", SPOOFED_ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofDb.collection("students").doc("stu_1").set({
      roll: "6-01",
      className: "ষষ্ঠ",
      name: "তানভীর আহমেদ",
      guardianName: "মোঃ করিম",
      phone: "01711000000",
      portalKey: portalKeyFor("6-01", "01711000000"),
      adminUid: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Students & Parent Portal: Admin manages students; Parent gets ONLY via SHA-256 portalKey and cannot list students or portals", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const key = portalKeyFor("6-01", "01711000000");
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("students").doc("stu_6_01").set({
      roll: "6-01",
      className: "ষষ্ঠ",
      name: "তানভীর আহমেদ",
      guardianName: "মোঃ করিম",
      phone: "01711000000",
      portalKey: key,
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field on student create
  await assertFails(
    adminDb.collection("students").doc("stu_ghost").set({
      id: "stu_ghost",
      roll: "6-02",
      className: "ষষ্ঠ",
      name: "Ghost",
      guardianName: "G",
      phone: "01711000001",
      portalKey: portalKeyFor("6-02", "01711000001"),
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin writes ParentPortalProjection
  await assertSucceeds(
    adminDb.collection("parent_portals").doc(key).set({
      studentId: "stu_6_01",
      roll: "6-01",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      guardianName: "মোঃ করিম",
      maskedPhone: "017******00",
      presentCount: 1,
      absentCount: 0,
      attendanceByDate: { "2026-11-21": "উপস্থিত" },
      marksList: [{ examName: "অর্ধবার্ষিক", subject: "বাংলা", obtainedMark: 85, totalMark: 100 }],
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent CANNOT read /students
  await assertFails(parentDb.collection("students").doc("stu_6_01").get());
  await assertFails(parentDb.collection("students").get());

  // Parent CANNOT list /parent_portals
  await assertFails(parentDb.collection("parent_portals").get());

  // Parent CAN get exact /parent_portals/{portalKey}
  await assertSucceeds(parentDb.collection("parent_portals").doc(key).get());

  // Parent CAN save child bookmark under their own /users/{uid}/saved_children/{key}
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).collection("saved_children").doc(key).set({
      userId: PARENT_UID,
      portalKey: key,
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      className: "ষষ্ঠ",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another user CANNOT read or write parent's saved_children
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("users").doc(PARENT_UID).collection("saved_children").get());
});

test("Admissions: Parent creates pending application & reads own; Admin approves; Parent cannot approve or read others", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Parent creates pending admission
  await assertSucceeds(
    parentDb.collection("admissions").doc("adm_1").set({
      applicantUid: PARENT_UID,
      applicationCode: "ADM-1001",
      studentName: "নুসরাত জাহান",
      dob: "2014-05-12",
      fatherName: "রহিম উদ্দিন",
      motherName: "সালমা বেগম",
      guardianName: "রহিম উদ্দিন",
      phone: "01712345678",
      previousSchool: "উত্তরগ্রাম সরকারি প্রাথমিক বিদ্যালয়",
      address: "উত্তরগ্রাম, মহাদেবপুর, নওগাঁ",
      paymentMethod: "বিকাশ",
      status: "অপেক্ষমাণ",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent CANNOT self-approve on create
  await assertFails(
    parentDb.collection("admissions").doc("adm_2").set({
      applicantUid: PARENT_UID,
      applicationCode: "ADM-1002",
      studentName: "নুসরাত জাহান",
      dob: "2014-05-12",
      fatherName: "রহিম উদ্দিন",
      motherName: "সালমা বেগম",
      guardianName: "রহিম উদ্দিন",
      phone: "01712345678",
      previousSchool: "",
      address: "উত্তরগ্রাম",
      paymentMethod: "নগদ",
      status: "অনুমোদিত",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent queries own admissions (matches Kotlin query)
  await assertSucceeds(
    parentDb.collection("admissions").where("applicantUid", "==", PARENT_UID).get()
  );

  // Unfiltered list by non-admin fails
  await assertFails(parentDb.collection("admissions").get());

  // Other user cannot read parent's admission
  await assertFails(otherDb.collection("admissions").doc("adm_1").get());

  // Parent cannot update status
  await assertFails(
    parentDb.collection("admissions").doc("adm_1").update({
      status: "অনুমোদিত",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can update status
  await assertSucceeds(
    adminDb.collection("admissions").doc("adm_1").update({
      status: "অনুমোদিত",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Notices & Staff: Admin writes; signed-in users query with visibility == school_public; unfiltered query fails", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("notices").doc("not_1").set({
      type: "ছুটি / নোটিশ",
      className: "",
      title: "বার্ষিক পরীক্ষার সময়সূচি",
      date: "2026-11-25",
      details: "আগামী ১ ডিসেম্বর থেকে বার্ষিক পরীক্ষা শুরু হবে।",
      visibility: "school_public",
      authorUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("staff").doc("stf_1").set({
      name: "মোঃ আবুল কালাম",
      designation: "প্রধান শিক্ষক",
      subject: "প্রশাসন ও গণিত",
      consentedPhone: "01700000001",
      visibility: "school_public",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered queries succeed
  await assertSucceeds(parentDb.collection("notices").where("visibility", "==", "school_public").get());
  await assertSucceeds(parentDb.collection("staff").where("visibility", "==", "school_public").get());

  // Unfiltered queries fail
  await assertFails(parentDb.collection("notices").get());
  await assertFails(parentDb.collection("staff").get());

  // Non-admin cannot create or delete notices/staff
  await assertFails(parentDb.collection("notices").doc("not_1").delete());
  await assertFails(parentDb.collection("staff").doc("stf_1").delete());
});

test("Attendance & Marks: Admin creates and updates; non-admin denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").set({
      date: "2026-11-21",
      className: "ষষ্ঠ",
      studentId: "stu_6_01",
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      status: "উপস্থিত",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher toggles student attendance status Present -> Absent -> Present
  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "অনুপস্থিত",
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      className: "ষষ্ঠ",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "উপস্থিত",
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      className: "ষষ্ঠ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid attendance status fails
  await assertFails(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "ছুটি",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-admin cannot toggle attendance record
  await assertFails(
    parentDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "অনুপস্থিত",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can toggle an existing student attendance status Present -> Absent -> Present
  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "অনুপস্থিত",
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      className: "ষষ্ঠ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "উপস্থিত",
      roll: "6-01",
      studentName: "তানভীর আহমেদ",
      className: "ষষ্ঠ",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid attendance status or non-admin attendance toggle
  await assertFails(
    adminDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "অজানা",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    parentDb.collection("attendance").doc("2026-11-21_stu_6_01").update({
      status: "অনুপস্থিত",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    adminDb.collection("marks").doc("mark_1").set({
      studentId: "stu_6_01",
      roll: "6-01",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      examName: "অর্ধবার্ষিক",
      subject: "গণিত",
      obtainedMark: 92,
      totalMark: 100,
      grade: "A+",
      gradePoint: 5.0,
      remarks: "চমৎকার পারফরম্যান্স",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update existing mark & grade
  await assertSucceeds(
    adminDb.collection("marks").doc("mark_1").update({
      obtainedMark: 76,
      grade: "A",
      gradePoint: 4.0,
      remarks: "ভালো উন্নতি হয়েছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid mark (> totalMark) or gradePoint > 5 fails
  await assertFails(
    adminDb.collection("marks").doc("mark_bad").set({
      studentId: "stu_6_01",
      roll: "6-01",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      examName: "অর্ধবার্ষিক",
      subject: "গণিত",
      obtainedMark: 120,
      totalMark: 100,
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("marks").doc("mark_bad_gpa").set({
      studentId: "stu_6_01",
      roll: "6-01",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      examName: "অর্ধবার্ষিক",
      subject: "গণিত",
      obtainedMark: 80,
      totalMark: 100,
      grade: "A+",
      gradePoint: 6.5,
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin denied
  await assertFails(parentDb.collection("attendance").get());
  await assertFails(parentDb.collection("marks").get());
  await assertFails(parentDb.collection("marks").doc("mark_1").delete());
});

test("UserProfile: User manages student/teacher profile details under /users/{uid} without gaining admin privileges", async () => {
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).set({
      uid: PARENT_UID,
      email: "rahim@example.com",
      displayName: "রহিম উদ্দিন",
      loginPortal: "teacher",
      phone: "01711112222",
      className: "",
      rollNumber: "",
      guardianName: "",
      designation: "সহকারী শিক্ষক",
      subject: "গণিত",
      bio: "নবম-দশম শ্রেণির গণিত শিক্ষক",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).update({
      displayName: "মোঃ রহিম উদ্দিন",
      loginPortal: "student",
      className: "নবম",
      rollNumber: "9-12",
      guardianName: "মোঃ করিম উদ্দিন",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid className or empty displayName
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).update({
      displayName: "",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).update({
      className: "একাদশ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost admin field injection
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot read or overwrite parent's profile
  await assertFails(otherDb.collection("users").doc(PARENT_UID).get());
  await assertFails(
    otherDb.collection("users").doc(PARENT_UID).update({
      loginPortal: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Choosing teacher loginPortal alone does NOT grant admin access to /students
  await assertFails(parentDb.collection("students").get());
});

test("Student Admission: Signed-in student saves personal & class details to /students and reads ONLY own entry", async () => {
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const key = portalKeyFor("7-15", "01715555555");

  await assertSucceeds(
    parentDb.collection("students").doc("stu_self_1").set({
      roll: "7-15",
      className: "সপ্তম",
      section: "ক",
      name: "মেহেদী হাসান",
      dob: "2013-03-14",
      fatherName: "জামাল উদ্দিন",
      motherName: "রোকসানা বেগম",
      guardianName: "জামাল উদ্দিন",
      phone: "01715555555",
      previousSchool: "মহাদেবপুর প্রাথমিক বিদ্যালয়",
      address: "উত্তরগ্রাম, নওগাঁ",
      portalKey: key,
      submittedByUid: PARENT_UID,
      adminUid: PARENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student can query own admitted entries
  await assertSucceeds(
    parentDb.collection("students").where("submittedByUid", "==", PARENT_UID).get()
  );

  // Student can initialize zeroed parent portal for self-lookup
  await assertSucceeds(
    parentDb.collection("parent_portals").doc(key).set({
      studentId: "stu_self_1",
      roll: "7-15",
      className: "সপ্তম",
      studentName: "মেহেদী হাসান",
      guardianName: "জামাল উদ্দিন",
      maskedPhone: "017******55",
      presentCount: 0,
      absentCount: 0,
      attendanceByDate: {},
      marksList: [],
      adminUid: PARENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CANNOT forge non-zero attendance counts on portal create
  const badKey = portalKeyFor("7-16", "01716666666");
  await assertFails(
    parentDb.collection("parent_portals").doc(badKey).set({
      studentId: "stu_self_2",
      roll: "7-16",
      className: "সপ্তম",
      studentName: "মেহেদী হাসান",
      guardianName: "জামাল উদ্দিন",
      maskedPhone: "017******66",
      presentCount: 10,
      absentCount: 0,
      attendanceByDate: {},
      marksList: [],
      adminUid: PARENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other user cannot read parent's admitted student doc or list students
  await assertFails(otherDb.collection("students").doc("stu_self_1").get());
  await assertFails(otherDb.collection("students").get());

  // Non-admin cannot update or delete student admission record
  await assertFails(
    parentDb.collection("students").doc("stu_self_1").update({
      roll: "7-01",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(parentDb.collection("students").doc("stu_self_1").delete());
});

test("FCM Tokens: User registers and updates own device token; cross-user access denied", async () => {
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).collection("fcm_tokens").doc("tok_abc123").set({
      userId: PARENT_UID,
      token: "fcm_token_sample_1234567890",
      role: "student",
      topic: "school_notices",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).collection("fcm_tokens").doc("tok_abc123").update({
      role: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot read or overwrite parent's FCM token
  await assertFails(otherDb.collection("users").doc(PARENT_UID).collection("fcm_tokens").get());
  await assertFails(
    otherDb.collection("users").doc(PARENT_UID).collection("fcm_tokens").doc("tok_abc123").set({
      userId: PARENT_UID,
      token: "spoofed_token_1234567890",
      role: "student",
      topic: "school_notices",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("School Fees & Payments: Admin publishes fees; student views filtered fees and pays own fee via mock gateway cleanly", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Admin publishes a class fee schedule
  await assertSucceeds(
    adminDb.collection("school_fees").doc("fee_nov_2026").set({
      title: "নভেম্বর ২০২৬ মাসিক বেতন",
      category: "টিউশন ফি",
      className: "",
      academicPeriod: "নভেম্বর ২০২৬",
      dueDate: "2026-11-30",
      amountBdt: 350,
      description: "ষষ্ঠ থেকে দশম শ্রেণির নিয়মিত মাসিক বেতন",
      visibility: "school_public",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin cannot create or delete school_fees
  await assertFails(
    parentDb.collection("school_fees").doc("fee_fake").set({
      title: "Fake Fee",
      category: "অন্যান্য",
      className: "",
      academicPeriod: "২০২৬",
      dueDate: "2026-12-01",
      amountBdt: 100,
      description: "",
      visibility: "school_public",
      adminUid: PARENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(parentDb.collection("school_fees").doc("fee_nov_2026").delete());

  // Signed-in student queries filtered school_fees; unfiltered list fails
  await assertSucceeds(
    parentDb.collection("school_fees").where("visibility", "==", "school_public").get()
  );
  await assertFails(parentDb.collection("school_fees").get());

  // Student records own mock fee payment receipt
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).collection("fee_payments").doc("pay_nov_2026").set({
      userId: PARENT_UID,
      feeId: "fee_nov_2026",
      feeTitle: "নভেম্বর ২০২৬ মাসিক বেতন",
      category: "টিউশন ফি",
      academicPeriod: "নভেম্বর ২০২৬",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      rollNumber: "6-01",
      amountBdt: 350,
      paymentMethod: "বিকাশ",
      maskedAccount: "017******89",
      transactionId: "UTT-MOCK-982411",
      gatewayMode: "mock_secure_gateway",
      status: "পরিশোধিত",
      paidDate: "2026-11-21",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable receipt cannot be modified
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).collection("fee_payments").doc("pay_nov_2026").update({
      amountBdt: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(otherDb.collection("users").doc(PARENT_UID).collection("fee_payments").get());
  await assertFails(
    otherDb.collection("users").doc(PARENT_UID).collection("fee_payments").doc("pay_fake").set({
      userId: PARENT_UID,
      feeId: "fee_nov_2026",
      feeTitle: "নভেম্বর ২০২৬ মাসিক বেতন",
      category: "টিউশন ফি",
      academicPeriod: "নভেম্বর ২০২৬",
      className: "ষষ্ঠ",
      studentName: "তানভীর আহমেদ",
      rollNumber: "6-01",
      amountBdt: 350,
      paymentMethod: "নগদ",
      maskedAccount: "018******11",
      transactionId: "UTT-MOCK-111111",
      gatewayMode: "mock_secure_gateway",
      status: "পরিশোধিত",
      paidDate: "2026-11-21",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Digital ID Card: Student stores photo & bloodGroup on own profile/student record; cross-user denied", async () => {
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const key = portalKeyFor("8-04", "01788888888");

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).set({
      uid: PARENT_UID,
      email: "student8@example.com",
      displayName: "সাদিয়া ইসলাম",
      loginPortal: "student",
      className: "অষ্টম",
      rollNumber: "8-04",
      bloodGroup: "O+",
      photoUrl: "https://example.com/avatar.jpg",
      photoBase64: "SAMPLE_BASE64_JPEG_BYTES",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parentDb.collection("students").doc("stu_idcard_1").set({
      roll: "8-04",
      className: "অষ্টম",
      section: "ক",
      name: "সাদিয়া ইসলাম",
      guardianName: "রফিকুল ইসলাম",
      phone: "01788888888",
      portalKey: key,
      submittedByUid: PARENT_UID,
      adminUid: PARENT_UID,
      bloodGroup: "O+",
      photoBase64: "SAMPLE_BASE64_JPEG_BYTES",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student can update ONLY their own photoBase64 and bloodGroup on their admitted record
  await assertSucceeds(
    parentDb.collection("students").doc("stu_idcard_1").update({
      bloodGroup: "A+",
      photoBase64: "UPDATED_BASE64_JPEG_BYTES",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student still CANNOT alter roll/className on student doc
  await assertFails(
    parentDb.collection("students").doc("stu_idcard_1").update({
      roll: "8-01",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot overwrite photo/profile
  await assertFails(
    otherDb.collection("students").doc("stu_idcard_1").update({
      photoBase64: "HIJACK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Class Routines: Admin creates/updates/deletes Sun-Thu periods; signed-in users query filtered routines; non-admin writes denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("class_routines").doc("cls_6_sun_p1").set({
      className: "ষষ্ঠ",
      dayOfWeek: "রবিবার",
      periodNumber: 1,
      timeRange: "১০:০০ - ১০:৪৫",
      subject: "বাংলা",
      teacherName: "মোঃ মামুনুর রশিদ",
      room: "কক্ষ ১০১",
      visibility: "school_public",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid day or className
  await assertFails(
    adminDb.collection("class_routines").doc("cls_bad_day").set({
      className: "ষষ্ঠ",
      dayOfWeek: "শুক্রবার",
      periodNumber: 1,
      timeRange: "১০:০০ - ১০:৪৫",
      subject: "বাংলা",
      teacherName: "শিক্ষক",
      room: "কক্ষ ১০১",
      visibility: "school_public",
      adminUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in student can query filtered routines; unfiltered list denied
  await assertSucceeds(
    parentDb.collection("class_routines").where("visibility", "==", "school_public").get()
  );
  await assertFails(parentDb.collection("class_routines").get());

  // Non-admin cannot create, update, or delete routines
  await assertFails(
    parentDb.collection("class_routines").doc("cls_6_sun_p2").set({
      className: "ষষ্ঠ",
      dayOfWeek: "রবিবার",
      periodNumber: 2,
      timeRange: "১০:৪৫ - ১১:৩০",
      subject: "গণিত",
      teacherName: "Student",
      room: "১০২",
      visibility: "school_public",
      adminUid: PARENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(parentDb.collection("class_routines").doc("cls_6_sun_p1").delete());

  // Admin can update and delete routine slot
  await assertSucceeds(
    adminDb.collection("class_routines").doc("cls_6_sun_p1").update({
      subject: "বাংলা ১ম পত্র",
      room: "কক্ষ ১০৫",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminDb.collection("class_routines").doc("cls_6_sun_p1").delete());
});

