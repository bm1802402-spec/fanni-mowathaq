package com.fannimowathaq.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fannimowathaq.data.model.Technician
import com.fannimowathaq.ui.components.MapPreview
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianProfileScreen(
    technicianId: String,
    onBack: () -> Unit,
    onBookClick: (String) -> Unit
) {
    var technician by remember { mutableStateOf<Technician?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(technicianId) {
        technician = try {
            FirebaseFirestore.getInstance().collection("technicians")
                .document(technicianId).get().await().toObject(Technician::class.java)
        } catch (e: Exception) { null }
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ملف الفني") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(androidx.compose.ui.Alignment.Center))
                technician == null -> Text("تعذر تحميل بيانات الفني", modifier = Modifier.align(androidx.compose.ui.Alignment.Center))
                else -> {
                    val t = technician!!
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Text(t.fullName, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("⭐ ${t.rating}   •   ${t.completedJobs} عملية منجزة", fontSize = 15.sp)
                        if (t.isVerified) {
                            Spacer(Modifier.height(4.dp))
                            Text("✓ فني موثّق", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(t.bio.ifBlank { "لا توجد نبذة تعريفية بعد." }, fontSize = 14.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("الموقع", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        MapPreview(latitude = t.latitude, longitude = t.longitude, markerTitle = t.fullName)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { onBookClick(t.uid) },
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) { Text("احجز الآن") }
                    }
                }
            }
        }
    }
}
