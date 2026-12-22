package com.example.spotit.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.spotit.R
import com.example.spotit.core.common.AppConstants
import com.example.spotit.feature.home.HomeScreen
import com.example.spotit.feature.items.AddEditItemScreen
import com.example.spotit.feature.items.ItemDetailScreen
import com.example.spotit.feature.items.ItemsListScreen
import com.example.spotit.feature.locations.LocationDetailScreen
import com.example.spotit.feature.locations.LocationsScreen
import com.example.spotit.feature.onboarding.OnboardingScreen
import com.example.spotit.feature.qr.QrBoxDetailScreen
import com.example.spotit.feature.qr.QrBoxesScreen
import com.example.spotit.feature.qr.QrScannerScreen
import com.example.spotit.feature.reminders.RemindersScreen
import com.example.spotit.feature.search.SearchScreen
import com.example.spotit.feature.settings.SettingsScreen

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(SpotItRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
    BottomNavTab(SpotItRoutes.ITEMS, R.string.nav_items, Icons.Outlined.Inventory2),
    BottomNavTab(SpotItRoutes.LOCATIONS, R.string.nav_locations, Icons.Outlined.LocationOn),
    BottomNavTab(SpotItRoutes.REMINDERS, R.string.nav_reminders, Icons.Outlined.Notifications),
    BottomNavTab(SpotItRoutes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings)
)

@Composable
fun SpotItNavHost(
    startDestination: String,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route } ||
        currentRoute == SpotItRoutes.ITEMS_BY_CATEGORY ||
        currentRoute == SpotItRoutes.REMINDERS_FOR_ITEM

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route ||
                            (tab.route == SpotItRoutes.ITEMS && currentRoute == SpotItRoutes.ITEMS_BY_CATEGORY)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SpotItRoutes.ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(SpotItRoutes.HOME) {
                            popUpTo(SpotItRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(SpotItRoutes.HOME) {
                HomeScreen(
                    onOpenSearch = { navController.navigate(SpotItRoutes.SEARCH) },
                    onAddItem = { navController.navigate(SpotItRoutes.addItem()) },
                    onScanQr = { navController.navigate(SpotItRoutes.QR_SCAN) },
                    onOpenItemDetail = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    onOpenItemsList = { navController.navigate(SpotItRoutes.ITEMS) },
                    onOpenCategory = { catId -> navController.navigate(SpotItRoutes.itemsByCategory(catId)) },
                    onOpenLocation = { locId -> navController.navigate(SpotItRoutes.locationDetail(locId)) },
                    onOpenLocationsTab = { navController.navigate(SpotItRoutes.LOCATIONS) },
                    onOpenBoxes = { navController.navigate(SpotItRoutes.QR_BOXES) }
                )
            }

            composable(
                route = SpotItRoutes.ITEMS_BY_CATEGORY,
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType; defaultValue = "" })
            ) {
                ItemsListScreen(
                    onAddItem = { navController.navigate(SpotItRoutes.addItem()) },
                    onOpenItemDetail = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    onOpenSearch = { navController.navigate(SpotItRoutes.SEARCH) }
                )
            }

            composable(SpotItRoutes.ITEMS) {
                ItemsListScreen(
                    onAddItem = { navController.navigate(SpotItRoutes.addItem()) },
                    onOpenItemDetail = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    onOpenSearch = { navController.navigate(SpotItRoutes.SEARCH) }
                )
            }

            composable(
                route = SpotItRoutes.ADD_EDIT_ITEM,
                arguments = listOf(
                    navArgument("itemId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("locationId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("boxId") { type = NavType.StringType; defaultValue = "" }
                )
            ) {
                AddEditItemScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.navigate(SpotItRoutes.itemDetail(savedId)) {
                            popUpTo(SpotItRoutes.ADD_EDIT_ITEM) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = SpotItRoutes.ITEM_DETAIL,
                arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "${AppConstants.DEEP_LINK_ITEM_URI}{itemId}" }
                )
            ) {
                ItemDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onEditItem = { id -> navController.navigate(SpotItRoutes.editItem(id)) },
                    onOpenBox = { boxId -> navController.navigate(SpotItRoutes.qrBoxDetail(boxId)) },
                    onAddReminder = { itemId -> navController.navigate(SpotItRoutes.remindersForItem(itemId)) }
                )
            }

            composable(SpotItRoutes.LOCATIONS) {
                LocationsScreen(
                    onOpenLocationDetail = { locId -> navController.navigate(SpotItRoutes.locationDetail(locId)) },
                    onOpenQrBoxes = { navController.navigate(SpotItRoutes.QR_BOXES) }
                )
            }

            composable(
                route = SpotItRoutes.LOCATION_DETAIL,
                arguments = listOf(navArgument("locationId") { type = NavType.StringType })
            ) {
                LocationDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenLocation = { id -> navController.navigate(SpotItRoutes.locationDetail(id)) },
                    onOpenItem = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    onAddItemHere = { locId -> navController.navigate(SpotItRoutes.addItem(locationId = locId)) }
                )
            }

            composable(SpotItRoutes.SEARCH) {
                SearchScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenItemDetail = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) }
                )
            }

            composable(SpotItRoutes.QR_BOXES) {
                QrBoxesScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenBoxDetail = { id -> navController.navigate(SpotItRoutes.qrBoxDetail(id)) },
                    onOpenScanner = { navController.navigate(SpotItRoutes.QR_SCAN) }
                )
            }

            composable(
                route = SpotItRoutes.QR_BOX_DETAIL,
                arguments = listOf(navArgument("boxId") { type = NavType.StringType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "${AppConstants.DEEP_LINK_BOX_URI}{boxId}" }
                )
            ) {
                QrBoxDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenItem = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    onAddItemToBox = { boxId -> navController.navigate(SpotItRoutes.addItem(boxId = boxId)) }
                )
            }

            composable(SpotItRoutes.QR_SCAN) {
                QrScannerScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onBoxFound = { boxId ->
                        navController.navigate(SpotItRoutes.qrBoxDetail(boxId)) {
                            popUpTo(SpotItRoutes.QR_SCAN) { inclusive = true }
                        }
                    },
                    onItemFound = { itemId ->
                        navController.navigate(SpotItRoutes.itemDetail(itemId)) {
                            popUpTo(SpotItRoutes.QR_SCAN) { inclusive = true }
                        }
                    }
                )
            }

            composable(SpotItRoutes.REMINDERS) {
                RemindersScreen(
                    onOpenItem = { itemId -> navController.navigate(SpotItRoutes.itemDetail(itemId)) }
                )
            }

            composable(
                route = SpotItRoutes.REMINDERS_FOR_ITEM,
                arguments = listOf(navArgument("itemId") { type = NavType.StringType; defaultValue = "" })
            ) { backStackEntry ->
                val itemId = backStackEntry.arguments?.getString("itemId")
                RemindersScreen(
                    onOpenItem = { id -> navController.navigate(SpotItRoutes.itemDetail(id)) },
                    initialItemId = itemId
                )
            }

            composable(SpotItRoutes.SETTINGS) {
                SettingsScreen()
            }
        }
    }
}
