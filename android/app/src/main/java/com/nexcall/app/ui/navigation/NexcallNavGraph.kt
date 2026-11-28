package com.nexcall.app.ui.navigation

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nexcall.app.data.local.BusinessEntity
import com.nexcall.app.ui.screens.AboutScreen
import com.nexcall.app.ui.screens.ActivityHistoryScreen
import com.nexcall.app.ui.screens.BlockedNumbersScreen
import com.nexcall.app.ui.screens.BusinessProfileScreen
import com.nexcall.app.ui.screens.DirectoryScreen
import com.nexcall.app.ui.screens.HelpScreen
import com.nexcall.app.ui.screens.HomeScreen
import com.nexcall.app.ui.screens.OnboardingScreen
import com.nexcall.app.ui.screens.PrivacyScreen
import com.nexcall.app.ui.screens.ProtectionScreen
import com.nexcall.app.ui.screens.ReportScreen
import com.nexcall.app.ui.screens.ResultScreen
import com.nexcall.app.ui.screens.SearchScreen
import com.nexcall.app.ui.screens.SettingsScreen
import com.nexcall.app.ui.screens.SplashScreen
import com.nexcall.app.ui.screens.TrustedNumbersScreen
import com.nexcall.app.ui.screens.UserProfileScreen
import com.nexcall.app.ui.viewmodel.NexcallViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SEARCH = "search"
    const val RESULT = "result"
    const val REPORT = "report/{number}/{dispute}"
    const val ACTIVITY = "activity"
    const val PROTECTION = "protection"
    const val BLOCKED = "blocked"
    const val TRUSTED = "trusted"
    const val DIRECTORY = "directory"
    const val BUSINESS_PROFILE = "business_profile"
    const val SETTINGS = "settings"
    const val USER_PROFILE = "user_profile"
    const val PRIVACY = "privacy"
    const val HELP = "help"
    const val ABOUT = "about"

    fun reportRoute(number: String, isDispute: Boolean = false): String =
        "report/${Uri.encode(number)}/$isDispute"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, "Inicio", Icons.Rounded.Home),
    BottomNavTab(Routes.SEARCH, "Buscar", Icons.Rounded.Search),
    BottomNavTab(Routes.ACTIVITY, "Actividad", Icons.Rounded.History),
    BottomNavTab(Routes.PROTECTION, "Protección", Icons.Rounded.Shield),
    BottomNavTab(Routes.SETTINGS, "Ajustes", Icons.Rounded.Settings)
)

@Composable
fun NexcallAppRoot(viewModel: NexcallViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsState()
    val protectionState by viewModel.protectionState.collectAsState()
    val summary by viewModel.dashboardSummary.collectAsState()
    val lookupState by viewModel.lookupState.collectAsState()
    val callHistory by viewModel.callHistory.collectAsState()
    val blockedNumbers by viewModel.blockedNumbers.collectAsState()
    val trustedNumbers by viewModel.trustedNumbers.collectAsState()
    val businesses by viewModel.businesses.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val ownReports by viewModel.ownReports.collectAsState()
    val feedback by viewModel.feedbackMessage.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var selectedBusiness by remember { mutableStateOf<BusinessEntity?>(null) }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    // Launchers reales de permisos progresivos y RoleManager
    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshProtectionStatus()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshProtectionStatus()
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setAllowLocalContacts(granted)
        viewModel.refreshProtectionStatus()
    }

    val requestCallScreeningRole: () -> Unit = {
        viewModel.getCallScreeningRoleIntent()?.let { roleLauncher.launch(it) }
    }

    val requestNotificationsPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val requestContactsPermission: () -> Unit = {
        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onboardingCompleted = prefs.onboardingCompleted,
                    onNavigateToOnboarding = {
                        navController.navigate(Routes.ONBOARDING) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    isCallScreeningRoleHeld = protectionState.isCallScreeningRoleHeld,
                    onRequestCallScreeningRole = requestCallScreeningRole,
                    onFinish = {
                        viewModel.completeOnboarding()
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    protectionState = protectionState,
                    summary = summary,
                    protectionMode = prefs.protectionMode,
                    isSyncing = isSyncing,
                    onRequestCallScreeningRole = requestCallScreeningRole,
                    onRequestNotifications = requestNotificationsPermission,
                    onManualSync = { viewModel.triggerManualSync() },
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenHistory = { navController.navigate(Routes.ACTIVITY) },
                    onOpenBlocked = { navController.navigate(Routes.BLOCKED) },
                    onOpenDirectory = { navController.navigate(Routes.DIRECTORY) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    lookupState = lookupState,
                    recentSearches = recentSearches,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onSearch = { num ->
                        viewModel.performReverseLookup(num) {
                            navController.navigate(Routes.RESULT)
                        }
                    },
                    onOpenDirectory = { navController.navigate(Routes.DIRECTORY) }
                )
            }

            composable(Routes.RESULT) {
                ResultScreen(
                    profile = lookupState.profile,
                    onBack = { navController.popBackStack() },
                    onReport = { num, isDispute ->
                        navController.navigate(Routes.reportRoute(num, isDispute))
                    },
                    onBlockToggle = { profile ->
                        if (profile.isBlockedLocally) {
                            viewModel.unblockNumber(profile.normalizedNumber)
                        } else {
                            viewModel.blockNumber(profile.normalizedNumber)
                        }
                    },
                    onTrustToggle = { profile ->
                        if (profile.isTrustedLocally) {
                            viewModel.removeTrustedNumber(profile.normalizedNumber)
                        } else {
                            viewModel.trustNumber(profile.normalizedNumber)
                        }
                    },
                    onCancelOwnReport = { id, num ->
                        viewModel.cancelOwnReport(id, num)
                    }
                )
            }

            composable(
                route = Routes.REPORT,
                arguments = listOf(
                    navArgument("number") { type = NavType.StringType },
                    navArgument("dispute") { type = NavType.BoolType }
                )
            ) { entry ->
                val number = Uri.decode(entry.arguments?.getString("number").orEmpty())
                val isDispute = entry.arguments?.getBoolean("dispute") ?: false
                ReportScreen(
                    initialNumber = number,
                    isDispute = isDispute,
                    onBack = { navController.popBackStack() },
                    onSubmit = { num, cat, comment, dispute ->
                        viewModel.submitReport(num, cat, comment, dispute) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(Routes.ACTIVITY) {
                ActivityHistoryScreen(
                    history = callHistory,
                    onLookup = { num ->
                        viewModel.performReverseLookup(num) {
                            navController.navigate(Routes.RESULT)
                        }
                    },
                    onReport = { num -> navController.navigate(Routes.reportRoute(num, false)) },
                    onBlock = { num -> viewModel.blockNumber(num) },
                    onTrust = { num -> viewModel.trustNumber(num) },
                    onClearHistory = { viewModel.clearCallHistory() }
                )
            }

            composable(Routes.PROTECTION) {
                ProtectionScreen(
                    prefs = prefs,
                    isContactsPermissionGranted = protectionState.isContactsPermissionGranted,
                    blockedCount = blockedNumbers.size,
                    trustedCount = trustedNumbers.size,
                    onSelectMode = { viewModel.setProtectionMode(it) },
                    onToggleAllowContacts = { viewModel.setAllowLocalContacts(it) },
                    onRequestContactsPermission = requestContactsPermission,
                    onToggleBlockHighConfidence = { viewModel.setBlockHighConfidenceSpam(it) },
                    onToggleSilenceSuspicious = { viewModel.setSilenceSuspiciousCalls(it) },
                    onThresholdChange = { viewModel.setCustomRiskThreshold(it) },
                    onToggleCategory = { viewModel.toggleCustomBlockedCategory(it) },
                    onOpenBlockedList = { navController.navigate(Routes.BLOCKED) },
                    onOpenTrustedList = { navController.navigate(Routes.TRUSTED) }
                )
            }

            composable(Routes.BLOCKED) {
                BlockedNumbersScreen(
                    blocked = blockedNumbers,
                    onBack = { navController.popBackStack() },
                    onAddBlocked = { num, reason -> viewModel.blockNumber(num, reason) },
                    onRemoveBlocked = { num -> viewModel.unblockNumber(num) }
                )
            }

            composable(Routes.TRUSTED) {
                TrustedNumbersScreen(
                    trusted = trustedNumbers,
                    onBack = { navController.popBackStack() },
                    onAddTrusted = { num, label -> viewModel.trustNumber(num, label) },
                    onRemoveTrusted = { num -> viewModel.removeTrustedNumber(num) }
                )
            }

            composable(Routes.DIRECTORY) {
                DirectoryScreen(
                    businesses = businesses,
                    onBack = { navController.popBackStack() },
                    onSelectBusiness = { biz ->
                        selectedBusiness = biz
                        navController.navigate(Routes.BUSINESS_PROFILE)
                    },
                    onSubmitBusiness = { name, num, cat, desc, web, sched ->
                        viewModel.submitBusiness(name, num, cat, desc, web, sched) {}
                    }
                )
            }

            composable(Routes.BUSINESS_PROFILE) {
                BusinessProfileScreen(
                    business = selectedBusiness,
                    onBack = { navController.popBackStack() },
                    onLookupNumber = { num ->
                        viewModel.performReverseLookup(num) {
                            navController.navigate(Routes.RESULT)
                        }
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    protectionState = protectionState,
                    onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                    onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
                    onToggleRemoteLookupCalls = { viewModel.setRemoteLookupDuringCalls(it) },
                    onToggleAutoSync = { viewModel.setAutoSyncEnabled(it) },
                    onRequestCallScreeningRole = requestCallScreeningRole,
                    onRequestNotificationsPermission = requestNotificationsPermission,
                    onClearCache = { viewModel.clearCache() },
                    onClearHistory = { viewModel.clearCallHistory() },
                    onOpenAccount = { navController.navigate(Routes.USER_PROFILE) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }

            composable(Routes.USER_PROFILE) {
                UserProfileScreen(
                    prefs = prefs,
                    ownReports = ownReports,
                    isBackendConfigured = protectionState.isBackendConfigured,
                    onBack = { navController.popBackStack() },
                    onSignIn = { email, pass -> viewModel.signIn(email, pass) },
                    onSignUp = { email, pass -> viewModel.signUp(email, pass) },
                    onSignOut = { viewModel.signOut() },
                    onDeleteAccount = { viewModel.requestAccountDeletion() }
                )
            }

            composable(Routes.PRIVACY) {
                PrivacyScreen(
                    onBack = { navController.popBackStack() },
                    onRequestDataDeletion = { viewModel.requestAccountDeletion() }
                )
            }

            composable(Routes.HELP) {
                HelpScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
