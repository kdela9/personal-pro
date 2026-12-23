const { onDocumentCreated, onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const logger = require("firebase-functions/logger");
const crypto = require("node:crypto");

const app = initializeApp();
const DATABASE_ID = "ai-studio-android-personal-59b39a6d-323a-4d6c-96f8-8995e39b2bcf";
const db = getFirestore(app, DATABASE_ID);
const authAdmin = getAuth(app);
const messaging = getMessaging(app);

const SUPER_ADMIN_EMAIL = "fpsdog166@gmail.com";
const ALLOWED_ORIGINS = new Set([
  "https://gen-lang-client-0440452948.web.app",
  "https://gen-lang-client-0440452948.firebaseapp.com",
  "https://personalpro.app",
]);

const PUSH_ELIGIBLE_TYPES = new Set([
  "WORKOUT_COMPLETED",
  "BIOMETRIC_ASSESSMENT",
  "AI_ASSESSMENT",
  "DIRECT_MESSAGE",
  "INVITE_ACTIVATED",
  "WORKOUT_STARTED",
]);

const STALE_TOKEN_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

function applyStrictCors(req, res) {
  const origin = String(req.headers.origin || "").trim();
  if (origin && ALLOWED_ORIGINS.has(origin)) {
    res.set("Access-Control-Allow-Origin", origin);
    res.set("Vary", "Origin");
    res.set("Access-Control-Allow-Methods", "POST, OPTIONS");
    res.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
  }
  if (req.method === "OPTIONS") {
    res.status(204).send("");
    return true;
  }
  return false;
}

async function verifyBearerUser(req) {
  const header = String(req.headers.authorization || "");
  if (!header.startsWith("Bearer ")) {
    return null;
  }
  const idToken = header.slice(7).trim();
  if (!idToken || idToken.length > 4096) return null;
  try {
    return await authAdmin.verifyIdToken(idToken);
  } catch (err) {
    logger.warn("Invalid Firebase ID token", { code: err?.code });
    return null;
  }
}

function timingSafeCompare(a, b) {
  const bufA = Buffer.from(String(a || ""), "utf8");
  const bufB = Buffer.from(String(b || ""), "utf8");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function asaasBaseUrl(envName) {
  return String(envName || "").toUpperCase() === "PRODUCTION"
    ? "https://api.asaas.com/api/v3"
    : "https://sandbox.asaas.com/api/v3";
}

async function asaasRequest(baseUrl, apiKey, path, { method = "GET", body = null } = {}) {
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: {
      accept: "application/json",
      "content-type": "application/json",
      access_token: apiKey,
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await response.text();
  let parsed = {};
  try {
    parsed = text ? JSON.parse(text) : {};
  } catch (_) {
    parsed = { raw: text };
  }
  if (!response.ok) {
    const firstErr = parsed?.errors?.[0]?.description || parsed?.message || `Asaas HTTP ${response.status}`;
    const err = new Error(firstErr);
    err.statusCode = response.status;
    throw err;
  }
  return parsed;
}

function formatIsoDateBr(date) {
  const tzOffsetMs = -3 * 60 * 60 * 1000;
  const local = new Date(date.getTime() + tzOffsetMs);
  return local.toISOString().slice(0, 10);
}

/**
 * Shared multicast helper that dispatches a high-priority FCM push to all enabled
 * devices registered under `/users/{targetUid}/fcmTokens` and prunes stale tokens.
 */
async function sendPushToUserTokens(targetUid, { title, body, channelId, data }, logContext) {
  if (!targetUid) return;

  const tokensSnap = await db
    .collection("users")
    .doc(targetUid)
    .collection("fcmTokens")
    .where("enabled", "==", true)
    .get();

  if (tokensSnap.empty) {
    logger.info("No registered FCM tokens for target user", { targetUid, ...logContext });
    return;
  }

  const tokenEntries = [];
  tokensSnap.forEach((docSnap) => {
    const tokenVal = String(docSnap.data()?.token || "").trim();
    if (tokenVal.length >= 16) {
      tokenEntries.push({ ref: docSnap.ref, token: tokenVal });
    }
  });

  if (tokenEntries.length === 0) return;

  // FCM data payloads require every value to be a string
  const stringData = {};
  for (const [k, v] of Object.entries(data || {})) {
    if (v !== undefined && v !== null) {
      stringData[k] = String(v);
    }
  }

  const multicastResponse = await messaging.sendEachForMulticast({
    tokens: tokenEntries.map((e) => e.token),
    notification: {
      title,
      body,
    },
    data: stringData,
    android: {
      priority: "high",
      notification: {
        channelId,
        sound: "default",
        color: "#D4AF37",
        defaultVibrateTimings: true,
      },
    },
    apns: {
      headers: { "apns-priority": "10" },
      payload: {
        aps: {
          sound: "default",
          badge: 1,
        },
      },
    },
  });

  const cleanupPromises = [];
  multicastResponse.responses.forEach((res, idx) => {
    if (!res.success && res.error && STALE_TOKEN_CODES.has(res.error.code)) {
      cleanupPromises.push(tokenEntries[idx].ref.delete().catch(() => {}));
    }
  });
  if (cleanupPromises.length > 0) {
    await Promise.all(cleanupPromises);
  }

  logger.info("FCM push dispatched", {
    targetUid,
    successCount: multicastResponse.successCount,
    failureCount: multicastResponse.failureCount,
    ...logContext,
  });
}

/**
 * Dispatches real background Firebase Cloud Messaging (FCM) push notifications
 * to all registered devices of the Personal Trainer whenever a student completes
 * a workout, submits a physical/AI assessment, activates an invite, or sends a chat message.
 */
exports.sendTrainerPushOnNotification = onDocumentCreated(
  {
    document: "users/{trainerId}/notifications/{notificationId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const data = snap.data() || {};
    const type = String(data.type || "");
    if (!PUSH_ELIGIBLE_TYPES.has(type)) {
      logger.debug("Skipping non-push notification type", { type });
      return;
    }

    const { trainerId, notificationId } = event.params;
    const studentName = String(data.studentName || "Aluno").trim();
    const rawTitle = String(data.title || "PERSONAL PRO").trim();
    const title =
      studentName && !rawTitle.toLowerCase().includes(studentName.toLowerCase())
        ? `${rawTitle} • ${studentName}`
        : rawTitle;
    const body = String(data.body || "Nova atividade registrada no PERSONAL PRO.").trim();

    await sendPushToUserTokens(
      trainerId,
      {
        title,
        body,
        channelId: "personal_pro_trainer_alerts",
        data: {
          type,
          audience: "TRAINER",
          studentName,
          title,
          body,
          notificationId,
          channelId: "personal_pro_trainer_alerts",
          route: "coach/notifications",
        },
      },
      { trainerId, notificationId, type }
    );
  }
);

/**
 * Dispatches a student-side FCM push notification whenever a WorkoutLog is saved,
 * embedding `workoutLogId`, `workoutId`, `studentId`, and `splitTab` so tapping
 * the notification opens the exact completed workout screen in PERSONAL PRO.
 */
exports.sendStudentPushOnWorkoutCompleted = onDocumentCreated(
  {
    document: "users/{trainerId}/workoutLogs/{workoutLogId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const { trainerId, workoutLogId } = event.params;
    const log = snap.data() || {};
    const studentId = String(log.studentId || "").trim();
    const workoutId = String(log.workoutId || "").trim();
    const workoutTitle = String(log.workoutTitle || "Treino Concluído").trim();
    const durationMinutes = Number(log.durationMinutes || 0);
    const totalVolumeKg = Math.round(Number(log.totalVolumeKg || 0));
    const rpeAchieved = Number(log.rpeAchieved || 8);
    const prCount = Number(log.prCount || 0);

    if (!studentId) return;

    const [studentSnap, workoutSnap] = await Promise.all([
      db.collection("users").doc(trainerId).collection("students").doc(studentId).get(),
      workoutId && workoutId !== "manual"
        ? db.collection("users").doc(trainerId).collection("workouts").doc(workoutId).get()
        : Promise.resolve(null),
    ]);

    const studentAuthUid = String(studentSnap.data()?.studentAuthUid || "").trim();
    if (!studentAuthUid) {
      logger.debug("Student has no linked studentAuthUid for completed workout push", {
        trainerId,
        studentId,
        workoutLogId,
      });
      return;
    }

    const splitTab = String(workoutSnap?.data()?.splitTab || "").trim().toUpperCase();
    const prSuffix = prCount > 0 ? ` • 🏆 ${prCount} PR` : "";
    const title = `Treino Concluído! • ${workoutTitle}`;
    const body = `${totalVolumeKg} kg • ${durationMinutes} min • RPE ${rpeAchieved}/10${prSuffix}. Toque para abrir este treino concluído.`;

    await sendPushToUserTokens(
      studentAuthUid,
      {
        title,
        body,
        channelId: "personal_pro_student_alerts",
        data: {
          type: "WORKOUT_COMPLETED_STUDENT",
          audience: "STUDENT",
          route: "student/workout/completed",
          workoutLogId,
          workoutId,
          studentId,
          splitTab,
          workoutTitle,
          title,
          body,
          notificationId: `wklog_${workoutLogId}`,
          channelId: "personal_pro_student_alerts",
        },
      },
      { trainerId, studentId, workoutLogId, workoutId, splitTab }
    );
  }
);

/**
 * Dispatches a student-side FCM push notification when a Personal Trainer releases
 * a workout plan (`released: false -> true`), targeting that exact workout/split.
 */
exports.sendStudentPushOnWorkoutReleased = onDocumentWritten(
  {
    document: "users/{trainerId}/workouts/{workoutId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const afterSnap = event.data?.after;
    if (!afterSnap || !afterSnap.exists) return;

    const after = afterSnap.data() || {};
    const before = event.data?.before?.exists ? event.data.before.data() || {} : {};
    if (after.templateFlag === true || after.released !== true || before.released === true) {
      return;
    }

    const { trainerId, workoutId } = event.params;
    const studentId = String(after.studentId || "").trim();
    if (!studentId) return;

    const studentSnap = await db
      .collection("users")
      .doc(trainerId)
      .collection("students")
      .doc(studentId)
      .get();
    const studentAuthUid = String(studentSnap.data()?.studentAuthUid || "").trim();
    if (!studentAuthUid) return;

    const splitTab = String(after.splitTab || "A").trim().toUpperCase();
    const workoutTitle = String(after.title || `Treino ${splitTab}`).trim();
    const muscleGroup = String(after.muscleGroup || "").trim();
    const title = `Novo Treino Liberado! • Ficha ${splitTab}`;
    const body = muscleGroup
      ? `Seu Personal liberou ${workoutTitle} (${muscleGroup}). Toque para abrir sua ficha!`
      : `Seu Personal liberou ${workoutTitle}. Toque para abrir sua ficha!`;

    await sendPushToUserTokens(
      studentAuthUid,
      {
        title,
        body,
        channelId: "personal_pro_student_alerts",
        data: {
          type: "WORKOUT_RELEASED",
          audience: "STUDENT",
          route: "student/workout/active",
          workoutId,
          studentId,
          splitTab,
          workoutTitle,
          title,
          body,
          notificationId: `wkrel_${workoutId}`,
          channelId: "personal_pro_student_alerts",
        },
      },
      { trainerId, studentId, workoutId, splitTab }
    );
  }
);

/**
 * Authenticated HTTPS endpoint that creates a monthly Asaas subscription (Pix / Credit Card)
 * for a Personal Trainer and returns the official Asaas hosted checkout `invoiceUrl`.
 * Requires `ASAAS_API_KEY` configured in Firebase Functions Secrets or `functions/.env`.
 */
exports.createAsaasCheckout = onRequest(
  {
    region: "us-central1",
    secrets: ["ASAAS_API_KEY"],
  },
  async (req, res) => {
    if (applyStrictCors(req, res)) return;
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const decoded = await verifyBearerUser(req);
    if (!decoded?.uid) {
      res.status(401).json({ error: "Autenticação obrigatória." });
      return;
    }

    const apiKey = String(process.env.ASAAS_API_KEY || "").trim();
    if (!apiKey) {
      res.status(503).json({
        error: "Chave ASAAS_API_KEY ainda não configurada no servidor Firebase Functions.",
      });
      return;
    }

    try {
      const uid = decoded.uid;
      const body = req.body && typeof req.body === "object" ? req.body : {};
      const cpfCnpj = String(body.cpfCnpj || "").replace(/\D/g, "");
      if (cpfCnpj.length !== 11 && cpfCnpj.length !== 14) {
        res.status(400).json({ error: "Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido." });
        return;
      }

      const rawBillingType = String(body.billingType || "UNDEFINED").trim().toUpperCase();
      const billingType = ["UNDEFINED", "PIX", "CREDIT_CARD"].includes(rawBillingType)
        ? rawBillingType
        : "UNDEFINED";

      const [userSnap, configSnap] = await Promise.all([
        db.collection("users").doc(uid).get(),
        db.collection("appMeta").doc("billingConfig").get(),
      ]);

      const userData = userSnap.exists ? userSnap.data() || {} : {};
      if (userData.freeAccessGranted === true || userData.subscriptionStatus === "FREE_VIP") {
        res.status(409).json({ error: "Sua conta já possui acesso Cortesia VIP liberado sem plano." });
        return;
      }

      const config = configSnap.exists ? configSnap.data() || {} : {};
      const monthlyPriceCents = Number(config.monthlyPriceCents) > 0 ? Number(config.monthlyPriceCents) : 4990;
      const environment = String(config.asaasEnvironment || "SANDBOX").toUpperCase() === "PRODUCTION"
        ? "PRODUCTION"
        : "SANDBOX";
      const baseUrl = asaasBaseUrl(environment);
      const valueBrl = Number((monthlyPriceCents / 100).toFixed(2));

      let customerId = String(userData.asaasCustomerId || "").trim();
      if (!customerId) {
        const customerPayload = {
          name: String(userData.displayName || decoded.name || "Personal Trainer").trim().slice(0, 80),
          email: String(userData.email || decoded.email || "").trim().slice(0, 120),
          cpfCnpj,
          externalReference: uid,
          notificationDisabled: false,
        };
        const createdCustomer = await asaasRequest(baseUrl, apiKey, "/customers", {
          method: "POST",
          body: customerPayload,
        });
        customerId = String(createdCustomer.id || "").trim();
      }

      if (!customerId) {
        throw new Error("Não foi possível criar o cliente no Asaas.");
      }

      const subPayload = {
        customer: customerId,
        billingType,
        value: valueBrl,
        nextDueDate: formatIsoDateBr(new Date()),
        cycle: "MONTHLY",
        description: "PERSONAL PRO — Assinatura Mensal do Personal Trainer",
        externalReference: uid,
      };
      const subscription = await asaasRequest(baseUrl, apiKey, "/subscriptions", {
        method: "POST",
        body: subPayload,
      });
      const subscriptionId = String(subscription.id || "").trim();

      let invoiceUrl = "";
      if (subscriptionId) {
        const paymentsList = await asaasRequest(
          baseUrl,
          apiKey,
          `/subscriptions/${encodeURIComponent(subscriptionId)}/payments?limit=1`
        );
        const firstPayment = Array.isArray(paymentsList?.data) ? paymentsList.data[0] : null;
        invoiceUrl = String(firstPayment?.invoiceUrl || firstPayment?.bankSlipUrl || "").trim();
      }

      if (!invoiceUrl.startsWith("https://")) {
        throw new Error("Assinatura criada, mas o link de checkout Asaas não foi retornado.");
      }

      await db.collection("users").doc(uid).set(
        {
          asaasCustomerId: customerId,
          asaasSubscriptionId: subscriptionId,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      res.status(200).json({
        invoiceUrl,
        subscriptionId,
        environment,
        amountCents: monthlyPriceCents,
      });
    } catch (err) {
      logger.error("createAsaasCheckout failed", { message: err?.message });
      res.status(err?.statusCode >= 400 && err?.statusCode < 500 ? 400 : 500).json({
        error: err?.message || "Erro ao gerar cobrança no Asaas.",
      });
    }
  }
);

/**
 * Asaas Webhook listener — automatically activates, renews, or pauses a Personal Trainer's
 * subscription in Firestore whenever Asaas confirms or marks a payment overdue.
 * Verified strictly via `asaas-access-token` header matching `ASAAS_WEBHOOK_TOKEN`.
 */
exports.asaasWebhook = onRequest(
  {
    region: "us-central1",
    secrets: ["ASAAS_WEBHOOK_TOKEN"],
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const expectedToken = String(process.env.ASAAS_WEBHOOK_TOKEN || "").trim();
    if (!expectedToken) {
      logger.error("ASAAS_WEBHOOK_TOKEN secret is not configured");
      res.status(503).json({ error: "Webhook token not configured" });
      return;
    }

    const receivedToken = String(req.headers["asaas-access-token"] || "").trim();
    if (!timingSafeCompare(receivedToken, expectedToken)) {
      logger.warn("Rejected Asaas webhook with invalid token");
      res.status(401).json({ error: "Unauthorized" });
      return;
    }

    try {
      const payload = req.body && typeof req.body === "object" ? req.body : {};
      const eventName = String(payload.event || "").trim().toUpperCase();
      const payment = payload.payment && typeof payload.payment === "object" ? payload.payment : null;
      const subscription = payload.subscription && typeof payload.subscription === "object" ? payload.subscription : null;

      if (!eventName) {
        res.status(400).json({ error: "Missing event" });
        return;
      }

      let targetUid = String(
        payment?.externalReference || subscription?.externalReference || ""
      ).trim();

      const customerId = String(payment?.customer || subscription?.customer || "").trim();
      const subscriptionId = String(payment?.subscription || subscription?.id || "").trim();

      if (!targetUid && subscriptionId) {
        const q = await db.collection("users").where("asaasSubscriptionId", "==", subscriptionId).limit(1).get();
        if (!q.empty) targetUid = q.docs[0].id;
      }
      if (!targetUid && customerId) {
        const q = await db.collection("users").where("asaasCustomerId", "==", customerId).limit(1).get();
        if (!q.empty) targetUid = q.docs[0].id;
      }

      if (!targetUid) {
        logger.info("Asaas webhook ignored (no matching trainer UID)", { eventName, customerId, subscriptionId });
        res.status(200).json({ ok: true, ignored: true });
        return;
      }

      const userRef = db.collection("users").doc(targetUid);
      const userSnap = await userRef.get();
      if (!userSnap.exists) {
        res.status(200).json({ ok: true, ignored: true });
        return;
      }

      const userData = userSnap.data() || {};
      // Never revoke VIP free access granted manually by the SuperAdmin
      if (userData.freeAccessGranted === true) {
        logger.info("Skipping Asaas status downgrade for VIP free-access trainer", { targetUid, eventName });
        res.status(200).json({ ok: true, preservedVip: true });
        return;
      }

      let nextStatus = null;
      let validUntilMs = null;

      if (eventName === "PAYMENT_RECEIVED" || eventName === "PAYMENT_CONFIRMED") {
        nextStatus = "ACTIVE_PRO";
        validUntilMs = Date.now() + 35 * 24 * 60 * 60 * 1000;
      } else if (eventName === "PAYMENT_OVERDUE") {
        nextStatus = "PAST_DUE";
      } else if (
        eventName === "PAYMENT_REFUNDED" ||
        eventName === "PAYMENT_DELETED" ||
        eventName === "SUBSCRIPTION_INACTIVATED" ||
        eventName === "SUBSCRIPTION_DELETED"
      ) {
        nextStatus = "EXPIRED";
      }

      if (nextStatus) {
        const updates = {
          subscriptionStatus: nextStatus,
          updatedAt: FieldValue.serverTimestamp(),
        };
        if (validUntilMs !== null) {
          updates.subscriptionValidUntilMs = validUntilMs;
        }
        if (customerId) updates.asaasCustomerId = customerId;
        if (subscriptionId) updates.asaasSubscriptionId = subscriptionId;
        await userRef.set(updates, { merge: true });
      }

      const eventId = String(payload.id || `${eventName}_${payment?.id || subscription?.id || Date.now()}`)
        .replace(/[^a-zA-Z0-9_-]/g, "_")
        .slice(0, 120);
      await db.collection("adminBillingEvents").doc(eventId).set(
        {
          eventName,
          targetUid,
          appliedStatus: nextStatus || "NONE",
          customerId,
          subscriptionId,
          receivedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      res.status(200).json({ ok: true, targetUid, appliedStatus: nextStatus });
    } catch (err) {
      logger.error("asaasWebhook processing error", { message: err?.message });
      res.status(500).json({ error: "Webhook processing error" });
    }
  }
);

/**
 * SuperAdmin-only endpoint to also remove Firebase Auth user records when cleaning test accounts.
 */
exports.adminPurgeAuthUsers = onRequest(
  {
    region: "us-central1",
  },
  async (req, res) => {
    if (applyStrictCors(req, res)) return;
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const decoded = await verifyBearerUser(req);
    const email = String(decoded?.email || "").toLowerCase();
    if (!decoded?.uid || decoded.email_verified !== true || email !== SUPER_ADMIN_EMAIL) {
      res.status(403).json({ error: "Acesso restrito ao Administrador." });
      return;
    }

    try {
      const body = req.body && typeof req.body === "object" ? req.body : {};
      const targetUids = Array.isArray(body.targetUids)
        ? body.targetUids
            .map((u) => String(u || "").trim())
            .filter((u) => u.length > 0 && u !== decoded.uid)
            .slice(0, 100)
        : [];

      let deletedCount = 0;
      for (const uid of targetUids) {
        try {
          await authAdmin.deleteUser(uid);
          deletedCount += 1;
        } catch (err) {
          if (err?.code !== "auth/user-not-found") {
            logger.warn("Could not delete auth user", { uid, code: err?.code });
          }
        }
      }

      res.status(200).json({ ok: true, deletedCount });
    } catch (err) {
      logger.error("adminPurgeAuthUsers error", { message: err?.message });
      res.status(500).json({ error: "Erro ao limpar contas no Firebase Auth." });
    }
  }
);

