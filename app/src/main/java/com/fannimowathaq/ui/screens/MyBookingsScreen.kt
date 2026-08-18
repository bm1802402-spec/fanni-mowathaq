package com.fannimowathaq.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fannimowathaq.data.model.Booking
import com.fannimowathaq.data.model.BookingStatus
import com.fannimowathaq.data.model.PaymentMethod
import com.fannimowathaq.data.model.PaymentStatus
import com.fannimowathaq.data.repository.TechnicianRepository
import com.google.firebase.auth.FirebaseAuth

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    onBack: () -> Unit,
    repo: TechnicianRepository = TechnicianRepository()
) {
    var bookings by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    LaunchedEffect(uid) {
        bookings = repo.getBookingsForUser(uid)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("طلباتي") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(androidx.compose.ui.Alignment.Center))
                bookings.isEmpty() -> Text(
                    "لا يوجد لديك طلبات حتى الآن",
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(bookings) { booking ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(booking.description, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                Text("الحالة: ${statusLabel(booking.status)}", fontSize = 13.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(paymentLabel(booking.paymentMethod, booking.paymentStatus), fontSize = 13.sp)
                                if (booking.price > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("السعر: ${"%.2f".format(booking.price)} $", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
