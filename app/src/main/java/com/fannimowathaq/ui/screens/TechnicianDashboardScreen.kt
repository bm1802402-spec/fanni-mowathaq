package com.fannimowathaq.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import com.fannimowathaq.data.model.Booking
import com.fannimowathaq.data.model.BookingStatus
import com.fannimowathaq.data.model.PaymentMethod
import com.fannimowathaq.data.model.PaymentStatus
import com.fannimowathaq.data.model.Technician
import com.fannimowathaq.data.repository.TechnicianRepository
import com.fannimowathaq.location.LocationProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private fun statusLabel(status: String): String = when (status) {
    BookingStatus.PENDING.name -> "قيد الانتظار"
    BookingStatus.ACCEPTED.name -> "تم القبول"
    BookingStatus.IN_PROGRESS.name -> "جاري التنفيذ"
    BookingStatus.COMPLETED.name -> "مكتمل"
    BookingStatus.CANCELLED.name -> "ملغي"
    else -> status
}

private fun paymentLabel(method: String, status: String): String {
    val methodLabel = if (method == PaymentMethod.CARD.name) "بطاقة" else "نقداً"
    val statusLabel = if (status == PaymentStatus.PAID.name) "مدفوع ✓" else "غير مدفوع"
    return "الدفع: $methodLabel — $statusLabel"
}

/**
 * Technician-facing dashboard: shows open requests in the technician's category
 * they can accept, plus their own in-progress/assigned jobs with status controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianDashboardScreen(
    onSignOut: () -> Unit,
    repo: TechnicianRepository = TechnicianRepository()
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var technician by remember { mutableStateOf<Technician?>(null) }
    var openRequests by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var myJobs by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var updatingLocation by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val latLng = LocationProvider.getCurrentLatLng(context)
                if (latLng != null) {
                    updatingLocation = true
                    repo.updateTechnicianLocation(uid, latLng.first, latLng.second)
                    updatingLocation = false
                }
            }
        }
    }

    fun updateMyLocation() {
        if (LocationProvider.hasLocationPermission(context)) {
            scope.launch {
                val latLng = LocationProvider.getCurrentLatLng(context)
                if (latLng != null) {
                    updatingLocation = true
                    repo.updateTechnicianLocation(uid, latLng.first, latLng.second)
                    updatingLocation = false
                }
            }
        } else {
            locationPermissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    suspend fun reload(category: String) {
        openRequests = repo.getOpenRequestsForCategory(category)
        myJobs = repo.getBookingsForTechnician(uid)
    }

    LaunchedEffect(uid) {
        technician = try {
            FirebaseFirestore.getInstance().collection("technicians").document(uid).get().await()
                .toObject(Technician::class.java)
        } catch (e: Exception) { null }
        technician?.let { reload(it.category) }
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("لوحة الفني") },
                actions = {
                    IconButton(onClick = { updateMyLocation() }) {
                        if (updatingLocation) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.LocationOn, contentDescription = "تحديث موقعي")
                    }
                    IconButton(onClick = onSignOut) { Icon(Icons.Default.Logout, contentDescription = "تسجيل الخروج") }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                technician == null -> Text(
                    "تعذر تحميل بيانات حسابك كفني",
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("📥 طلبات جديدة (${technician!!.category})", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (openRequests.isEmpty()) {
                        item { Text("لا توجد طلبات جديدة حالياً", fontSize = 13.sp) }
                    }
                    items(openRequests) { booking ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(booking.description, fontSize = 15.sp)
                                if (booking.price > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("السعر المتوقع: ${"%.2f".format(booking.price)} $", fontSize = 13.sp)
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            repo.acceptBooking(booking.id, uid)
                                            reload(technician!!.category)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("قبول الطلب") }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("🛠️ طلباتي الحالية", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (myJobs.isEmpty()) {
                        item { Text("لا توجد طلبات مسندة إليك بعد", fontSize = 13.sp) }
                    }
                    items(myJobs) { booking ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(booking.description, fontSize = 15.sp)
                                Spacer(Modifier.height(6.dp))
                                Text("الحالة: ${statusLabel(booking.status)}", fontSize = 13.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(paymentLabel(booking.paymentMethod, booking.paymentStatus), fontSize = 13.sp)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (booking.status == BookingStatus.ACCEPTED.name) {
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                repo.updateBookingStatus(booking.id, BookingStatus.IN_PROGRESS)
                                                reload(technician!!.category)
                                            }
                                        }) { Text("بدء التنفيذ") }
                                    }
                                    if (booking.status == BookingStatus.IN_PROGRESS.name) {
                                        Button(onClick = {
                                            scope.launch {
                                                repo.updateBookingStatus(booking.id, BookingStatus.COMPLETED)
                                                reload(technician!!.category)
                                            }
                                        }) { Text("إنهاء الطلب") }
                                    }
                                    if (booking.customerLat != 0.0 || booking.customerLng != 0.0) {
                                        OutlinedButton(onClick = {
                                            val uri = Uri.parse("google.navigation:q=${booking.customerLat},${booking.customerLng}")
                                            val intent = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.google.android.apps.maps") }
                                            context.startActivity(intent)
                                        }) { Text("الاتجاهات") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
