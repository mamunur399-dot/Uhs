const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");
const assert = require("node:assert/strict");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_head_teacher";
const TEACHER_UID = "assistant_teacher_1";
const PARENT_UID = "parent_user_1";

const ADMIN_TOKEN = {
  email: "Mamunur399@gmail.com",
  email_verified: true,
};

const SPOOFED_ADMIN_TOKEN = {
  email: "mamunur399@gmail.com",
  email_verified: false,
};

const TEACHER_EMAIL = "teacher1@gmail.com";
const TEACHER_TOKEN = {
  email: "Teacher1@gmail.com",
  email_verified: true,
};

const PARENT_TOKEN = {
  email: "parent1@gmail.com",
  email_verified: true,
};

function sha256Hex(raw) {
  return crypto.createHash("sha256").update(raw).digest("hex");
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

function validStudentPayload(uid = ADMIN_UID, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    schoolClass: "৬",
    roll: "1",
    name: "তানভীর আহমেদ",
    admissionDate: "2026-01-10",
    guardian: "রফিকুল ইসলাম",
    phone: "",
    relation: "পিতা",
    father: "রফিকুল ইসলাম",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validApplicationPayload(uid = ADMIN_UID, email = "mamunur399@gmail.com", overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    applicantUid: uid,
    applicantEmail: email,
    name: "নুসরাত জাহান",
    englishName: "Nusrat Jahan",
    dob: "2014-05-10",
    gender: "মেয়ে",
    father: "করিম উদ্দিন",
    mother: "ফাতেমা বেগম",
    guardian: "করিম উদ্দিন",
    phone: "01811000002",
    relation: "পিতা",
    previousSchool: "উত্তরগ্রাম সরকারি প্রাথমিক বিদ্যালয়",
    birthRegNo: "2014123456789",
    applicationDate: "2026-11-20",
    address: "উত্তরগ্রাম, মহাদেবপুর, নওগাঁ",
    status: "Pending",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

async function seedAssistantTeacher(adminDb) {
  const now = new Date(Date.now() - 5000);
  await assertSucceeds(
    adminDb.collection("staff_directory").doc(TEACHER_EMAIL).set({
      email: TEACHER_EMAIL,
      name: "মোঃ রহিম উদ্দিন",
      designation: "সহকারী শিক্ষক",
      assignedClass: "all",
      role: "teacher",
      addedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
}

test("Unauthenticated and unverified spoofed admin are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("student_contacts").get());
  await assertFails(unauthDb.collection("notices").get());
  await assertFails(unauthDb.collection("attendance").get());
  await assertFails(unauthDb.collection("class_routines").get());
  await assertFails(unauthDb.collection("exam_routines").get());
  await assertFails(unauthDb.collection("exam_syllabi").get());

  const spoofDb = testEnv.authenticatedContext("spoof_uid", SPOOFED_ADMIN_TOKEN).firestore();
  await assertFails(spoofDb.collection("students").doc("st_1").set(validStudentPayload("spoof_uid")));
  await assertFails(spoofDb.collection("notices").doc("n_1").set({
    userId: "spoof_uid",
    title: "Fake Notice",
    body: "Body",
    category: "সাধারণ",
    noticeDate: "2026-11-26",
    publishedByName: "Spoof",
    pinned: false,
    createdAt: new Date(Date.now() - 5000),
    updatedAt: new Date(Date.now() - 5000),
  }));
});

test("Guardian mobile numbers in student_contacts are STRICTLY Admin-only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);
  await assertSucceeds(adminDb.collection("students").doc("st_1").set(validStudentPayload()));
  await assertSucceeds(
    adminDb.collection("student_contacts").doc("st_1").set({
      userId: ADMIN_UID,
      studentId: "st_1",
      phone: "01711000001",
      updatedAt: now,
    })
  );

  // Admin can get & list guardian mobile numbers
  await assertSucceeds(adminDb.collection("student_contacts").doc("st_1").get());
  await assertSucceeds(adminDb.collection("student_contacts").get());

  // Teacher and Guardian are DENIED reading/listing/writing student_contacts
  await assertFails(teacherDb.collection("student_contacts").doc("st_1").get());
  await assertFails(teacherDb.collection("student_contacts").get());
  await assertFails(
    teacherDb.collection("student_contacts").doc("st_1").set({
      userId: TEACHER_UID,
      studentId: "st_1",
      phone: "01711000001",
      updatedAt: now,
    })
  );
  await assertFails(parentDb.collection("student_contacts").doc("st_1").get());
  await assertFails(parentDb.collection("student_contacts").get());
});

test("Notices: Anyone signed in can read; ONLY Admin can create, edit, or delete", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  await assertSucceeds(
    adminDb.collection("notices").doc("notice_1").set({
      userId: ADMIN_UID,
      title: "বার্ষিক পরীক্ষার সময়সূচি প্রকাশ",
      body: "আগামী ১ ডিসেম্বর থেকে বার্ষিক পরীক্ষা শুরু হবে।",
      category: "পরীক্ষা",
      noticeDate: "2026-11-26",
      publishedByName: "প্রধান শিক্ষক",
      pinned: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update
  await assertSucceeds(
    adminDb.collection("notices").doc("notice_1").update({
      title: "বার্ষিক পরীক্ষা ও ব্যবহারিক সময়সূচি",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher and Guardian CAN read/list all notices
  await assertSucceeds(teacherDb.collection("notices").get());
  await assertSucceeds(parentDb.collection("notices").get());
  await assertSucceeds(parentDb.collection("notices").doc("notice_1").get());

  // Teacher and Guardian CANNOT create, update, or delete notices
  await assertFails(
    teacherDb.collection("notices").doc("notice_2").set({
      userId: TEACHER_UID,
      title: "Teacher Notice",
      body: "Not allowed",
      category: "সাধারণ",
      noticeDate: "2026-11-26",
      publishedByName: "Teacher",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    parentDb.collection("notices").doc("notice_2").set({
      userId: PARENT_UID,
      title: "Parent Notice",
      body: "Not allowed",
      category: "সাধারণ",
      noticeDate: "2026-11-26",
      publishedByName: "Parent",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(teacherDb.collection("notices").doc("notice_1").delete());
  await assertFails(parentDb.collection("notices").doc("notice_1").delete());
});

test("RBAC Staff Directory, Students, Results (with Practical), & Academics: Admin-only edits", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // Admin creates student & result with Practical marks
  await assertSucceeds(adminDb.collection("students").doc("st_1").set(validStudentPayload()));
  await assertSucceeds(
    adminDb.collection("results").doc("res_1").set({
      userId: ADMIN_UID,
      studentId: "st_1",
      examType: "বার্ষিক",
      subjectMarks: {
        "বিজ্ঞান": { cq: 50, mcq: 20, practical: 22, total: 92 },
      },
      subjectCount: 1,
      total: 92,
      published: true,
      resultDate: "2026-12-20",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher can read students & results, CANNOT create/update/delete them
  await assertSucceeds(teacherDb.collection("students").get());
  await assertSucceeds(teacherDb.collection("results").get());
  await assertFails(teacherDb.collection("students").doc("st_2").set(validStudentPayload(TEACHER_UID)));
  await assertFails(teacherDb.collection("students").doc("st_1").update({ name: "Modified", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(teacherDb.collection("results").doc("res_1").update({ total: 95, updatedAt: new Date(Date.now() - 1000) }));

  // Parent CANNOT bulk list students or results
  await assertFails(parentDb.collection("students").get());
  await assertFails(parentDb.collection("results").get());

  // Routines & Syllabi: Admin writes; Teacher & Parent read-only
  await assertSucceeds(
    adminDb.collection("class_routines").doc("cr_1").set({
      userId: ADMIN_UID,
      schoolClass: "৬",
      dayOfWeek: "রবিবার",
      periodNumber: 1,
      timeRange: "১০:০০ - ১০:৪৫",
      subject: "গণিত",
      teacherName: "মোঃ রহিম উদ্দিন",
      teacherEmail: TEACHER_EMAIL,
      room: "১০১",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(teacherDb.collection("class_routines").get());
  await assertSucceeds(parentDb.collection("class_routines").get());
  await assertFails(teacherDb.collection("class_routines").doc("cr_1").delete());
  await assertFails(parentDb.collection("class_routines").doc("cr_1").delete());
});

test("Attendance: Teachers & Admin can mark attendance; Guardians cannot write", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  const attRef = teacherDb.collection("attendance").doc("class_6_2026-11-23");
  await assertSucceeds(
    attRef.set({
      userId: TEACHER_UID,
      schoolClass: "৬",
      date: "2026-11-23",
      statuses: { st_1: "present" },
      markedByUid: TEACHER_UID,
      markedByName: "মোঃ রহিম উদ্দিন",
      markedByEmail: TEACHER_EMAIL,
      markedByRole: "teacher",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    attRef.update({
      statuses: { st_1: "late" },
      markedByUid: TEACHER_UID,
      markedByName: "মোঃ রহিম উদ্দিন",
      markedByEmail: TEACHER_EMAIL,
      markedByRole: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(adminDb.collection("attendance").get());
  await assertFails(attRef.delete());

  // Parent CANNOT write attendance; CAN query/get sanitized attendance records (zero PII)
  await assertSucceeds(parentDb.collection("attendance").get());
  await assertSucceeds(parentDb.collection("attendance").doc("class_6_2026-11-23").get());
  await assertFails(
    parentDb.collection("attendance").doc("class_6_2026-11-24").set({
      userId: PARENT_UID,
      schoolClass: "৬",
      date: "2026-11-24",
      statuses: { st_1: "present" },
      markedByUid: PARENT_UID,
      markedByName: "Parent",
      markedByEmail: "parent1@gmail.com",
      markedByRole: "teacher",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Applications: Open submission for Guardians/Public with self-only reads; Admin-only review & full list", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();

  await seedAssistantTeacher(adminDb);

  // Admin creates & approves admission application
  await assertSucceeds(
    adminDb.collection("applications").doc("ADM-101").set(validApplicationPayload())
  );
  await assertSucceeds(
    adminDb.collection("applications").doc("ADM-101").update({
      status: "Approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guardian/Public CAN submit their own Pending admission application & read only their own
  await assertSucceeds(
    parentDb.collection("applications").doc("ADM-102").set(validApplicationPayload(PARENT_UID, "parent1@gmail.com"))
  );
  await assertSucceeds(parentDb.collection("applications").doc("ADM-102").get());
  await assertSucceeds(parentDb.collection("applications").where("applicantUid", "==", PARENT_UID).get());

  // Guardian CANNOT submit pre-approved application or spoof another UID
  await assertFails(
    parentDb.collection("applications").doc("ADM-103").set(
      validApplicationPayload(PARENT_UID, "parent1@gmail.com", { status: "Approved" })
    )
  );
  await assertFails(
    parentDb.collection("applications").doc("ADM-104").set(
      validApplicationPayload(PARENT_UID, "parent1@gmail.com", { applicantUid: ADMIN_UID })
    )
  );

  // Guardian and Teacher CANNOT list all applications, read others' applications, or approve/reject/delete
  await assertFails(teacherDb.collection("applications").get());
  await assertFails(teacherDb.collection("applications").doc("ADM-101").get());
  await assertFails(parentDb.collection("applications").get());
  await assertFails(parentDb.collection("applications").doc("ADM-101").get());
  await assertFails(
    parentDb.collection("applications").doc("ADM-102").update({
      status: "Approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(parentDb.collection("applications").doc("ADM-102").delete());
  await assertFails(
    teacherDb.collection("applications").doc("ADM-102").update({
      status: "Rejected",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Zero-Trust Parent Portal & Index: Admin writes; Parents query sanitized portals, portal_index stays get-only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);
  const hash = sha256Hex("classRoll:৬:1");

  await assertSucceeds(
    adminDb.collection("portal_index").doc(hash).set({
      studentIds: ["st_1"],
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("parent_portals").doc("st_1").set({
      studentId: "st_1",
      schoolClass: "৬",
      roll: "1",
      name: "তানভীর আহমেদ",
      guardian: "রফিকুল ইসলাম",
      father: "রফিকুল ইসলাম",
      maskedPhone: "",
      publishedResults: {},
      updatedAt: now,
    })
  );

  await assertSucceeds(parentDb.collection("portal_index").doc(hash).get());
  await assertSucceeds(parentDb.collection("parent_portals").doc("st_1").get());
  await assertSucceeds(parentDb.collection("parent_portals").get());
  await assertFails(parentDb.collection("portal_index").get());
});

test("Head Teacher Config, Public Staff Directory & Daily Lesson Topics RBAC", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // Admin updates Head Teacher public profile
  await assertSucceeds(
    adminDb.collection("school_config").doc("head_teacher").set({
      userId: ADMIN_UID,
      name: "মোঃ মামুনুর রশিদ",
      designation: "প্রধান শিক্ষক",
      subject: "গণিত ও প্রশাসন",
      phone: "+8801309123351",
      email: "mamunur399@gmail.com",
      photoBase64: "",
      messageBn: "স্বাগতম",
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("school_config").doc("head_teacher").get());
  await assertFails(teacherDb.collection("school_config").doc("head_teacher").set({
    userId: TEACHER_UID,
    name: "Fake",
    designation: "প্রধান শিক্ষক",
    subject: "",
    phone: "017",
    email: "",
    photoBase64: "",
    messageBn: "",
    updatedAt: now,
  }));

  // Public staff_profiles: Admin writes, all signed-in users read
  await assertSucceeds(
    adminDb.collection("staff_profiles").doc("staff_1").set({
      userId: ADMIN_UID,
      name: "মোঃ রহিম উদ্দিন",
      designation: "সহকারী শিক্ষক",
      subject: "গণিত",
      phone: "01711223344",
      email: TEACHER_EMAIL,
      photoBase64: "",
      displayOrder: 2,
      isHeadTeacher: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("staff_profiles").get());
  await assertFails(teacherDb.collection("staff_profiles").doc("staff_1").delete());

  // Daily lesson_topics: Staff & Admin write, all signed-in users read, Parent cannot write
  await assertSucceeds(
    teacherDb.collection("lesson_topics").doc("topic_1").set({
      userId: TEACHER_UID,
      schoolClass: "৬",
      lessonDate: "2026-11-26",
      periodNumber: 1,
      subject: "গণিত",
      lessonTitle: "ভগ্নাংশের যোগ ও বিয়োগ",
      details: "অনুশীলনী ১.৪ সম্পূর্ণ",
      teacherName: "মোঃ রহিম উদ্দিন",
      teacherEmail: TEACHER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("lesson_topics").get());
  await assertFails(
    parentDb.collection("lesson_topics").doc("topic_2").set({
      userId: PARENT_UID,
      schoolClass: "৬",
      lessonDate: "2026-11-26",
      periodNumber: 2,
      subject: "বাংলা",
      lessonTitle: "Invalid",
      details: "",
      teacherName: "Parent",
      teacherEmail: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Enhanced Admission Application with NIDs and PDF names
  await assertSucceeds(
    adminDb.collection("applications").doc("ADM-201").set(
      validApplicationPayload(ADMIN_UID, "mamunur399@gmail.com", {
        fatherNid: "19851234567890",
        motherNid: "19891234567891",
        studentPhotoBase64: "dGVzdA==",
        photoPdfName: "photo.pdf",
        parentsNidPdfName: "parents_nid.pdf",
        birthRegPdfName: "birth.pdf",
        class5CertPdfName: "class5.pdf",
        testimonialPdfName: "testimonial.pdf",
      })
    )
  );
});

test("Photo Gallery, App Update Config & Delegated Admin Management RBAC", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Primary Admin delegates another Admin via staff_directory
  const delegatedEmail = "headteacher2@gmail.com";
  await assertSucceeds(
    adminDb.collection("staff_directory").doc(delegatedEmail).set({
      email: delegatedEmail,
      name: "মোঃ ফজলুর রহমান",
      designation: "প্রধান শিক্ষক",
      assignedClass: "all",
      role: "admin",
      addedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  const delegatedAdminDb = testEnv.authenticatedContext("delegated_admin_uid", {
    email: delegatedEmail,
    email_verified: true,
  }).firestore();

  // Delegated Admin can upload photos and configure app updates; Teacher & Parent cannot
  const sampleBase64 = "A".repeat(40);
  await assertSucceeds(
    delegatedAdminDb.collection("photo_gallery").doc("photo_1").set({
      userId: "delegated_admin_uid",
      title: "বার্ষিক ক্রীড়া অনুষ্ঠান ২০২৬",
      category: "অনুষ্ঠান",
      caption: "বিদ্যালয় মাঠে বার্ষিক ক্রীড়া ও পুরস্কার বিতরণী",
      photoDate: "2026-11-27",
      imageBase64: sampleBase64,
      uploadedByName: "মোঃ ফজলুর রহমান",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("photo_gallery").get());
  await assertFails(
    teacherDb.collection("photo_gallery").doc("photo_2").set({
      userId: TEACHER_UID,
      title: "Unauthorized",
      category: "অনুষ্ঠান",
      caption: "",
      photoDate: "2026-11-27",
      imageBase64: sampleBase64,
      uploadedByName: "Teacher",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(parentDb.collection("photo_gallery").doc("photo_1").delete());

  // 2. App Update Config: HTTPS URL validated, Admin writes, all signed-in read
  await assertSucceeds(
    adminDb.collection("school_config").doc("app_update").set({
      userId: ADMIN_UID,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      apkDownloadUrl: "https://uttargramblhighschool.edu.bd/app-release.apk",
      releaseNotesBn: "নতুন ফটো গ্যালারী ও ২০২৭ ক্লাস রুটিন যুক্ত করা হয়েছে।",
      forceSyncNonce: 2,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("school_config").doc("app_update").get());
  await assertFails(
    adminDb.collection("school_config").doc("app_update").set({
      userId: ADMIN_UID,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      apkDownloadUrl: "http://insecure-link.com/app.apk",
      releaseNotesBn: "Insecure link must fail",
      forceSyncNonce: 3,
      updatedAt: now,
    })
  );
  await assertFails(
    teacherDb.collection("school_config").doc("app_update").set({
      userId: TEACHER_UID,
      latestVersionCode: 99,
      latestVersionName: "9.9",
      apkDownloadUrl: "https://uttargramblhighschool.edu.bd/app.apk",
      releaseNotesBn: "",
      forceSyncNonce: 9,
      updatedAt: now,
    })
  );
});

test("Fee Payments & Official Payment Accounts Config RBAC", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const otherParentDb = testEnv.authenticatedContext("parent_user_2", {
    email: "parent2@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // Admin sets official bKash / Nagad / Rocket / Krishi Bank accounts
  await assertSucceeds(
    adminDb.collection("school_config").doc("payment_accounts").set({
      userId: ADMIN_UID,
      bkashNumber: "01718220269",
      bkashType: "মার্চেন্ট পেমেন্ট",
      nagadNumber: "01718220269",
      nagadType: "সেন্ড মানি",
      rocketNumber: "01718220269",
      rocketType: "এজেন্ট",
      krishiBankAccountName: "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়",
      krishiBankAccountNumber: "1234567890",
      krishiBankBranch: "মহাদেবপুর শাখা, নওগাঁ",
      krishiBankRouting: "035641485",
      examFeeDefault: 350,
      sessionFeeDefault: 500,
      admissionFeeDefault: 800,
      formFillupFeeDefault: 1800,
      registrationFeeDefault: 300,
      utilityFeeDefault: 200,
      updatedAt: now,
    })
  );

  // Signed-in parent can read payment accounts, cannot overwrite them
  await assertSucceeds(parentDb.collection("school_config").doc("payment_accounts").get());
  await assertFails(
    parentDb.collection("school_config").doc("payment_accounts").update({
      bkashNumber: "01999999999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guardian submits pending fee payment
  const validFee = {
    userId: PARENT_UID,
    payerEmail: "parent1@gmail.com",
    studentName: "তানভীর আহমেদ",
    schoolClass: "৬",
    roll: "1",
    feeType: "পরীক্ষার ফি",
    paymentMethod: "বিকাশ",
    amountBdt: 350,
    transactionId: "TRX8A92K10",
    payerAccountMasked: "****5678",
    paymentDate: "2026-11-27",
    receiptNumber: "",
    note: "অর্ধবার্ষিক পরীক্ষার ফি",
    status: "pending",
    verifiedByName: "",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(parentDb.collection("fee_payments").doc("fee_1").set(validFee));
  await assertSucceeds(parentDb.collection("fee_payments").doc("fee_1").get());
  await assertSucceeds(parentDb.collection("fee_payments").where("userId", "==", PARENT_UID).get());

  // Guardian CANNOT submit pre-verified fee, or read another user's fee receipt
  await assertFails(
    parentDb.collection("fee_payments").doc("fee_spoof").set({ ...validFee, status: "verified" })
  );
  await assertFails(otherParentDb.collection("fee_payments").doc("fee_1").get());
  await assertFails(otherParentDb.collection("fee_payments").where("userId", "==", PARENT_UID).get());
  await assertFails(
    parentDb.collection("fee_payments").doc("fee_1").update({
      status: "verified",
      receiptNumber: "UGHS-FAKE",
      verifiedByName: "Parent",
      note: "Self-approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(teacherDb.collection("fee_payments").doc("fee_1").get());

  // Admin reads all and verifies fee payment
  await assertSucceeds(adminDb.collection("fee_payments").get());
  await assertSucceeds(
    adminDb.collection("fee_payments").doc("fee_1").update({
      status: "verified",
      receiptNumber: "UGHS-20261127-0001",
      verifiedByName: "মোঃ মামুনুর রশিদ",
      note: "যাচাইকৃত",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student Photos, Online Live Classes, and Recorded Class Videos RBAC", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // 1. Student & ParentPortalProjection allow optional photoBase64 and HTTPS photoUrl
  await assertSucceeds(
    adminDb.collection("students").doc("st_photo_1").set({
      userId: ADMIN_UID,
      schoolClass: "৬",
      roll: "1",
      name: "তানভীর আহমেদ",
      admissionDate: "2026-01-10",
      guardian: "মোঃ রফিকুল ইসলাম",
      phone: "",
      relation: "পিতা",
      father: "মোঃ রফিকুল ইসলাম",
      photoBase64: "data_base64_sample_jpeg_123456",
      photoUrl: "https://uttargramblhighschool.edu.bd/students/st1.jpg",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("parent_portals").doc("st_photo_1").set({
      studentId: "st_photo_1",
      schoolClass: "৬",
      roll: "1",
      name: "তানভীর আহমেদ",
      guardian: "মোঃ রফিকুল ইসলাম",
      father: "মোঃ রফিকুল ইসলাম",
      maskedPhone: "",
      publishedResults: {},
      photoBase64: "data_base64_sample_jpeg_123456",
      photoUrl: "https://uttargramblhighschool.edu.bd/students/st1.jpg",
      updatedAt: now,
    })
  );
  // HTTP (non-HTTPS) photoUrl must be rejected
  await assertFails(
    adminDb.collection("students").doc("st_photo_http").set({
      userId: ADMIN_UID,
      schoolClass: "৬",
      roll: "2",
      name: "অন্য শিক্ষার্থী",
      admissionDate: "2026-01-10",
      guardian: "অভিভাবক",
      phone: "",
      relation: "পিতা",
      father: "পিতা",
      photoBase64: "",
      photoUrl: "http://uttargramblhighschool.edu.bd/unsafe.jpg",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Online Live Classes: Staff creates/updates/deletes own, signed-in reads, Guardian denied writes, non-HTTPS denied
  await assertSucceeds(
    teacherDb.collection("online_classes").doc("live_1").set({
      userId: TEACHER_UID,
      schoolClass: "৮",
      subject: "বিজ্ঞান",
      title: "পদার্থ ও শক্তির রূপান্তর",
      teacherName: "মো: মামুনুর রশিদ",
      teacherEmail: TEACHER_EMAIL,
      meetingUrl: "https://meet.google.com/abc-defg-hij",
      scheduledDate: "2026-11-28",
      timeRange: "সকাল ১০:০০ - ১০:৪৫",
      liveNow: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("online_classes").get());
  await assertFails(unauthDb.collection("online_classes").get());
  await assertFails(
    parentDb.collection("online_classes").doc("live_parent").set({
      userId: PARENT_UID,
      schoolClass: "৮",
      subject: "গণিত",
      title: "Fake Live Class",
      teacherName: "Parent",
      teacherEmail: PARENT_TOKEN.email,
      meetingUrl: "https://meet.google.com/xyz-uvwx-yz",
      scheduledDate: "2026-11-28",
      timeRange: "১০:০০",
      liveNow: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    teacherDb.collection("online_classes").doc("live_http").set({
      userId: TEACHER_UID,
      schoolClass: "৮",
      subject: "গণিত",
      title: "Insecure HTTP link",
      teacherName: "মো: মামুনুর রশিদ",
      teacherEmail: TEACHER_EMAIL,
      meetingUrl: "http://insecure.example.com/class",
      scheduledDate: "2026-11-28",
      timeRange: "১০:০০",
      liveNow: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Recorded Class Videos: Staff uploads/updates, signed-in watches, Guardian denied writes, Admin can delete any
  await assertSucceeds(
    teacherDb.collection("recorded_classes").doc("rec_1").set({
      userId: TEACHER_UID,
      schoolClass: "৯",
      subject: "রসায়ন",
      title: "পর্যায় সারণি পরিচিতি",
      description: "অধ্যায় ৪ এর পূর্ণাঙ্গ লেকচার",
      teacherName: "মো: মামুনুর রশিদ",
      teacherEmail: TEACHER_EMAIL,
      videoUrl: "https://youtu.be/dQw4w9WgXcQ",
      thumbnailBase64: "thumb_base64_sample_12345",
      videoBase64: "",
      localFileRef: "",
      durationLabel: "২৫ মিনিট",
      recordedDate: "2026-11-27",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Empty source (no videoUrl, videoBase64, or localFileRef) must fail
  await assertFails(
    teacherDb.collection("recorded_classes").doc("rec_empty").set({
      userId: TEACHER_UID,
      schoolClass: "৯",
      subject: "রসায়ন",
      title: "Empty video",
      description: "",
      teacherName: "মো: মামুনুর রশিদ",
      teacherEmail: TEACHER_EMAIL,
      videoUrl: "",
      thumbnailBase64: "",
      videoBase64: "",
      localFileRef: "",
      durationLabel: "",
      recordedDate: "2026-11-27",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("recorded_classes").get());
  await assertFails(parentDb.collection("recorded_classes").doc("rec_1").delete());
  await assertSucceeds(adminDb.collection("recorded_classes").doc("rec_1").delete());
});

test("Security Hardening: Zero phone leak, SSRF/UserInfo URL denial, and email spoofing blocks", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const unverifiedDb = testEnv.authenticatedContext("unverified_uid", {
    email: "unverified@gmail.com",
    email_verified: false,
  }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Unverified accounts cannot read shared collections or submit records
  await assertFails(unverifiedDb.collection("notices").get());
  await assertFails(unverifiedDb.collection("parent_portals").get());
  await assertFails(unverifiedDb.collection("online_classes").get());
  await assertFails(
    unverifiedDb.collection("applications").doc("ADM-UNVER").set(
      validApplicationPayload("unverified_uid", "unverified@gmail.com")
    )
  );

  // 2. Writing a real phone number into /students or non-empty maskedPhone into /parent_portals MUST fail
  await assertFails(
    adminDb.collection("students").doc("st_leak").set(
      validStudentPayload(ADMIN_UID, { phone: "01711223344" })
    )
  );
  await assertFails(
    adminDb.collection("parent_portals").doc("st_leak").set({
      studentId: "st_leak",
      schoolClass: "৬",
      roll: "99",
      name: "Test",
      guardian: "Guardian",
      father: "Father",
      maskedPhone: "01711223344",
      publishedResults: {},
      updatedAt: now,
    })
  );

  // 3. Official App Update link succeeds, while SSRF localhost / private IP / userInfo spoofing fails
  await assertSucceeds(
    adminDb.collection("school_config").doc("app_update").set({
      userId: ADMIN_UID,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      apkDownloadUrl: "https://ais-pre-433i6ewl3giutcyin6qxen-726110073337.asia-east1.run.app",
      releaseNotesBn: "নিরাপদ অফিশিয়াল আপডেট লিংক",
      forceSyncNonce: 5,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("school_config").doc("app_update").set({
      userId: ADMIN_UID,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      apkDownloadUrl: "https://169.254.169.254/latest/meta-data",
      releaseNotesBn: "SSRF must fail",
      forceSyncNonce: 6,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("school_config").doc("app_update").set({
      userId: ADMIN_UID,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      apkDownloadUrl: "https://uttargramblhighschool.edu.bd@evil.com/app.apk",
      releaseNotesBn: "UserInfo spoof must fail",
      forceSyncNonce: 7,
      updatedAt: now,
    })
  );

  // 4. Verified user cannot spoof someone else's email on admission or fee payment
  await assertFails(
    parentDb.collection("applications").doc("ADM-EMAIL-SPOOF").set(
      validApplicationPayload(PARENT_UID, "mamunur399@gmail.com")
    )
  );
  await assertFails(
    parentDb.collection("fee_payments").doc("fee_email_spoof").set({
      userId: PARENT_UID,
      payerEmail: "mamunur399@gmail.com",
      studentName: "Test Student",
      schoolClass: "৬",
      roll: "1",
      feeType: "পরীক্ষার ফি",
      paymentMethod: "বিকাশ",
      amountBdt: 350,
      transactionId: "TRX99887766",
      payerAccountMasked: "****1234",
      paymentDate: "2026-11-28",
      receiptNumber: "",
      note: "",
      status: "pending",
      verifiedByName: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Classroom CCTV Rooms & School Letterhead Pad RBAC and Validation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // 1. Classroom CCTV Rooms: Admin creates/updates with optional validated HTTPS streamUrl; verified reads; Teacher & Guardian denied writes
  const validRoom = {
    userId: ADMIN_UID,
    roomNumber: "কক্ষ ৬",
    roomName: "ষষ্ঠ শ্রেণি কক্ষ",
    schoolClass: "৬",
    cameraLabel: "Room 06 HD IP Camera",
    streamUrl: "https://cctv.uttargramblhighschool.edu.bd/room6",
    isOnline: true,
    statusNote: "লাইভ মনিটরিং সক্রিয়",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("cctv_rooms").doc("cam_room_6").set(validRoom));
  await assertSucceeds(adminDb.collection("cctv_rooms").doc("cam_room_6").update({
    isOnline: false,
    statusNote: "রক্ষণাবেক্ষণ চলছে",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(adminDb.collection("cctv_rooms").get());
  await assertSucceeds(adminDb.collection("cctv_rooms").doc("cam_room_6").get());
  await assertFails(teacherDb.collection("cctv_rooms").get());
  await assertFails(teacherDb.collection("cctv_rooms").doc("cam_room_6").get());
  await assertFails(parentDb.collection("cctv_rooms").get());
  await assertFails(parentDb.collection("cctv_rooms").doc("cam_room_6").get());
  await assertFails(unauthDb.collection("cctv_rooms").get());
  await assertFails(teacherDb.collection("cctv_rooms").doc("cam_room_7").set({ ...validRoom, userId: TEACHER_UID }));
  await assertFails(parentDb.collection("cctv_rooms").doc("cam_room_8").set({ ...validRoom, userId: PARENT_UID }));
  await assertFails(parentDb.collection("cctv_rooms").doc("cam_room_6").delete());

  // Unsafe HTTP / private IP / userinfo stream URLs in cctv_rooms MUST fail
  await assertFails(
    adminDb.collection("cctv_rooms").doc("cam_http").set({
      ...validRoom,
      streamUrl: "http://192.168.1.50/stream",
    })
  );
  await assertFails(
    adminDb.collection("cctv_rooms").doc("cam_ssrf").set({
      ...validRoom,
      streamUrl: "https://192.168.1.50/stream",
    })
  );

  // 2. Letterhead Pads: Staff (Admin & Teacher) can create/read/update; Guardian & Unauthenticated denied; email spoofing denied; Admin-only delete
  const teacherPad = {
    userId: TEACHER_UID,
    templateType: "attestation",
    referenceNo: "উদ্বি/২০২৬/০১",
    docDate: "2026-11-28",
    title: "প্রত্যয়নপত্র — তানভীর আহমেদ",
    recipient: "সংশ্লিষ্ট কর্তৃপক্ষ",
    bodyText: "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, তানভীর আহমেদ আমাদের বিদ্যালয়ের নিয়মিত শিক্ষার্থী।",
    tableEncoded: "COLS:বিষয়|মন্তব্য\nROWS:আচরণ|উত্তম",
    includeTable: true,
    creatorName: "মোঃ রহিম উদ্দিন",
    creatorEmail: TEACHER_EMAIL,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(teacherDb.collection("letterhead_pads").doc("pad_1").set(teacherPad));
  await assertSucceeds(teacherDb.collection("letterhead_pads").get());
  await assertSucceeds(adminDb.collection("letterhead_pads").get());
  await assertSucceeds(
    teacherDb.collection("letterhead_pads").doc("pad_1").update({
      title: "প্রত্যয়নপত্র — সংশোধিত",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Email spoofing, invalid templateType, and Guardian access MUST fail
  await assertFails(
    teacherDb.collection("letterhead_pads").doc("pad_spoof").set({
      ...teacherPad,
      creatorEmail: "mamunur399@gmail.com",
    })
  );
  await assertFails(
    teacherDb.collection("letterhead_pads").doc("pad_bad_tpl").set({
      ...teacherPad,
      templateType: "unknown_type",
    })
  );
  await assertFails(parentDb.collection("letterhead_pads").get());
  await assertFails(parentDb.collection("letterhead_pads").doc("pad_1").get());
  await assertFails(
    parentDb.collection("letterhead_pads").doc("pad_parent").set({
      ...teacherPad,
      userId: PARENT_UID,
      creatorEmail: "parent1@gmail.com",
    })
  );
  await assertFails(unauthDb.collection("letterhead_pads").get());

  // Teacher CANNOT delete letterhead_pads; Admin CAN delete
  await assertFails(teacherDb.collection("letterhead_pads").doc("pad_1").delete());
  await assertSucceeds(adminDb.collection("letterhead_pads").doc("pad_1").delete());
});

test("Question Papers, Live Quiz Sessions, and Instant Submissions RBAC and Validation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // 1. Live Quiz Sessions: Staff can publish & update; Guardian can read; Guardian/Unauth cannot write; invalid duration/email spoofing rejected
  const liveSession = {
    userId: ADMIN_UID,
    roomCode: "UDHS-2026",
    subjectLine: "৯ম শ্রেণি — গণিত ও বিজ্ঞান",
    topic: "বীজগাণিতিক রাশি মূল্যায়ন",
    durationMinutes: 15,
    boardNote: "সবাই মনোযোগ দিয়ে উত্তর দাও।",
    active: true,
    questionsJson: '[{"id":"q1","type":"mcq","question":"2+2=?","optK":"3","optKh":"4","optG":"5","optGh":"6","correctKey":"খ"}]',
    teacherName: "মোঃ মামুনুর রশিদ",
    teacherEmail: "mamunur399@gmail.com",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("live_quiz_sessions").doc("primary_live_room").set(liveSession));
  await assertSucceeds(
    teacherDb.collection("live_quiz_sessions").doc("primary_live_room").update({
      topic: "সংশোধিত লাইভ টপিক",
      teacherName: "মোঃ রহিম উদ্দিন",
      teacherEmail: TEACHER_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(parentDb.collection("live_quiz_sessions").get());
  await assertFails(unauthDb.collection("live_quiz_sessions").get());
  await assertFails(
    parentDb.collection("live_quiz_sessions").doc("hack_room").set({
      ...liveSession,
      userId: PARENT_UID,
      teacherEmail: "parent1@gmail.com",
    })
  );
  await assertFails(
    teacherDb.collection("live_quiz_sessions").doc("bad_room").set({
      ...liveSession,
      userId: TEACHER_UID,
      teacherEmail: TEACHER_EMAIL,
      durationMinutes: 999,
    })
  );
  await assertFails(teacherDb.collection("live_quiz_sessions").doc("primary_live_room").delete());

  // 2. Live Quiz Submissions: Verified Guardian/Student can create own submission & read ONLY own scoped list; Staff reads/deletes; updates denied
  const parentSubmission = {
    userId: PARENT_UID,
    sessionId: "primary_live_room",
    roomCode: "UDHS-2026",
    studentName: "রাফিউল ইসলাম",
    roll: "১০১",
    schoolClass: "৯ম",
    score: 4,
    total: 5,
    percentage: 80,
    grade: "A+",
    answersJson: '{"q1":"খ"}',
    submittedByEmail: "parent1@gmail.com",
    createdAt: now,
  };
  await assertSucceeds(parentDb.collection("live_quiz_submissions").doc("sub_1").set(parentSubmission));
  await assertSucceeds(
    parentDb.collection("live_quiz_submissions").where("userId", "==", PARENT_UID).get()
  );
  // Unfiltered list by guardian must fail; Staff unfiltered list succeeds
  await assertFails(parentDb.collection("live_quiz_submissions").get());
  await assertSucceeds(teacherDb.collection("live_quiz_submissions").get());
  await assertSucceeds(adminDb.collection("live_quiz_submissions").get());
  // Spoofed email or out-of-range percentage must fail; update must fail
  await assertFails(
    parentDb.collection("live_quiz_submissions").doc("sub_spoof").set({
      ...parentSubmission,
      submittedByEmail: "mamunur399@gmail.com",
    })
  );
  await assertFails(
    parentDb.collection("live_quiz_submissions").doc("sub_bad_pct").set({
      ...parentSubmission,
      percentage: 150,
    })
  );
  await assertFails(
    parentDb.collection("live_quiz_submissions").doc("sub_1").update({ score: 5, percentage: 100 })
  );
  await assertFails(parentDb.collection("live_quiz_submissions").doc("sub_1").delete());
  await assertSucceeds(teacherDb.collection("live_quiz_submissions").doc("sub_1").delete());

  // 3. Saved Question Papers: Staff-only read/write; Guardian & Unauth denied; owner or Admin can delete
  const teacherPaper = {
    userId: TEACHER_UID,
    title: "বার্ষিক গণিত পরীক্ষা - ২০২৬",
    schoolClass: "৯ম শ্রেণি",
    subject: "গণিত",
    examName: "বার্ষিক পরীক্ষা - ২০২৬",
    fullMarks: "১০০",
    timeLabel: "৩ ঘণ্টা",
    questionsJson: '[{"id":"q1","type":"cq","stimulus":"x+1/x=4"}]',
    creatorName: "মোঃ রহিম উদ্দিন",
    creatorEmail: TEACHER_EMAIL,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(teacherDb.collection("question_papers").doc("paper_1").set(teacherPaper));
  await assertSucceeds(teacherDb.collection("question_papers").get());
  await assertSucceeds(adminDb.collection("question_papers").get());
  await assertSucceeds(
    teacherDb.collection("question_papers").doc("paper_1").update({
      title: "সংশোধিত গণিত প্রশ্নপত্র",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(parentDb.collection("question_papers").get());
  await assertFails(unauthDb.collection("question_papers").get());
  await assertFails(
    parentDb.collection("question_papers").doc("paper_p").set({
      ...teacherPaper,
      userId: PARENT_UID,
      creatorEmail: "parent1@gmail.com",
    })
  );
  await assertSucceeds(teacherDb.collection("question_papers").doc("paper_1").delete());
  await assertSucceeds(adminDb.collection("live_quiz_sessions").doc("primary_live_room").delete());
});

test("SSC Examinees Coaching Routine RBAC and Validation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  const validSlot = {
    userId: ADMIN_UID,
    dayOfWeek: "রবিবার",
    batchName: "বিজ্ঞান",
    timeRange: "০৮:৩০ - ০৯:১৫",
    subject: "পদার্থবিজ্ঞান",
    teacherName: "মোঃ মামুনুর রশিদ",
    teacherEmail: "mamunur399@gmail.com",
    room: "কক্ষ ১০",
    topicNote: "গতি ও বল সৃজনশীল",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(adminDb.collection("ssc_coaching_routines").doc("ssc_1").set(validSlot));
  await assertSucceeds(parentDb.collection("ssc_coaching_routines").get());
  await assertSucceeds(teacherDb.collection("ssc_coaching_routines").get());
  await assertFails(unauthDb.collection("ssc_coaching_routines").get());

  await assertSucceeds(
    adminDb.collection("ssc_coaching_routines").doc("ssc_1").update({
      topicNote: "সংশোধিত অধ্যায় ৩",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher & Guardian cannot create/update/delete SSC coaching routine
  await assertFails(
    teacherDb.collection("ssc_coaching_routines").doc("ssc_t").set({ ...validSlot, userId: TEACHER_UID })
  );
  await assertFails(
    parentDb.collection("ssc_coaching_routines").doc("ssc_p").set({ ...validSlot, userId: PARENT_UID })
  );
  await assertFails(teacherDb.collection("ssc_coaching_routines").doc("ssc_1").delete());

  // Invalid batchName or ghost field rejected
  await assertFails(
    adminDb.collection("ssc_coaching_routines").doc("ssc_bad").set({ ...validSlot, batchName: "বাণিজ্য" })
  );
  await assertFails(
    adminDb.collection("ssc_coaching_routines").doc("ssc_ghost").set({ ...validSlot, extraField: "hack" })
  );

  await assertSucceeds(adminDb.collection("ssc_coaching_routines").doc("ssc_1").delete());
});

test("Teacher Assignments, Locked Subject Marks Sheets Isolation, and Junior Scholarship ExamType", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const otherTeacherUid = "other_teacher_uid";
  const otherTeacherEmail = "teacher2@gmail.com";
  const otherTeacherDb = testEnv
    .authenticatedContext(otherTeacherUid, { email: otherTeacherEmail, email_verified: true })
    .firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);
  await assertSucceeds(
    adminDb.collection("staff_directory").doc(otherTeacherEmail).set({
      email: otherTeacherEmail,
      name: "অন্য শিক্ষক",
      designation: "সহকারী শিক্ষক",
      assignedClass: "৯",
      role: "teacher",
      addedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. জুনিয়র বৃত্তি examType works in exam_routines
  await assertSucceeds(
    adminDb.collection("exam_routines").doc("jr_sch_1").set({
      userId: ADMIN_UID,
      schoolClass: "৮",
      examType: "জুনিয়র বৃত্তি",
      examDate: "০৮/১২/২০২৬",
      timeRange: "১০:০০ - ০১:০০",
      subject: "বাংলা",
      room: "হল-১",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Teacher Assignments: Admin CRUD, Teacher reads ONLY own filtered query
  const assignmentDoc = {
    userId: ADMIN_UID,
    teacherEmail: TEACHER_EMAIL,
    teacherName: "মোঃ রহিম উদ্দিন",
    schoolClass: "৬",
    subjectKey: "math",
    subjectName: "গণিত",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("teacher_assignments").doc("assign_1").set(assignmentDoc));
  await assertSucceeds(
    teacherDb.collection("teacher_assignments").where("teacherEmail", "==", TEACHER_EMAIL).get()
  );
  await assertSucceeds(teacherDb.collection("teacher_assignments").doc("assign_1").get());
  await assertFails(teacherDb.collection("teacher_assignments").get());
  await assertFails(otherTeacherDb.collection("teacher_assignments").doc("assign_1").get());
  await assertFails(
    teacherDb.collection("teacher_assignments").doc("assign_hack").set({
      ...assignmentDoc,
      userId: TEACHER_UID,
    })
  );
  await assertFails(parentDb.collection("teacher_assignments").get());

  // 3. Subject Marks Sheets: Teacher-isolated draft, lock, immutable once locked, Admin unlock & delete
  const sheetId = "6_annual_math";
  const draftSheet = {
    userId: TEACHER_UID,
    schoolClass: "৬",
    examType: "বার্ষিক",
    subjectKey: "math",
    subjectName: "গণিত",
    teacherEmail: TEACHER_EMAIL,
    teacherName: "মোঃ রহিম উদ্দিন",
    updatedByEmail: TEACHER_EMAIL,
    locked: false,
    maxTotal: 100,
    entryCount: 1,
    resultDate: "2026-12-07",
    entries: {
      student_1: { studentId: "student_1", roll: "1", name: "তানভীর", cq: 60, mcq: 25, practical: 0, total: 85, grade: "A+" },
    },
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(teacherDb.collection("subject_marks_sheets").doc(sheetId).set(draftSheet));
  await assertSucceeds(
    teacherDb.collection("subject_marks_sheets").where("teacherEmail", "==", TEACHER_EMAIL).get()
  );
  // Cross-teacher, unfiltered list, and guardian read MUST fail
  await assertFails(teacherDb.collection("subject_marks_sheets").get());
  await assertFails(otherTeacherDb.collection("subject_marks_sheets").doc(sheetId).get());
  await assertFails(parentDb.collection("subject_marks_sheets").doc(sheetId).get());
  await assertFails(unauthDb.collection("subject_marks_sheets").doc(sheetId).get());

  // Teacher cannot spoof another teacher's email on create
  await assertFails(
    teacherDb.collection("subject_marks_sheets").doc("6_annual_science").set({
      ...draftSheet,
      subjectKey: "science",
      teacherEmail: otherTeacherEmail,
    })
  );

  // Teacher can update unlocked sheet and lock it
  await assertSucceeds(
    teacherDb.collection("subject_marks_sheets").doc(sheetId).update({
      locked: true,
      entryCount: 1,
      updatedByEmail: TEACHER_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once locked == true, teacher CANNOT modify or unlock it, and CANNOT delete it
  await assertFails(
    teacherDb.collection("subject_marks_sheets").doc(sheetId).update({
      locked: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(teacherDb.collection("subject_marks_sheets").doc(sheetId).delete());

  // Admin can list all, unlock locked sheet, and delete
  await assertSucceeds(adminDb.collection("subject_marks_sheets").get());
  await assertSucceeds(
    adminDb.collection("subject_marks_sheets").doc(sheetId).update({
      locked: false,
      updatedByEmail: "mamunur399@gmail.com",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(adminDb.collection("subject_marks_sheets").doc(sheetId).delete());
  await assertSucceeds(adminDb.collection("teacher_assignments").doc("assign_1").delete());
});

test("SSC Candidate 2027 class ('এসএসসি পরীক্ষার্থী ২০২৭') works for promotion, routines, attendance & marks", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const now = new Date(Date.now() - 5000);
  const sscClass = "এসএসসি পরীক্ষার্থী ২০২৭";

  await seedAssistantTeacher(adminDb);

  // 1. Admin creates and promotes student to SSC Candidate 2027
  await assertSucceeds(
    adminDb.collection("students").doc("ssc_stu_1").set({
      userId: ADMIN_UID,
      schoolClass: "১০",
      roll: "1",
      name: "সাদিয়া আক্তার",
      guardian: "মোঃ করিম",
      phone: "",
      relation: "পিতা",
      father: "মোঃ করিম",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("students").doc("ssc_stu_1").update({
      schoolClass: sscClass,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Guardian cannot update student's class
  await assertFails(
    parentDb.collection("students").doc("ssc_stu_1").update({
      schoolClass: "৯",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // 2. Parent portal sync supports SSC Candidate 2027
  await assertSucceeds(
    adminDb.collection("parent_portals").doc("ssc_stu_1").set({
      studentId: "ssc_stu_1",
      schoolClass: sscClass,
      roll: "1",
      name: "সাদিয়া আক্তার",
      guardian: "মোঃ করিম",
      father: "মোঃ করিম",
      maskedPhone: "",
      publishedResults: {},
      updatedAt: now,
    })
  );

  // 3. Routine & Attendance support SSC Candidate 2027
  await assertSucceeds(
    adminDb.collection("class_routines").doc("ssc_2027_sun_1").set({
      userId: ADMIN_UID,
      schoolClass: sscClass,
      dayOfWeek: "রবিবার",
      periodNumber: 1,
      timeRange: "10.15-11.15",
      subject: "বাংলা ১ম",
      teacherName: "মোঃ কায়েম উদ্দীন",
      room: "কক্ষ ১০",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("attendance").doc("ssc_2027_2026-12-08").set({
      userId: TEACHER_UID,
      schoolClass: sscClass,
      date: "2026-12-08",
      statuses: { "1": "P" },
      markedByUid: TEACHER_UID,
      markedByName: "মোঃ রহিম উদ্দিন",
      markedByEmail: TEACHER_EMAIL,
      markedByRole: "teacher",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Subject Marks Sheet supports SSC Candidate 2027
  await assertSucceeds(
    teacherDb.collection("subject_marks_sheets").doc("ssc_2027_annual_math").set({
      userId: TEACHER_UID,
      schoolClass: sscClass,
      examType: "বার্ষিক",
      subjectKey: "math",
      subjectName: "গণিত",
      teacherEmail: TEACHER_EMAIL,
      teacherName: "মোঃ রহিম উদ্দিন",
      updatedByEmail: TEACHER_EMAIL,
      locked: false,
      maxTotal: 100,
      entryCount: 1,
      resultDate: "2026-12-08",
      entries: {
        ssc_stu_1: { studentId: "ssc_stu_1", roll: "1", name: "সাদিয়া আক্তার", cq: 65, mcq: 25, practical: 0, total: 90, grade: "A+" },
      },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Clean up
  await assertSucceeds(adminDb.collection("subject_marks_sheets").doc("ssc_2027_annual_math").delete());
  await assertSucceeds(adminDb.collection("attendance").doc("ssc_2027_2026-12-08").delete());
  await assertSucceeds(adminDb.collection("class_routines").doc("ssc_2027_sun_1").delete());
  await assertSucceeds(adminDb.collection("parent_portals").doc("ssc_stu_1").delete());
  await assertSucceeds(adminDb.collection("students").doc("ssc_stu_1").delete());
});

test("SSC extra class completion logs are writable by staff and tracked/managed by Admin", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  const validLog = {
    userId: TEACHER_UID,
    slotId: "ssc_sun_1",
    coachingDate: "2026-12-08",
    dayOfWeek: "রবিবার",
    timeRange: "১০.০০ – ১০.৪৫",
    subject: "গণিত",
    teacherName: "আসগার আলী",
    teacherEmail: TEACHER_EMAIL,
    status: "completed",
    note: "সৃজনশীল অধ্যায় ৩ সম্পন্ন",
    recordedByName: "মোঃ রহিম উদ্দিন",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(teacherDb.collection("ssc_coaching_logs").doc("log_1").set(validLog));
  await assertSucceeds(adminDb.collection("ssc_coaching_logs").get());
  await assertFails(parentDb.collection("ssc_coaching_logs").get());
  await assertFails(unauthDb.collection("ssc_coaching_logs").get());
  await assertFails(
    parentDb.collection("ssc_coaching_logs").doc("log_p").set({ ...validLog, userId: PARENT_UID })
  );
  await assertFails(teacherDb.collection("ssc_coaching_logs").doc("log_1").delete());
  await assertSucceeds(adminDb.collection("ssc_coaching_logs").doc("log_1").delete());
});

test("Editable exam_instructions config, 30-MCQ live quiz payload, and chapter_notes RBAC", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, TEACHER_TOKEN).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, PARENT_TOKEN).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  await seedAssistantTeacher(adminDb);

  // 1. Editable exam_instructions in school_config: Admin writes, verified users read, Teacher/Guardian denied writes
  const instructionsDoc = {
    userId: ADMIN_UID,
    routineInstructions: "১. পরীক্ষা শুরুর ৩০ মিনিট আগে আসন গ্রহণ করতে হবে।\n২. প্রবেশপত্র সাথে আনতে হবে।",
    admitInstructions: "১. মূল প্রবেশপত্র ছাড়া পরীক্ষার হলে প্রবেশ নিষিদ্ধ।\n২. মোবাইল ফোন বহন সম্পূর্ণ নিষিদ্ধ।",
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("school_config").doc("exam_instructions").set(instructionsDoc));
  await assertSucceeds(parentDb.collection("school_config").doc("exam_instructions").get());
  await assertSucceeds(teacherDb.collection("school_config").doc("exam_instructions").get());
  await assertFails(unauthDb.collection("school_config").doc("exam_instructions").get());
  await assertFails(
    teacherDb.collection("school_config").doc("exam_instructions").set({ ...instructionsDoc, userId: TEACHER_UID })
  );
  await assertFails(
    parentDb.collection("school_config").doc("exam_instructions").set({ ...instructionsDoc, userId: PARENT_UID })
  );

  // 2. Live quiz supports 30+ MCQs (> 60KB payload up to 160KB)
  const thirtyMcqs = Array.from({ length: 30 }, (_, i) => ({
    id: `q_${i + 1}`,
    type: "mcq",
    question: `প্রশ্ন ${i + 1}: নিচের কোনটি সঠিক তথ্য ও গাণিতিক বিশ্লেষণ নির্দেশ করে? ${"বিস্তারিত ".repeat(260)}`,
    optK: "ক বিকল্প উত্তর",
    optKh: "খ বিকল্প উত্তর",
    optG: "গ বিকল্প উত্তর",
    optGh: "ঘ বিকল্প উত্তর",
    correctKey: "খ",
  }));
  const largeQuestionsJson = JSON.stringify(thirtyMcqs);
  assert.ok(largeQuestionsJson.length > 60000 && largeQuestionsJson.length < 160000);
  await assertSucceeds(
    teacherDb.collection("live_quiz_sessions").doc("quiz_30").set({
      userId: TEACHER_UID,
      roomCode: "UDHS-30",
      subjectLine: "৯ম শ্রেণি — গণিত",
      topic: "৩০টি প্রশ্নের মডেল পরীক্ষা",
      durationMinutes: 30,
      boardNote: "৩০ মিনিটে ৩০টি প্রশ্নের উত্তর দাও।",
      active: true,
      questionsJson: largeQuestionsJson,
      teacherName: "মোঃ রহিম উদ্দিন",
      teacherEmail: TEACHER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("live_quiz_sessions").doc("quiz_30").delete());

  // 3. Chapter Notes: Staff creates/edits, Admin manages, Verified users read, Guardian/Unauth cannot write
  const validNote = {
    userId: TEACHER_UID,
    schoolClass: "৯",
    subject: "পদার্থবিজ্ঞান",
    noteDate: "2026-12-12",
    chapterTitle: "অধ্যায় ৩: বল ও গতির সমীকরণ",
    noteContent: "নিউটনের দ্বিতীয় সূত্র: F = ma এবং ভরবেগের সংরক্ষণ সূত্র আলোচনা।",
    attachmentName: "chapter3_notes.pdf",
    attachmentMime: "application/pdf",
    attachmentBase64: "JVBERi0xLjQKJcOkw7zDtsOf",
    teacherName: "মোঃ রহিম উদ্দিন",
    teacherEmail: TEACHER_EMAIL,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(teacherDb.collection("chapter_notes").doc("note_1").set(validNote));
  await assertSucceeds(parentDb.collection("chapter_notes").get());
  await assertSucceeds(teacherDb.collection("chapter_notes").get());
  await assertFails(unauthDb.collection("chapter_notes").get());
  await assertFails(
    parentDb.collection("chapter_notes").doc("note_p").set({
      ...validNote,
      userId: PARENT_UID,
      teacherEmail: "parent1@gmail.com",
    })
  );
  await assertFails(
    teacherDb.collection("chapter_notes").doc("note_spoof").set({
      ...validNote,
      teacherEmail: "mamunur399@gmail.com",
    })
  );
  await assertSucceeds(
    teacherDb.collection("chapter_notes").doc("note_1").update({
      chapterTitle: "অধ্যায় ৩: বল ও ঘর্ষণ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(parentDb.collection("chapter_notes").doc("note_1").delete());
  await assertSucceeds(teacherDb.collection("chapter_notes").doc("note_1").delete());
  await assertSucceeds(adminDb.collection("school_config").doc("exam_instructions").delete());
});



