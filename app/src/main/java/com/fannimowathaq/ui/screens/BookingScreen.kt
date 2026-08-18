package com.fannimowathaq.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fannimowathaq.data.model.Booking
import com.fannimowathaq.data.model.PaymentMethod
import com.fannimowathaq.data.model.PaymentStatus
import com.fannimowathaq.data.repository.PaymentRepository
import com.fannimowathaq.data.repository.TechnicianRepository
import com.fannimowathaq.location.LocationProvider
import com.google.firebase.auth.FirebaseAuth
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.rememberPaymentSheet
import kotlinx.coroutines.launch

/**
 * Booking flow: describe the job, set an expected price, and choose cash or card.
 * Card payments are collected with Stripe's PaymentSheet; the client secret is
 * fetched from the `createPaymentIntent` Cloud Function (Stripe secret key never
 * lives on-device — see functions/index.js).
 *
 * The customer's location (customerLat/Lng) is captured from the device via
 * FusedLocationProviderClient right before submitting, after requesting the
 * location permission if it hasn't been granted yet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    technicianId: String,
    onBack: () -> Unit,
    onBookingConfirmed: () -> Unit,
    repo: TechnicianRepository = TechnicianRepository(),
    paymentRepo: PaymentRepository = PaymentRepository()
) {
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    // Holds the booking fields while we wait for the Stripe sheet result callback.
    var pendingPaymentIntentId by remember { mutableStateOf<String?>(null) }
    var pendingLat by remember { mutableStateOf(0.0) }
    var pendingLng by remember { mutableStateOf(0.0) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* whether granted or not, callers fall back to (0.0, 0.0) */ }

    suspend fun resolveCustomerLocation(): Pair<Double, Double> {
        if (!LocationProvider.hasLocationPermission(context)) {
            locationPermissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return LocationProvider.getCurrentLatLng(context) ?: (0.0 to 0.0)
    }

    val paymentSheet = rememberPaymentSheet { result ->
        when (result) {
            is PaymentSheetResult.Completed -> {
                submitting = true
                scope.launch {
                    val booking = Booking(
                        customerId = uid,
                        technicianId = technicianId,
                        description = description,
                        price = priceText.toDoubleOrNull() ?: 0.0,
                        paymentMethod = PaymentMethod.CARD.name,
                        paymentStatus = PaymentStatus.PAID.name,
                        stripePaymentIntentId = pendingPaymentIntentId.orEmpty(),
                        customerLat = pendingLat,
                        customerLng = pendingLng
                    )
                    val bookingResult = repo.createBooking(booking)
                    submitting = false
                    bookingResult.fold(
                        onSuccess = { onBookingConfirmed() },
                        onFailure = { error = it.message ?: "تم الدفع لكن فشل إرسال الطلب، تواصل مع الدعم" }
                    )
                }
            }
            is PaymentSheetResult.Canceled -> { submitting = false }
            is PaymentSheetResult.Failed -> {
                submitting = false
                error = "فشلت عملية الدفع، حاول مرة أخرى"
            }
        }
    }

    fun submitCashBooking() {
        submitting = true
        scope.launch {
            val (lat, lng) = resolveCustomerLocation()
            val booking = Booking(
                customerId = uid,
                technicianId = technicianId,
                description = description,
                price = priceText.toDoubleOrNull() ?: 0.0,
                paymentMethod = PaymentMethod.CASH.name,
                paymentStatus = PaymentStatus.UNPAID.name,
                customerLat = lat,
                customerLng = lng
            )
            val result = repo.createBooking(booking)
            submitting = false
            result.fold(
                onSuccess = { onBookingConfirmed() },
                onFailure = { error = it.message ?: "فشل إرسال الطلب" }
            )
        }
    }

    fun submitCardBooking() {
        submitting = true
        error = null
        scope.launch {
            val amount = priceText.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                submitting = false
                error = "أدخل سعراً صحيحاً قبل الدفع بالبطاقة"
                return@launch
            }
            val (lat, lng) = resolveCustomerLocation()
            pendingLat = lat
            pendingLng = lng
            val intentResult = paymentRepo.createPaymentIntent(amount)
            intentResult.fold(
                onSuccess = { intent ->
                    pendingPaymentIntentId = intent.paymentIntentId
                    val config = PaymentSheet.Configuration(
                        merchantDisplayName = "فني موثوق",
                        customer = PaymentSheet.CustomerConfiguration(
                            id = intent.customerId,
                            ephemeralKeySecret = intent.ephemeralKey
                        ),
                        allowsDelayedPaymentMethods = false
                    )
                    submitting = false
                    paymentSheet.presentWithPaymentIntent(intent.clientSecret, config)
                },
                onFailure = {
                    submitting = false
                    error = it.message ?: "تعذر بدء عملية الدفع"
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تأكيد الحجز") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(20.dp)) {
            Text("صف المشكلة أو الخدمة المطلوبة", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("مثال: يوجد تسرب مياه أسفل الحوض") }
            )

            Spacer(Modifier.height(20.dp))
            Text("السعر المتوقع (بالدولار)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("مثال: 50") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))
            Text("طريقة الدفع", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Column {
                PaymentOptionRow(
                    label = "💵  نقداً عند استلام الخدمة",
                    selected = paymentMethod == PaymentMethod.CASH,
                    onClick = { paymentMethod = PaymentMethod.CASH }
                )
                PaymentOptionRow(
                    label = "💳  بطاقة ائتمان / خصم (Stripe)",
                    selected = paymentMethod == PaymentMethod.CARD,
                    onClick = { paymentMethod = PaymentMethod.CARD }
                )
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (paymentMethod == PaymentMethod.CASH) submitCashBooking() else submitCardBooking()
                },
                enabled = !submitting && description.isNotBlank() && priceText.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (submitting) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(if (paymentMethod == PaymentMethod.CASH) "إرسال الطلب" else "المتابعة للدفع")
            }
        }
    }
}

@Composable
private fun PaymentOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 15.sp)
    }
}
