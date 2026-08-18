/**
 * Cloud Functions for Fanni Mowathaq — sends push notifications through FCM
 * whenever a booking is created or its status changes. Deploy with:
 *   cd functions && npm install && firebase deploy --only functions
 *
 * These run server-side because a client app cannot send FCM messages to
 * another user's device directly (that requires the Admin SDK / a service key).
 */
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

const stripeSecretKey = defineSecret("STRIPE_SECRET_KEY");

initializeApp();
const db = getFirestore();
const messaging = getMessaging();

const STATUS_LABELS_AR = {
  PENDING: "قيد الانتظار",
  ACCEPTED: "تم قبول طلبك",
  IN_PROGRESS: "الفني في الطريق / يعمل على طلبك",
  COMPLETED: "تم إنجاز الطلب",
  CANCELLED: "تم إلغاء الطلب",
};

async function sendToUser(uid, title, body) {
  const userDoc = await db.collection("users").doc(uid).get();
  const token = userDoc.data()?.fcmToken;
  if (!token) return;
  await messaging.send({
    token,
    notification: { title, body },
  });
}

exports.onBookingWritten = onDocumentWritten("bookings/{bookingId}", async (event) => {
  const before = event.data.before.data();
  const after = event.data.after.data();
  if (!after) return; // booking deleted

  // New booking created — notify technicians of that category is left to client-side
  // polling for now (open-requests list); a topic-based fan-out can be added later.
  if (!before) return;

  // Status changed — notify the customer.
  if (before.status !== after.status) {
    const label = STATUS_LABELS_AR[after.status] || after.status;
    await sendToUser(after.customerId, "تحديث حالة طلبك", label);
  }

  // Technician just got assigned — notify them too.
  if (before.technicianId !== after.technicianId && after.technicianId) {
    await sendToUser(after.technicianId, "تم إسناد طلب جديد لك", after.description || "");
  }
});

/**
 * Callable function the Android app invokes before showing Stripe's PaymentSheet.
 * Creates (or reuses) a Stripe Customer for the signed-in user, then creates a
 * PaymentIntent for the booking amount. The Stripe secret key lives only here,
 * as a Cloud Functions secret — never on the device.
 *
 * Set it with:
 *   firebase functions:secrets:set STRIPE_SECRET_KEY
 */
exports.createPaymentIntent = onCall(
  { secrets: [stripeSecretKey] },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "يجب تسجيل الدخول لإتمام الدفع");
    }
    const stripe = require("stripe")(stripeSecretKey.value());
    const uid = request.auth.uid;
    const { amount, currency } = request.data;

    if (!amount || amount <= 0) {
      throw new HttpsError("invalid-argument", "قيمة الدفع غير صحيحة");
    }

    // Reuse a Stripe customer per Firebase user, stored on their profile doc.
    const userRef = db.collection("users").doc(uid);
    const userSnap = await userRef.get();
    let stripeCustomerId = userSnap.data()?.stripeCustomerId;

    if (!stripeCustomerId) {
      const customer = await stripe.customers.create({
        metadata: { firebaseUid: uid },
      });
      stripeCustomerId = customer.id;
      await userRef.update({ stripeCustomerId });
    }

    const ephemeralKey = await stripe.ephemeralKeys.create(
      { customer: stripeCustomerId },
      { apiVersion: "2024-06-20" }
    );

    const paymentIntent = await stripe.paymentIntents.create({
      amount,
      currency: currency || "usd",
      customer: stripeCustomerId,
      automatic_payment_methods: { enabled: true },
    });

    return {
      clientSecret: paymentIntent.client_secret,
      paymentIntentId: paymentIntent.id,
      customerId: stripeCustomerId,
      ephemeralKey: ephemeralKey.secret,
    };
  }
);
