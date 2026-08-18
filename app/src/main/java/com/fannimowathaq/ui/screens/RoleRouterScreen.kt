package com.fannimowathaq.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fannimowathaq.ui.viewmodel.AuthViewModel

/**
 * Transient screen shown right after login/app-start while we look up
 * whether the logged-in account is a technician or a customer, then
 * routes to the matching home screen. Never stays on the back stack.
 */
@Composable
fun RoleRouterScreen(
    viewModel: AuthViewModel = viewModel(),
    onRoutedToCustomer: () -> Unit,
    onRoutedToTechnician: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.registerFcmToken()
        val isTechnician = viewModel.fetchIsTechnician()
        if (isTechnician) onRoutedToTechnician() else onRoutedToCustomer()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
