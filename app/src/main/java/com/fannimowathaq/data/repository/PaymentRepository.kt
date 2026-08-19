package com.fannimowathaq.data.repository

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.ktx.functions
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

data class PaymentIntentResult(
    val clientSecret: String,
    val paymentIntentId: String,
    val customerId: String,
    val ephemeralKey: String
)

/**
 * Talks to the `createPaymentIntent` Cloud Function (functions/index.js) instead of
 * calling Stripe directly — the Stripe secret key must never live in the app.
 * The function returns everything PaymentSheet needs to present Stripe's checkout UI.
 */
class PaymentRepository(
    private val functions: FirebaseFunctions = Firebase.functions
) {
    suspend fun createPaymentIntent(amount: Double, currency: String = "usd"): Result<PaymentIntentResult> {
        return try {
            val amountInSmallestUnit = (amount * 100).toLong() // Stripe expects cents
            val data = hashMapOf(
                "amount" to amountInSmallestUnit,
                "currency" to currency
            )
            val response = functions.getHttpsCallable("createPaymentIntent")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val result = response.data as Map<String, Any>
            Result.success(
                PaymentIntentResult(
                    clientSecret = result["clientSecret"] as String,
                    paymentIntentId = result["paymentIntentId"] as String,
                    customerId = result["customerId"] as String,
                    ephemeralKey = result["ephemeralKey"] as String
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
