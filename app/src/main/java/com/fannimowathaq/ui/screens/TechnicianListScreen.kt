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
import com.fannimowathaq.data.model.Technician
import com.fannimowathaq.data.repository.TechnicianRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianListScreen(
    category: String,
    onBack: () -> Unit,
    onTechnicianClick: (String) -> Unit,
    repo: TechnicianRepository = TechnicianRepository()
) {
    var technicians by remember { mutableStateOf<List<Technician>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(category) {
        technicians = repo.getTechniciansByCategory(category)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(androidx.compose.ui.Alignment.Center))
                technicians.isEmpty() -> Text(
                    "لا يوجد فنيون متاحون حالياً في هذا التصنيف",
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center).padding(24.dp),
                    fontSize = 14.sp
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(technicians) { tech ->
                        ElevatedCard(
                            onClick = { onTechnicianClick(tech.uid) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(tech.fullName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text("⭐ ${tech.rating}   •   ${tech.completedJobs} عملية" + if (tech.isVerified) "   •   ✓ موثّق" else "", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
