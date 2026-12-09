package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.KabadiDatabase
import com.example.data.KabadiRepository
import com.example.ui.KabadiViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.BookPickupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.KabadiTheme
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(
        route = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        tag = "nav_home_tab"
    ),
    BOOK(
        route = "book_pickup",
        labelRes = R.string.nav_book,
        selectedIcon = Icons.Rounded.LocalShipping,
        unselectedIcon = Icons.Outlined.LocalShipping,
        tag = "nav_book_tab"
    ),
    ADMIN(
        route = "admin",
        labelRes = R.string.nav_admin,
        selectedIcon = Icons.Rounded.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings,
        tag = "nav_admin_tab"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KabadiTheme {
                GharGharKabadiApp()
            }
        }
    }
}

@Composable
fun GharGharKabadiApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        val db = KabadiDatabase.getInstance(context.applicationContext)
        KabadiRepository(
            scrapRateDao = db.scrapRateDao(),
            pickupOrderDao = db.pickupOrderDao(),
            businessSettingsDao = db.businessSettingsDao(),
            appContext = context.applicationContext
        )
    }
    val viewModel: KabadiViewModel = viewModel(
        factory = KabadiViewModel.Factory(repository)
    )

    val rates by viewModel.scrapRates.collectAsStateWithLifecycle()
    val orders by viewModel.pickupOrders.collectAsStateWithLifecycle()
    val settings by viewModel.businessSettings.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
    val lastSubmittedOrder by viewModel.lastSubmittedOrder.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val adminLoginError by viewModel.adminLoginError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var preselectedRateId by rememberSaveable { mutableStateOf<Int?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentTab != AppDestination.HOME) {
        BackHandler {
            currentTab = AppDestination.HOME
        }
    }

    val useNavigationRail = LocalConfiguration.current.screenWidthDp >= 640

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!useNavigationRail) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = currentTab == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PureWhite,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag(dest.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = currentTab == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = {
                                Text(stringResource(dest.labelRes))
                            },
                            modifier = Modifier.testTag(dest.tag)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    AppDestination.HOME -> HomeScreen(
                        rates = rates,
                        settings = settings,
                        onBookPickupClick = { rateId ->
                            preselectedRateId = rateId
                            currentTab = AppDestination.BOOK
                        },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                    AppDestination.BOOK -> BookPickupScreen(
                        rates = rates,
                        settings = settings,
                        preselectedRateId = preselectedRateId,
                        isSubmitting = isSubmittingOrder,
                        lastSubmittedOrder = lastSubmittedOrder,
                        onSubmitOrder = viewModel::submitOrder,
                        onClearSubmittedOrder = viewModel::clearLastSubmittedOrder,
                        onNavigateHome = { currentTab = AppDestination.HOME },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                    AppDestination.ADMIN -> AdminScreen(
                        isUnlocked = isAdminUnlocked,
                        loginError = adminLoginError,
                        orders = orders,
                        rates = rates,
                        settings = settings,
                        onUnlock = viewModel::unlockAdmin,
                        onClearLoginError = viewModel::clearAdminLoginError,
                        onLock = viewModel::lockAdmin,
                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                        onUpdateRate = viewModel::updateRate,
                        onAddCustomRate = viewModel::addCustomRate,
                        onSaveSettings = viewModel::updateSettings,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }
            }
        }
    }
}
