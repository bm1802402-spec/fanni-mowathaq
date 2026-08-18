package com.fannimowathaq.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Signup : Screen("signup")
    data object RoleRouter : Screen("role_router")
    data object Home : Screen("home")
    data object TechnicianDashboard : Screen("technician_dashboard")
    data object TechnicianList : Screen("technicians/{category}") {
        fun createRoute(category: String) = "technicians/$category"
    }
    data object TechnicianProfile : Screen("technician/{technicianId}") {
        fun createRoute(id: String) = "technician/$id"
    }
    data object Booking : Screen("booking/{technicianId}") {
        fun createRoute(id: String) = "booking/$id"
    }
    data object MyBookings : Screen("my_bookings")
}
