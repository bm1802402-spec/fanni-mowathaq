package com.fannimowathaq.notifications

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives push notifications sent from the backend (a Firebase Cloud Function —
 * see notifications/README notes) when a booking's status changes or a technician
 * gets a new job offer, and stores the device's FCM token so the server knows
 * where to send them.
 */
class FanniMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        saveTokenToFirestore(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "فني موثوق"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        NotificationHelper.show(applicationContext, title, body)
    }

    private fun saveTokenToFirestore(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .update("fcmToken", token)
    }
}
