package com.example.micasaestucasa.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.micasaestucasa.data.viewmodel.ChatViewModel
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel
import com.example.micasaestucasa.ui.owner.AddEditPropertyScreen
import com.example.micasaestucasa.ui.owner.MyPropertiesScreen
import com.example.micasaestucasa.ui.profile.ProfileScreen
import com.example.micasaestucasa.ui.tenant.FilterBottomSheet
import com.example.micasaestucasa.ui.tenant.MapScreen
import com.example.micasaestucasa.ui.tenant.MyBookingsScreen
import com.example.micasaestucasa.ui.tenant.PropertyDetailScreen
import com.example.micasaestucasa.ui.tenant.PropertyListScreen
import com.example.micasaestucasa.ui.tenant.RequestBookingScreen
import com.example.micasaestucasa.ui.owner.IncomingRequestsScreen
import com.example.micasaestucasa.ui.chat.ChatListScreen
import com.example.micasaestucasa.ui.chat.ChatScreen
import com.example.micasaestucasa.ui.rating.RateUserScreen
import com.example.micasaestucasa.ui.admin.AdminPanelScreen

data class NavigationItem(val route: String, val label: String, val icon: String)

@Composable
fun MainScreen(
    userRoles: List<String>,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val propertyViewModel: PropertyViewModel = viewModel()
    val chatViewModel: ChatViewModel = viewModel()
    var showFilters by remember { mutableStateOf(false) }

    val items = mutableListOf<NavigationItem>().apply {
        add(NavigationItem("home", "Home", "🏠"))
        if (userRoles.contains("tenant")) {
            add(NavigationItem("searchList", "Search", "🔍"))
            add(NavigationItem("searchMap", "Map", "🗺️"))
            add(NavigationItem("myBookings", "My Bookings", "📅"))
        }
        if (userRoles.contains("owner")) {
            add(NavigationItem("myProperties", "My Properties", "📋"))
            add(NavigationItem("incomingRequests", "Requests", "📨"))
        }
        if (userRoles.contains("admin")) {
            add(NavigationItem("admin", "Admin", "🔧"))
        }
        add(NavigationItem("chats", "Chats", "💬"))
        add(NavigationItem("profile", "Profile", "👤"))
    }

    if (showFilters) {
        FilterBottomSheet(
            filters = propertyViewModel.currentFilters,
            onApply = { filters ->
                propertyViewModel.applyFilters(filters)
                showFilters = false
            },
            onDismiss = { showFilters = false }
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                items.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(item.icon) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(userRoles.joinToString())
            }
            composable("profile") {
                ProfileScreen(onLogout = onLogout)
            }
            composable("admin") {
                AdminPanelScreen(onLogout = onLogout)
            }
            composable("chats") {
                ChatListScreen(onChatClick = { chat ->
                    navController.navigate("chat/${chat.id}")
                }, chatViewModel = chatViewModel)
            }
            composable("chat/{chatId}") { backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
                ChatScreen(
                    chatId = chatId,
                    onBack = { navController.popBackStack() },
                    chatViewModel = chatViewModel
                )
            }

            if (userRoles.contains("tenant")) {
                composable("searchList") {
                    PropertyListScreen(
                        onPropertyClick = { property ->
                            navController.navigate("propertyDetail/${property.id}")
                        },
                        onOpenFilters = { showFilters = true },
                        propertyViewModel = propertyViewModel
                    )
                }
                composable("searchMap") {
                    val properties by propertyViewModel.filteredProperties.collectAsState()
                    val isLoading by propertyViewModel.isLoading.collectAsState()
                    MapScreen(
                        properties = properties,
                        isLoading = isLoading,
                        onMarkerClick = { property ->
                            navController.navigate("propertyDetail/${property.id}")
                        },
                        onLoadRequest = { propertyViewModel.loadAllProperties() }
                    )
                }
                composable("myBookings") {
                    MyBookingsScreen(
                        onRateUser = { bookingId, reviewedId, reviewedName ->
                            navController.navigate("rateUser/$bookingId/$reviewedId/$reviewedName")
                        }
                    )
                }
                composable("rateUser/{bookingId}/{reviewedId}/{reviewedName}") { backStackEntry ->
                    val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
                    val reviewedId = backStackEntry.arguments?.getString("reviewedId") ?: ""
                    val reviewedName = backStackEntry.arguments?.getString("reviewedName") ?: ""
                    RateUserScreen(
                        bookingId = bookingId,
                        reviewedId = reviewedId,
                        reviewedName = reviewedName,
                        onSubmitComplete = { navController.popBackStack() },
                        onCancel = { navController.popBackStack() }
                    )
                }
                composable("propertyDetail/{propertyId}") { backStackEntry ->
                    val propertyId = backStackEntry.arguments?.getString("propertyId") ?: ""
                    PropertyDetailScreen(
                        propertyId = propertyId,
                        onBack = { navController.popBackStack() },
                        onRequestBooking = {
                            navController.navigate("requestBooking/$propertyId")
                        },
                        userRoles = userRoles,
                        propertyViewModel = propertyViewModel
                    )
                }
                composable("requestBooking/{propertyId}") { backStackEntry ->
                    val propertyId = backStackEntry.arguments?.getString("propertyId") ?: ""
                    var property by remember { mutableStateOf<com.example.micasaestucasa.data.models.Property?>(null) }
                    var isLoading by remember { mutableStateOf(true) }

                    LaunchedEffect(propertyId) {
                        isLoading = true
                        property = propertyViewModel.getPropertyById(propertyId) 
                            ?: propertyViewModel.fetchPropertyById(propertyId)
                        isLoading = false
                    }

                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (property != null) {
                        RequestBookingScreen(
                            property = property!!,
                            onBack = { navController.popBackStack() },
                            onBookingComplete = { navController.popBackStack() }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text("Property not found")
                        }
                    }
                }
            }
            if (userRoles.contains("owner")) {
                composable("myProperties") {
                    MyPropertiesScreen(
                        onAddProperty = {
                            navController.navigate("addEditProperty")
                        },
                        onEditProperty = { property ->
                            navController.navigate("addEditProperty/${property.id}")
                        }
                    )
                }
                composable("incomingRequests") {
                    IncomingRequestsScreen(
                        onRateUser = { bookingId, reviewedId, reviewedName ->
                            navController.navigate("rateUser/$bookingId/$reviewedId/$reviewedName")
                        }
                    )
                }
                composable("addEditProperty") {
                    AddEditPropertyScreen(
                        propertyId = null,
                        onSaveComplete = { navController.popBackStack() },
                        onCancel = { navController.popBackStack() }
                    )
                }
                composable("addEditProperty/{propertyId}") { backStackEntry ->
                    val propertyId = backStackEntry.arguments?.getString("propertyId")
                    AddEditPropertyScreen(
                        propertyId = propertyId,
                        onSaveComplete = { navController.popBackStack() },
                        onCancel = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(userRole: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Welcome to Mi Casa es Tu Casa!", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        Text("You are logged in as: $userRole")
    }
}
