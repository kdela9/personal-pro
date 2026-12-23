const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "trainer_alice_01";
const BOB_UID = "trainer_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

test("Unauthenticated users cannot read or write Personal Pro collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
});

test("TrainerProfile: owner CRUD, roleMode, subscriptionStatus, withdrawnCents, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rafael Mendes",
      email: "rafael@personalpro.app",
      specialty: "Hipertrofia & Alta Performance",
      cref: "CREF 091234-G/SP",
      studioName: "Personal Pro Studio",
      roleMode: "TRAINER",
      subscriptionStatus: "TRIAL_7D",
      withdrawnCents: 0,
      onboardingDone: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roleMode: "STUDENT",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      withdrawnCents: 50000,
      updatedAt: pastDate(900),
    })
  );

  // Optional trainer profile photo set & remove
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoData: "",
      updatedAt: pastDate(700),
    })
  );

  // Personal's own Pix key + default fixed monthly fee config
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pixKey: "rafael@personalpro.app",
      pixKeyType: "EMAIL",
      pixRecipientName: "Rafael Mendes",
      defaultMonthlyFeeCents: 35000,
      updatedAt: pastDate(650),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Students: VIP invite token, clinical injury alerts, workoutReleased gate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").set({
      userId: ALICE_UID,
      fullName: "Camila Duarte",
      goal: "Hipertrofia & Definição",
      planTier: "VIP_BLACK",
      status: "ACTIVE",
      monthlyFeeCents: 45000,
      adherencePercent: 94,
      weightKg: 62.4,
      bodyFatPercent: 17.5,
      weeklyFrequency: 5,
      injuryAlerts: "Condromalácia Grau 2 no joelho direito",
      inviteToken: "VIP-8K4M",
      inviteActivated: false,
      workoutReleased: false,
      notes: "Evitar impacto alto",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Activate invite
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      inviteActivated: true,
      status: "ACTIVE",
      updatedAt: pastDate(1500),
    })
  );

  // Release workout
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      workoutReleased: true,
      updatedAt: pastDate(1000),
    })
  );

  // Optional student profile photo set & remove
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      photoData: "",
      updatedAt: pastDate(800),
    })
  );

  // Update per-student custom or fixed monthly fee
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      monthlyFeeCents: 42000,
      updatedAt: pastDate(750),
    })
  );

  // Student activates invite with own name, goal, and optional photo
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      inviteActivated: true,
      status: "ACTIVE",
      fullName: "Camila Duarte",
      goal: "Ganho de Massa",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: pastDate(700),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
});

test("Workouts (A/B/C + released) & WorkoutLogs (Borg RPE + studentFeedback)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_a").set({
      userId: ALICE_UID,
      title: "Treino A • Superior Força",
      splitTab: "A",
      muscleGroup: "Peito & Costas",
      studentId: "st_01",
      studentName: "Camila Duarte",
      estimatedMinutes: 55,
      rpeTarget: 8,
      templateFlag: false,
      released: true,
      completedCount: 0,
      exercises: [
        { name: "Supino Inclinado Halter", sets: 4, reps: "8-10", weightKg: 22.0, restSec: 75, tempo: "3-1-1-0" },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_01").set({
      userId: ALICE_UID,
      workoutId: "wk_a",
      workoutTitle: "Treino A • Superior Força",
      studentId: "st_01",
      studentName: "Camila Duarte",
      durationMinutes: 48,
      totalVolumeKg: 5280.0,
      completedSets: 16,
      rpeAchieved: 8,
      studentFeedback: "Treino forte, sem desconforto no joelho!",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Logs are immutable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_01").update({
      rpeAchieved: 10,
      updatedAt: pastDate(500),
    })
  );
});

test("Notifications Radar & Daily Habits (Water + Sleep) CRUD and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_01").set({
      userId: ALICE_UID,
      studentName: "Camila Duarte",
      title: "Treino Concluído",
      body: "RPE 8 • Volume 5.280 kg",
      type: "WORKOUT_COMPLETED",
      readFlag: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_01").update({
      readFlag: true,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("2026-11-23").set({
      userId: ALICE_UID,
      dayKey: "2026-11-23",
      waterMl: 1750,
      waterGoalMl: 3000,
      sleepHours: 7.5,
      sleepQuality: "OTIMO",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("2026-11-23").update({
      waterMl: 2000,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
});

test("Multi-device external student: invite ticket, studentLink, scoped access & strict cross-student isolation", async () => {
  const STUDENT_A_UID = "external_student_camila";
  const STRANGER_UID = "stranger_charlie";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const created = pastDate(10000);

  // 1. Trainer Alice sets up profile, two students (st_01 and st_02), released & draft workouts, payments, and invite ticket
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rafael Mendes",
      email: "rafael@personalpro.app",
      specialty: "Hipertrofia",
      cref: "CREF 091234-G/SP",
      studioName: "Personal Pro Studio",
      roleMode: "TRAINER",
      pixKey: "rafael@personalpro.app",
      pixKeyType: "EMAIL",
      pixRecipientName: "Rafael Mendes",
      defaultMonthlyFeeCents: 35000,
      subscriptionStatus: "TRIAL_7D",
      withdrawnCents: 0,
      onboardingDone: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").set({
      userId: ALICE_UID,
      fullName: "Camila Duarte",
      goal: "Hipertrofia",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 35000,
      adherencePercent: 90,
      weightKg: 62.0,
      bodyFatPercent: 18.0,
      weeklyFrequency: 4,
      injuryAlerts: "",
      inviteToken: "RAFA-A1B2-C3D4",
      inviteActivated: false,
      workoutReleased: true,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_02").set({
      userId: ALICE_UID,
      fullName: "Bruno Silva",
      goal: "Emagrecimento",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 40000,
      adherencePercent: 80,
      weightKg: 88.0,
      bodyFatPercent: 22.0,
      weeklyFrequency: 3,
      injuryAlerts: "",
      inviteToken: "RAFA-E5F6-G7H8",
      inviteActivated: false,
      workoutReleased: true,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Published invite ticket for Camila
  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-A1B2-C3D4").set({
      token: "RAFA-A1B2-C3D4",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_01",
      studentName: "Camila Duarte",
      goal: "Hipertrofia",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Released workout for st_01, draft workout for st_01, and released workout for st_02
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_camila_rel").set({
      userId: ALICE_UID,
      title: "Treino A Camila",
      splitTab: "A",
      muscleGroup: "Inferiores",
      studentId: "st_01",
      studentName: "Camila Duarte",
      estimatedMinutes: 50,
      rpeTarget: 8,
      templateFlag: false,
      released: true,
      completedCount: 0,
      exercises: [{ name: "Agachamento", sets: 4, reps: "10", weightKg: 40.0, restSec: 60, tempo: "3-0-1-0" }],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_camila_draft").set({
      userId: ALICE_UID,
      title: "Rascunho B Camila",
      splitTab: "B",
      muscleGroup: "Superiores",
      studentId: "st_01",
      studentName: "Camila Duarte",
      estimatedMinutes: 45,
      rpeTarget: 8,
      templateFlag: false,
      released: false,
      completedCount: 0,
      exercises: [{ name: "Supino", sets: 3, reps: "12", weightKg: 20.0, restSec: 60, tempo: "3-0-1-0" }],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_bruno_rel").set({
      userId: ALICE_UID,
      title: "Treino A Bruno",
      splitTab: "A",
      muscleGroup: "Full Body",
      studentId: "st_02",
      studentName: "Bruno Silva",
      estimatedMinutes: 50,
      rpeTarget: 7,
      templateFlag: false,
      released: true,
      completedCount: 0,
      exercises: [{ name: "Remada", sets: 3, reps: "12", weightKg: 30.0, restSec: 60, tempo: "2-0-1-0" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_camila").set({
      userId: ALICE_UID,
      studentId: "st_01",
      studentName: "Camila Duarte",
      planTier: "GOLD",
      amountCents: 35000,
      dueDateLabel: "Dia 05",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Listing invites is DENIED to everyone (prevents scraping)
  await assertFails(strangerDb.collection("invites").get());

  // 3. Forging a studentLink without a real invite is DENIED
  await assertFails(
    strangerDb.collection("studentLinks").doc(STRANGER_UID).set({
      studentAuthUid: STRANGER_UID,
      trainerUid: ALICE_UID,
      studentId: "st_01",
      inviteToken: "FAKE-TOKEN",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // 4. External student Camila looks up her exact invite token, creates her studentLink, and claims invite
  await assertSucceeds(studentDb.collection("invites").doc("RAFA-A1B2-C3D4").get());
  await assertSucceeds(
    studentDb.collection("studentLinks").doc(STUDENT_A_UID).set({
      studentAuthUid: STUDENT_A_UID,
      trainerUid: ALICE_UID,
      studentId: "st_01",
      inviteToken: "RAFA-A1B2-C3D4",
      createdAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );
  await assertSucceeds(
    studentDb.collection("invites").doc("RAFA-A1B2-C3D4").update({
      claimed: true,
      claimedByUid: STUDENT_A_UID,
      updatedAt: pastDate(1600),
    })
  );

  // Another user trying to claim the already-claimed invite is DENIED
  await assertFails(
    strangerDb.collection("invites").doc("RAFA-A1B2-C3D4").update({
      claimed: true,
      claimedByUid: STRANGER_UID,
      updatedAt: pastDate(1400),
    })
  );

  // 5. External student Camila CAN read her trainer's profile, her own student doc, her released workout, and her own pending payment
  await assertSucceeds(studentDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").get());
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("workouts")
      .where("studentId", "==", "st_01")
      .where("released", "==", true)
      .get()
  );
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("payments")
      .where("studentId", "==", "st_01")
      .get()
  );

  // 6. External student Camila CAN persist her Before/After transformation photos and her own daily habits (water & sleep)
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      beforePhotoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      afterPhotoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: pastDate(1200),
    })
  );
  // Can observe non-existent today habit doc for her own studentId
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("habits").doc("st_01_2026-11-23").get()
  );
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("habits").doc("st_01_2026-11-23").set({
      userId: ALICE_UID,
      studentId: "st_01",
      dayKey: "2026-11-23",
      waterMl: 2000,
      waterGoalMl: 3000,
      sleepHours: 8.0,
      sleepQuality: "OTIMO",
      createdAt: pastDate(1100),
      updatedAt: pastDate(1100),
    })
  );

  // 7. External student Camila can log her workout completion & assessment & send notification to coach
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_ext_01").set({
      userId: ALICE_UID,
      workoutId: "wk_camila_rel",
      workoutTitle: "Treino A Camila",
      studentId: "st_01",
      studentName: "Camila Duarte",
      durationMinutes: 45,
      totalVolumeKg: 4200.0,
      completedSets: 12,
      rpeAchieved: 8,
      studentFeedback: "Excelente!",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_camila_rel").update({
      completedCount: 1,
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("assessments").doc("ass_ext_01").set({
      userId: ALICE_UID,
      studentId: "st_01",
      studentName: "Camila Duarte",
      weightKg: 61.5,
      bodyFatPercent: 17.2,
      leanMassKg: 50.9,
      restingHr: 58,
      vo2Max: 48.0,
      chestCm: 88.0,
      waistCm: 68.0,
      hipCm: 96.0,
      armCm: 31.0,
      thighCm: 56.0,
      notes: "",
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_ext_01").set({
      userId: ALICE_UID,
      studentName: "Camila Duarte",
      title: "Treino Concluído",
      body: "RPE 8",
      type: "WORKOUT_COMPLETED",
      readFlag: false,
      createdAt: pastDate(700),
      updatedAt: pastDate(700),
    })
  );

  // 8. STRICT ISOLATION DENIALS: Camila CANNOT view Bruno's student doc, Bruno's workout, her own unreleased draft, list all students, or tamper with monthlyFeeCents/workoutReleased
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_02").get());
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_bruno_rel").get());
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_camila_draft").get());
  await assertFails(
    studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      monthlyFeeCents: 0,
      updatedAt: pastDate(600),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_01").update({
      workoutReleased: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(ALICE_UID).collection("habits").doc("st_02_2026-11-23").get()
  );
});

test("Standalone invite: student self-registers with own profile (price 0), trainer sets price & releases workout, student receives it", async () => {
  const NEW_STUDENT_UID = "external_student_lucas";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const lucasDb = testEnv.authenticatedContext(NEW_STUDENT_UID).firestore();
  const created = pastDate(10000);

  // 1. Trainer creates ONLY a standalone /invites/{token} ticket (NO student doc created upfront!)
  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-NEW1").set({
      token: "RAFA-NEW1",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_self_01",
      studentName: "",
      goal: "",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. External student Lucas binds /studentLinks/{uid} and claims invite
  await assertSucceeds(
    lucasDb.collection("studentLinks").doc(NEW_STUDENT_UID).set({
      studentAuthUid: NEW_STUDENT_UID,
      trainerUid: ALICE_UID,
      studentId: "st_self_01",
      inviteToken: "RAFA-NEW1",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    lucasDb.collection("invites").doc("RAFA-NEW1").update({
      claimed: true,
      claimedByUid: NEW_STUDENT_UID,
      studentName: "Lucas Andrade",
      goal: "Ganho de Massa",
      updatedAt: pastDate(4500),
    })
  );

  // 3. Student CANNOT forge monthlyFeeCents > 0 or workoutReleased == true when creating own profile
  await assertFails(
    lucasDb.collection("users").doc(ALICE_UID).collection("students").doc("st_self_01").set({
      userId: ALICE_UID,
      fullName: "Lucas Andrade",
      goal: "Ganho de Massa",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 1000,
      adherencePercent: 100,
      weightKg: 74.0,
      bodyFatPercent: 15.0,
      weeklyFrequency: 5,
      injuryAlerts: "Condromalácia Grau 2",
      inviteToken: "RAFA-NEW1",
      inviteActivated: true,
      workoutReleased: false,
      photoData: "",
      beforePhotoData: "",
      afterPhotoData: "",
      studentAuthUid: NEW_STUDENT_UID,
      notes: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    lucasDb.collection("users").doc(ALICE_UID).collection("students").doc("st_self_01").set({
      userId: ALICE_UID,
      fullName: "Lucas Andrade",
      goal: "Ganho de Massa",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 0,
      adherencePercent: 100,
      weightKg: 74.0,
      bodyFatPercent: 15.0,
      weeklyFrequency: 5,
      injuryAlerts: "Condromalácia Grau 2",
      inviteToken: "RAFA-NEW1",
      inviteActivated: true,
      workoutReleased: true,
      photoData: "",
      beforePhotoData: "",
      afterPhotoData: "",
      studentAuthUid: NEW_STUDENT_UID,
      notes: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // 4. Student creates their own Student profile with monthlyFeeCents == 0 and workoutReleased == false
  await assertSucceeds(
    lucasDb.collection("users").doc(ALICE_UID).collection("students").doc("st_self_01").set({
      userId: ALICE_UID,
      fullName: "Lucas Andrade",
      goal: "Ganho de Massa",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 0,
      adherencePercent: 100,
      weightKg: 74.0,
      bodyFatPercent: 15.0,
      weeklyFrequency: 5,
      injuryAlerts: "Condromalácia Grau 2",
      inviteToken: "RAFA-NEW1",
      inviteActivated: true,
      workoutReleased: false,
      photoData: "",
      beforePhotoData: "",
      afterPhotoData: "",
      studentAuthUid: NEW_STUDENT_UID,
      notes: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // 5. Trainer sets the monthly fee AFTER student registers, and releases a workout for Lucas
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_self_01").update({
      monthlyFeeCents: 38000,
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_lucas_a").set({
      userId: ALICE_UID,
      title: "Treino A — Ganho de Massa",
      splitTab: "A",
      muscleGroup: "Peito & Tríceps",
      studentId: "st_self_01",
      studentName: "Lucas Andrade",
      estimatedMinutes: 50,
      rpeTarget: 8,
      templateFlag: false,
      released: true,
      completedCount: 0,
      exercises: [{ name: "Supino Inclinado", sets: 4, reps: "8-10", weightKg: 26.0, restSec: 75, tempo: "3-1-1-0" }],
      createdAt: pastDate(2500),
      updatedAt: pastDate(2500),
    })
  );

  // 6. Lucas queries his released workouts and IMMEDIATELY receives the released workout!
  const snap = await assertSucceeds(
    lucasDb.collection("users").doc(ALICE_UID).collection("workouts")
      .where("studentId", "==", "st_self_01")
      .where("released", "==", true)
      .get()
  );
  if (snap.size !== 1) {
    throw new Error(`Expected 1 released workout for Lucas, got ${snap.size}`);
  }
});

test("AI Vision physique evaluation & zeroed manual assessments sync cleanly between student and trainer", async () => {
  const STUDENT_UID = "external_student_ai_eval";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-AIEVAL").set({
      token: "RAFA-AIEVAL",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_ai_01",
      studentName: "",
      goal: "",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentDb.collection("studentLinks").doc(STUDENT_UID).set({
      studentAuthUid: STUDENT_UID,
      trainerUid: ALICE_UID,
      studentId: "st_ai_01",
      inviteToken: "RAFA-AIEVAL",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Student starts with zeroed measurements (weightKg=0, bodyFatPercent=0)
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_ai_01").set({
      userId: ALICE_UID,
      fullName: "Marina Costa",
      goal: "Hipertrofia",
      planTier: "GOLD",
      status: "ACTIVE",
      monthlyFeeCents: 0,
      adherencePercent: 100,
      weightKg: 0.0,
      bodyFatPercent: 0.0,
      weeklyFrequency: 4,
      injuryAlerts: "",
      inviteToken: "RAFA-AIEVAL",
      inviteActivated: true,
      workoutReleased: false,
      photoData: "",
      beforePhotoData: "",
      afterPhotoData: "",
      studentAuthUid: STUDENT_UID,
      aiPhysiqueProfile: "",
      aiStrengths: "",
      aiImprovements: "",
      aiCoachGuidance: "",
      notes: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Student saves an AI Vision assessment and updates their own physique profile for the Personal
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("assessments").doc("ass_ai_01").set({
      userId: ALICE_UID,
      studentId: "st_ai_01",
      studentName: "Marina Costa",
      weightKg: 63.0,
      bodyFatPercent: 19.5,
      leanMassKg: 50.7,
      restingHr: 0,
      vo2Max: 0.0,
      chestCm: 90.0,
      waistCm: 69.0,
      hipCm: 98.0,
      armCm: 30.5,
      thighCm: 57.0,
      source: "AI_VISION",
      aiSummary: "Mesomorfo equilibrado com boa definição abdominal superior.",
      aiGainsAndLosses: "Primeira leitura base para acompanhar evolução visual.",
      aiCoachNotes: "Priorizar dorsal superior e glúteo médio.",
      notes: "Avaliação automática por foto (IA Vision)",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("students").doc("st_ai_01").update({
      weightKg: 63.0,
      bodyFatPercent: 19.5,
      aiPhysiqueProfile: "Mesomorfo equilibrado com boa definição abdominal superior.",
      aiStrengths: "Quadríceps e linha de cintura",
      aiImprovements: "Dorsal superior e posterior de ombro",
      aiCoachGuidance: "Priorizar remadas fechadas e elevação lateral.",
      updatedAt: pastDate(1500),
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_ai_01").set({
      userId: ALICE_UID,
      studentName: "Marina Costa",
      title: "Nova Avaliação Física IA",
      body: "IA avaliou foto de Marina e sugeriu foco em dorsal superior.",
      type: "AI_ASSESSMENT",
      readFlag: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Trainer customizes student trainingDays (e.g., Mon/Wed/Fri) for next-training-day unlock gating
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_ai_01").update({
      trainingDays: "1,3,5",
      weeklyFrequency: 3,
      updatedAt: pastDate(500),
    })
  );
});

test("Cloud Trainer Demo Videos (chunked) & App Release Metadata isolation", async () => {
  const STUDENT_UID = "external_student_video";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  // Link student to Alice via verified invite
  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-VID1").set({
      token: "RAFA-VID1",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_vid_01",
      studentName: "",
      goal: "",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentDb.collection("studentLinks").doc(STUDENT_UID).set({
      studentAuthUid: STUDENT_UID,
      trainerUid: ALICE_UID,
      studentId: "st_vid_01",
      inviteToken: "RAFA-VID1",
      createdAt: pastDate(6000),
      updatedAt: pastDate(6000),
    })
  );

  // 1. Trainer Alice uploads a chunked exercise demo video
  const vidRef = aliceDb.collection("users").doc(ALICE_UID).collection("exerciseVideos").doc("vid_demo_01");
  await assertSucceeds(
    vidRef.set({
      userId: ALICE_UID,
      videoId: "vid_demo_01",
      totalChunks: 1,
      fileSizeBytes: 120000,
      mimeType: "video/mp4",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    vidRef.collection("chunks").doc("chunk_000").set({
      userId: ALICE_UID,
      chunkIndex: 0,
      data: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      createdAt: pastDate(3500),
    })
  );

  // 2. Linked student CAN read metadata & chunks on their own phone
  const stVidRef = studentDb.collection("users").doc(ALICE_UID).collection("exerciseVideos").doc("vid_demo_01");
  await assertSucceeds(stVidRef.get());
  await assertSucceeds(stVidRef.collection("chunks").doc("chunk_000").get());

  // 3. Linked student CANNOT overwrite or delete trainer's video; stranger Bob CANNOT read it
  await assertFails(stVidRef.delete());
  await assertFails(
    stVidRef.collection("chunks").doc("chunk_001").set({
      userId: ALICE_UID,
      chunkIndex: 1,
      data: "FAKE",
      createdAt: pastDate(2000),
    })
  );
  const bobVidRef = bobDb.collection("users").doc(ALICE_UID).collection("exerciseVideos").doc("vid_demo_01");
  await assertFails(bobVidRef.get());
  await assertFails(bobVidRef.collection("chunks").doc("chunk_000").get());

  // 4. Signed-in users can check /appMeta/latestRelease, unauth and client writes are DENIED
  await assertSucceeds(aliceDb.collection("appMeta").doc("latestRelease").get());
  await assertSucceeds(studentDb.collection("appMeta").doc("latestRelease").get());
  await assertFails(unauthDb.collection("appMeta").doc("latestRelease").get());
  await assertFails(
    aliceDb.collection("appMeta").doc("latestRelease").set({
      versionCode: 99,
      versionName: "9.9.0",
    })
  );
});

test("Direct Chat (Personal <-> Student): real-time messages, photo attachments, read receipts & strict student isolation", async () => {
  const STUDENT_A_UID = "external_student_chat_a";
  const STUDENT_B_UID = "external_student_chat_b";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  // Link Student A (st_chat_a) and Student B (st_chat_b) to Trainer Alice
  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-CHATA").set({
      token: "RAFA-CHATA",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_chat_a",
      studentName: "Camila Duarte",
      goal: "Hipertrofia",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentADb.collection("studentLinks").doc(STUDENT_A_UID).set({
      studentAuthUid: STUDENT_A_UID,
      trainerUid: ALICE_UID,
      studentId: "st_chat_a",
      inviteToken: "RAFA-CHATA",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-CHATB").set({
      token: "RAFA-CHATB",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_chat_b",
      studentName: "Bruno Silva",
      goal: "Emagrecimento",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentBDb.collection("studentLinks").doc(STUDENT_B_UID).set({
      studentAuthUid: STUDENT_B_UID,
      trainerUid: ALICE_UID,
      studentId: "st_chat_b",
      inviteToken: "RAFA-CHATB",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    })
  );

  // 1. Trainer Alice sends a direct message to Camila (st_chat_a)
  const msg1Ref = aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_01");
  await assertSucceeds(
    msg1Ref.set({
      userId: ALICE_UID,
      studentId: "st_chat_a",
      studentName: "Camila Duarte",
      senderRole: "TRAINER",
      senderName: "Rafael Mendes",
      text: "Oi Camila! Como sentiu o joelho no agachamento hoje?",
      photoData: "",
      readByTrainer: true,
      readByStudent: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // 2. Student A (Camila) queries her own chat thread, marks msg_01 read, and replies with photo attachment
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("chatMessages")
      .where("studentId", "==", "st_chat_a")
      .get()
  );
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_01").update({
      readByStudent: true,
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_02").set({
      userId: ALICE_UID,
      studentId: "st_chat_a",
      studentName: "Camila Duarte",
      senderRole: "STUDENT",
      senderName: "Camila Duarte",
      text: "Zero dor! Segue a foto do meu almoço pós-treino:",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      readByTrainer: false,
      readByStudent: true,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_chat_01").set({
      userId: ALICE_UID,
      studentName: "Camila Duarte",
      title: "Nova Mensagem no Chat",
      body: "Zero dor! Segue a foto do meu almoço pós-treino:",
      type: "DIRECT_MESSAGE",
      readFlag: false,
      createdAt: pastDate(2900),
      updatedAt: pastDate(2900),
    })
  );

  // 3. Trainer Alice marks Camila's message as read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_02").update({
      readByTrainer: true,
      updatedAt: pastDate(2000),
    })
  );

  // 4. STRICT SECURITY DENIALS:
  // - Student B CANNOT read Camila's messages
  await assertFails(studentBDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_01").get());
  await assertFails(
    studentBDb.collection("users").doc(ALICE_UID).collection("chatMessages")
      .where("studentId", "==", "st_chat_a")
      .get()
  );
  // - Student A CANNOT spoof senderRole == TRAINER
  await assertFails(
    studentADb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_spoof").set({
      userId: ALICE_UID,
      studentId: "st_chat_a",
      studentName: "Camila Duarte",
      senderRole: "TRAINER",
      senderName: "Fake Trainer",
      text: "Spoof",
      photoData: "",
      readByTrainer: true,
      readByStudent: false,
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  // - Student A CANNOT edit message text
  await assertFails(
    studentADb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_01").update({
      text: "Texto alterado!",
      updatedAt: pastDate(1000),
    })
  );
  // - Unauthenticated access is DENIED
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});

test("WorkoutLogs with exerciseLogs & Personal Records (PR): Trainer + Linked Student allowed, invalid & cross-student denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentADb = testEnv.authenticatedContext("student_pr_a").firestore();
  const studentBDb = testEnv.authenticatedContext("student_pr_b").firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-PRA1").set({
      token: "RAFA-PRA1",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_pr_a",
      studentName: "Lucas Ferreira",
      goal: "Força & Hipertrofia",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentADb.collection("studentLinks").doc("student_pr_a").set({
      studentAuthUid: "student_pr_a",
      trainerUid: ALICE_UID,
      studentId: "st_pr_a",
      inviteToken: "RAFA-PRA1",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("invites").doc("RAFA-PRB1").set({
      token: "RAFA-PRB1",
      trainerUid: ALICE_UID,
      trainerName: "Rafael Mendes",
      trainerSpecialty: "Hipertrofia",
      trainerStudioName: "Personal Pro Studio",
      trainerCref: "CREF 091234-G/SP",
      trainerPhotoData: "",
      studentId: "st_pr_b",
      studentName: "Marina Costa",
      goal: "Definição",
      claimed: false,
      claimedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    studentBDb.collection("studentLinks").doc("student_pr_b").set({
      studentAuthUid: "student_pr_b",
      trainerUid: ALICE_UID,
      studentId: "st_pr_b",
      inviteToken: "RAFA-PRB1",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    })
  );

  // Linked student creates a WorkoutLog with exerciseLogs + prCount
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_pr_01").set({
      userId: ALICE_UID,
      workoutId: "wk_a",
      workoutTitle: "Treino A — Peito e Tríceps",
      studentId: "st_pr_a",
      studentName: "Lucas Ferreira",
      durationMinutes: 52,
      totalVolumeKg: 6420,
      completedSets: 14,
      rpeAchieved: 9,
      studentFeedback: "Bati recorde no Supino!",
      exerciseLogs: [
        {
          name: "Supino Reto com Barra",
          weightKg: 90,
          reps: 8,
          setsCompleted: 4,
          estimated1RmKg: 114,
          volumeKg: 2880,
          prAchieved: true,
        },
        {
          name: "Supino Inclinado com Halteres",
          weightKg: 34,
          reps: 10,
          setsCompleted: 4,
          estimated1RmKg: 45.3,
          volumeKg: 1360,
          prAchieved: false,
        },
      ],
      prCount: 1,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Trainer and own student can read it; Student B cannot!
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_pr_01").get());
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("workoutLogs")
      .where("studentId", "==", "st_pr_a")
      .get()
  );
  await assertFails(studentBDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_pr_01").get());

  // Invalid prCount (>30) is denied
  await assertFails(
    studentADb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_pr_bad").set({
      userId: ALICE_UID,
      workoutId: "wk_a",
      workoutTitle: "Treino A",
      studentId: "st_pr_a",
      studentName: "Lucas Ferreira",
      durationMinutes: 40,
      totalVolumeKg: 3000,
      completedSets: 10,
      rpeAchieved: 8,
      studentFeedback: "",
      exerciseLogs: [],
      prCount: 99,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
});

test("12. MealPlans & Daily Meal Check-ins: trainer CRUD, strict student isolation, release gating & habit macro sync", async () => {
  const STUDENT_A_UID = "student_nutri_a_uid";
  const STUDENT_B_UID = "student_nutri_b_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("studentLinks").doc(STUDENT_A_UID).set({
      studentAuthUid: STUDENT_A_UID,
      trainerUid: ALICE_UID,
      studentId: "st_nutri_a",
      inviteToken: "NUTRI-A1",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await adminDb.collection("studentLinks").doc(STUDENT_B_UID).set({
      studentAuthUid: STUDENT_B_UID,
      trainerUid: ALICE_UID,
      studentId: "st_nutri_b",
      inviteToken: "NUTRI-B1",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  const planRef = aliceDb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_a");
  const draftPayload = {
    userId: ALICE_UID,
    studentId: "st_nutri_a",
    studentName: "Lucas Ferreira",
    title: "Hipertrofia Limpa 2800 kcal",
    caloriesTarget: 2800,
    proteinGrams: 185,
    carbsGrams: 340,
    fatGrams: 75,
    waterGoalMl: 3500,
    meals: [
      {
        id: "m1",
        name: "Café da Manhã",
        timeLabel: "07:30",
        foods: "4 ovos mexidos + 80g aveia + 1 banana",
        calories: 620,
        proteinG: 36,
        carbsG: 72,
        fatG: 20,
        substitutions: "Trocar aveia por 2 fatias de pão integral + mel",
      },
    ],
    coachNotes: "Priorizar carboidratos no pré e pós-treino.",
    released: false,
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  };

  // Trainer creates unreleased draft
  await assertSucceeds(planRef.set(draftPayload));

  // Unreleased plan is hidden from Student A
  await assertFails(
    studentADb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_a").get()
  );

  // Student A cannot create or update mealPlans
  await assertFails(
    studentADb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_a").update({
      released: true,
      updatedAt: pastDate(1000),
    })
  );

  // Trainer releases MealPlan + sends MEAL_PLAN_RELEASED notification
  await assertSucceeds(
    planRef.update({
      released: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_meal_1").set({
      userId: ALICE_UID,
      studentName: "Lucas Ferreira",
      title: "Plano Alimentar Liberado",
      body: "Seu Personal liberou suas metas de macros e refeições.",
      type: "MEAL_PLAN_RELEASED",
      readFlag: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Released plan is readable by Student A (get + scoped list), denied for Student B
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_a").get()
  );
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("mealPlans")
      .where("studentId", "==", "st_nutri_a")
      .where("released", "==", true)
      .get()
  );
  await assertFails(
    studentBDb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_a").get()
  );

  // Student A logs daily meal check-in inside habits/{studentId}_{dayKey}
  const habitDocId = "st_nutri_a_2026-11-28";
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("habits").doc(habitDocId).set({
      userId: ALICE_UID,
      studentId: "st_nutri_a",
      dayKey: "2026-11-28",
      waterMl: 1500,
      waterGoalMl: 3500,
      sleepHours: 7.5,
      sleepQuality: "BOM",
      completedMealIds: ["m1"],
      consumedCalories: 620,
      consumedProteinG: 36,
      consumedCarbsG: 72,
      consumedFatG: 20,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Student A updates daily meal check-in; Student B cannot read it
  await assertSucceeds(
    studentADb.collection("users").doc(ALICE_UID).collection("habits").doc(habitDocId).update({
      completedMealIds: ["m1", "m2"],
      consumedCalories: 1320,
      consumedProteinG: 86,
      consumedCarbsG: 152,
      consumedFatG: 38,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    studentBDb.collection("users").doc(ALICE_UID).collection("habits").doc(habitDocId).get()
  );

  // Invalid caloriesTarget (<800) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealPlans").doc("st_nutri_b").set({
      ...draftPayload,
      studentId: "st_nutri_b",
      caloriesTarget: 200,
    })
  );
});

test("13. Workout Splits A/B/C/D/E & Private Trainer Templates: D/E splits allowed for student, F rejected, private templates hidden from students", async () => {
  const STUDENT_UID = "student_split_de_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("studentLinks").doc(STUDENT_UID).set({
      studentAuthUid: STUDENT_UID,
      trainerUid: ALICE_UID,
      studentId: "st_split_de",
      inviteToken: "SPLIT-DE1",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  const baseWorkout = {
    userId: ALICE_UID,
    studentId: "st_split_de",
    studentName: "Marcos Lima",
    estimatedMinutes: 55,
    rpeTarget: 8,
    templateFlag: false,
    released: true,
    completedCount: 0,
    exercises: [{ name: "Desenvolvimento com Halteres", sets: 4, reps: "10-12", weightKg: 20.0, restSec: 75, tempo: "3-1-1-0" }],
    createdAt: pastDate(3000),
    updatedAt: pastDate(3000),
  };

  // Trainer creates & releases Split D and Split E
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_de_d").set({
      ...baseWorkout,
      title: "Hipertrofia — Ficha D (Ombros & Braços)",
      splitTab: "D",
      muscleGroup: "Ombros, Trapézio & Braços",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_de_e").set({
      ...baseWorkout,
      title: "Hipertrofia — Ficha E (Glúteos & Posterior)",
      splitTab: "E",
      muscleGroup: "Glúteos, Posterior & Core",
    })
  );

  // Invalid splitTab "F" is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_de_invalid").set({
      ...baseWorkout,
      title: "Ficha F Inválida",
      splitTab: "F",
      muscleGroup: "Cardio",
    })
  );

  // Linked student can read released D and E splits
  await assertSucceeds(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_de_d").get());
  await assertSucceeds(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_de_e").get());

  // Trainer saves a reusable private Workout Template (templateFlag: true, released: false, studentId: "")
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("tpl_bro_d").set({
      userId: ALICE_UID,
      title: "Modelo Ombros 3D PRO",
      splitTab: "D",
      muscleGroup: "Ombros, Trapézio & Braços",
      studentId: "",
      studentName: "",
      estimatedMinutes: 50,
      rpeTarget: 8,
      templateFlag: true,
      released: false,
      completedCount: 0,
      exercises: [{ name: "Elevação Lateral no Cabo", sets: 4, reps: "12-15", weightKg: 10.0, restSec: 45, tempo: "2-1-2-0" }],
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Linked student CANNOT read or delete trainer's private template
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("tpl_bro_d").get());
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("workouts").doc("tpl_bro_d").delete());

  // Trainer CAN read and delete their own template
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("tpl_bro_d").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("tpl_bro_d").delete());
});

test("14. FCM Device Push Tokens (owner-only) & BIOMETRIC_ASSESSMENT notifications", async () => {
  const STUDENT_UID = "student_fcm_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("studentLinks").doc(STUDENT_UID).set({
      studentAuthUid: STUDENT_UID,
      trainerUid: ALICE_UID,
      studentId: "st_fcm_01",
      inviteToken: "FCM-TEST1",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(4000);

  const tokenRef = aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_pixel9_abc123");
  await assertSucceeds(
    tokenRef.set({
      userId: ALICE_UID,
      token: "eFcmValidRegistrationTokenString_1234567890abcdef",
      platform: "ANDROID",
      deviceName: "Google Pixel 9",
      roleMode: "TRAINER",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Trainer updates roleMode/enabled on existing device token
  await assertSucceeds(
    tokenRef.update({
      roleMode: "TRAINER",
      enabled: true,
      updatedAt: pastDate(1000),
    })
  );

  // Invalid short token rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_short").set({
      userId: ALICE_UID,
      token: "short",
      platform: "ANDROID",
      deviceName: "Pixel",
      roleMode: "TRAINER",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Strict privacy: neither linked students, other trainers, nor unauthenticated users can read/write trainer FCM tokens
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_pixel9_abc123").get());
  await assertFails(studentDb.collection("users").doc(ALICE_UID).collection("fcmTokens").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("fcmTokens").get());

  // Linked student can create a BIOMETRIC_ASSESSMENT notification for their trainer
  await assertSucceeds(
    studentDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_bio_01").set({
      userId: ALICE_UID,
      studentName: "Camila Duarte",
      title: "Nova Avaliação Física Enviada",
      body: "Camila registrou peso 61.5 kg e 17.2% de gordura.",
      type: "BIOMETRIC_ASSESSMENT",
      readFlag: false,
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );

  // Trainer deletes device token cleanly on sign-out
  await assertSucceeds(tokenRef.delete());
});

test("15. SuperAdmin RBAC, /appMeta/billingConfig, VIP free-access grants, tamper rejection & test cleanup", async () => {
  const ADMIN_UID = "super_admin_owner_uid";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "fpsdog166@gmail.com",
    email_verified: true,
  }).firestore();
  const fakeAdminUnverifiedDb = testEnv.authenticatedContext("fake_admin_uid", {
    email: "fpsdog166@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@studio.com",
    email_verified: true,
  }).firestore();
  const created = pastDate(8000);

  // Regular trainer creates profile with TRIAL_7D
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Personal",
      email: "alice@studio.com",
      specialty: "Hipertrofia",
      cref: "CREF 012345-G/SP",
      studioName: "Studio Alice",
      roleMode: "TRAINER",
      subscriptionStatus: "TRIAL_7D",
      withdrawnCents: 0,
      onboardingDone: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Regular trainer CANNOT self-escalate subscriptionStatus, freeAccessGranted, or ADMIN roleMode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "FREE_VIP",
      freeAccessGranted: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "ACTIVE_PRO",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roleMode: "ADMIN",
      updatedAt: pastDate(1000),
    })
  );

  // Regular trainer and unverified email CANNOT list /users or write /appMeta/billingConfig
  await assertFails(aliceDb.collection("users").get());
  await assertFails(fakeAdminUnverifiedDb.collection("users").get());
  await assertFails(
    aliceDb.collection("appMeta").doc("billingConfig").set({
      billingEnabled: true,
      monthlyPriceCents: 4990,
      trialDays: 7,
      asaasEnvironment: "SANDBOX",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    fakeAdminUnverifiedDb.collection("appMeta").doc("billingConfig").set({
      billingEnabled: true,
      monthlyPriceCents: 4990,
      trialDays: 7,
      asaasEnvironment: "SANDBOX",
      updatedAt: pastDate(1000),
    })
  );

  // Verified SuperAdmin CAN configure /appMeta/billingConfig
  await assertSucceeds(
    adminDb.collection("appMeta").doc("billingConfig").set({
      billingEnabled: false,
      monthlyPriceCents: 4990,
      trialDays: 7,
      asaasEnvironment: "SANDBOX",
      updatedByEmail: "fpsdog166@gmail.com",
      updatedAt: pastDate(1000),
    })
  );

  // Any signed-in trainer CAN read /appMeta/billingConfig
  await assertSucceeds(aliceDb.collection("appMeta").doc("billingConfig").get());

  // Verified SuperAdmin CAN list all trainers and grant/revoke VIP free access
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      freeAccessGranted: true,
      freeAccessNote: "Parceira fundadora sem plano",
      subscriptionStatus: "FREE_VIP",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      freeAccessGranted: false,
      freeAccessNote: "",
      subscriptionStatus: "TRIAL_7D",
      updatedAt: pastDate(400),
    })
  );

  // Verified SuperAdmin CAN publish /appMeta/latestRelease for instant app update notifications
  await assertSucceeds(
    adminDb.collection("appMeta").doc("latestRelease").set({
      versionCode: 38,
      versionName: "2.18.0",
      releaseDate: "Atualização Oficial",
      headline: "Nova versão v2.18.0 disponível no site oficial!",
      highlights: ["Toque para abrir o site oficial e baixar a versão mais recente."],
      storeUrl: "https://gen-lang-client-0440452948.web.app",
      updatedAt: pastDate(900),
    })
  );
  // Non-admin trainer & unverified email CANNOT publish /appMeta/latestRelease
  await assertFails(
    aliceDb.collection("appMeta").doc("latestRelease").set({
      versionCode: 39,
      versionName: "2.19.0",
      releaseDate: "Atualização Oficial",
      headline: "Fake update",
      highlights: [],
      storeUrl: "https://gen-lang-client-0440452948.web.app",
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    fakeAdminUnverifiedDb.collection("appMeta").doc("latestRelease").set({
      versionCode: 39,
      versionName: "2.19.0",
      releaseDate: "Atualização Oficial",
      headline: "Fake update",
      highlights: [],
      storeUrl: "https://gen-lang-client-0440452948.web.app",
      updatedAt: pastDate(900),
    })
  );
  // Any signed-in user CAN read /appMeta/latestRelease
  await assertSucceeds(aliceDb.collection("appMeta").doc("latestRelease").get());

  // Verified SuperAdmin CAN clean up test account documents & invites
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
});
