package com.fannimowathaq.data.repository

import com.fannimowathaq.data.model.Booking
import com.fannimowathaq.data.model.Technician
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Reads technician listings and writes bookings to Firestore.
 */
class TechnicianRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun getTechniciansByCategory(category: String): List<Technician> {
        return try {
            db.collection("technicians")
                .whereEqualTo("category", category)
                .get().await()
                .toObjects(Technician::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getFeaturedTechnicians(limit: Long = 10): List<Technician> {
        return try {
            db.collection("technicians")
                .orderBy("rating")
                .limit(limit)
                .get().await()
                .toObjects(Technician::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun createBooking(booking: Booking): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            db.collection("bookings").document(id).set(booking.copy(id = id)).await()
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBookingsForUser(uid: String): List<Booking> {
        return try {
            db.collection("bookings")
                .whereEqualTo("customerId", uid)
                .get().await()
                .toObjects(Booking::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Requests still open for any technician in this category to pick up. */
    suspend fun getOpenRequestsForCategory(category: String): List<Booking> {
        return try {
            db.collection("bookings")
                .whereEqualTo("category", category)
                .whereEqualTo("status", com.fannimowathaq.data.model.BookingStatus.PENDING.name)
                .get().await()
                .toObjects(Booking::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Jobs already assigned to this technician (accepted / in progress / completed). */
    suspend fun getBookingsForTechnician(technicianId: String): List<Booking> {
        return try {
            db.collection("bookings")
                .whereEqualTo("technicianId", technicianId)
                .get().await()
                .toObjects(Booking::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Technician accepts an open request, claiming it and attaching their id. */
    suspend fun acceptBooking(bookingId: String, technicianId: String): Result<Unit> {
        return try {
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "technicianId" to technicianId,
                        "status" to com.fannimowathaq.data.model.BookingStatus.ACCEPTED.name
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, status: com.fannimowathaq.data.model.BookingStatus): Result<Unit> {
        return try {
            db.collection("bookings").document(bookingId)
                .update("status", status.name).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Lets a technician publish their current location so customers can see it on the map. */
    suspend fun updateTechnicianLocation(technicianId: String, latitude: Double, longitude: Double): Result<Unit> {
        return try {
            db.collection("technicians").document(technicianId)
                .update(mapOf("latitude" to latitude, "longitude" to longitude)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
