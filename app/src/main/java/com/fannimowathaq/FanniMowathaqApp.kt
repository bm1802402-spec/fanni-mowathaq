package com.fannimowathaq

import android.app.Application
import com.google.firebase.FirebaseApp
import com.stripe.android.PaymentConfiguration

class FanniMowathaqApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)

        // Publishable keys are safe to ship in the app (unlike secret keys).
        // Replace with your real Stripe publishable key from the Stripe Dashboard.
        PaymentConfiguration.init(applicationContext, "pk_test_YOUR_STRIPE_PUBLISHABLE_KEY")
    }
}
