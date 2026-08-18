package com.fannimowathaq.data.model

/**
 * Core data models for Fanni Mowathaq.
 * These map directly to Firestore collections:
 *   users/{uid}
 *   technicians/{uid}
 *   bookings/{bookingId}
 */

enum class ServiceCategory(val displayName: String, val emoji: String) {
    ELECTRICITY("كهرباء", "⚡"),
    PLUMBING("سباكة", "🚰"),
    AC("تكييف", "❄️"),
    MECHANIC("ميكانيكا", "🚗")
}

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val isTechnician: Boolean = false,
    val fcmToken: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Technician(
    val uid: String = "",
    val fullName: String = "",
    val category: String = ServiceCategory.ELECTRICITY.name,
    val rating: Double = 0.0,
    val completedJobs: Int = 0,
    val isVerified: Boolean = false,
    val bio: String = "",
    val phone: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoUrl: String = ""
)

enum class BookingStatus { PENDING, ACCEPTED, IN_PROGRESS, COMPLETED, CANCELLED }

enum class PaymentMethod { CASH, CARD }
enum class PaymentStatus { UNPAID, PAID }

data class Booking(
    val id: String = "",
    val customerId: String = "",
    val technicianId: String = "",
    val category: String = "",
    val description: String = "",
    val status: String = BookingStatus.PENDING.name,
    val customerLat: Double = 0.0,
    val customerLng: Double = 0.0,
    val price: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val stripePaymentIntentId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
