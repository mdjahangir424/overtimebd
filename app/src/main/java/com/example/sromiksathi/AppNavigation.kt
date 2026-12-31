package com.example.sromiksathi

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.sromiksathi.core.security.BiometricAuth
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.sromiksathi.core.datastore.AppSettings
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.firebase.FirebaseBootstrap
import com.example.sromiksathi.core.firebase.FirebaseInitResult
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.StringsProvider
import com.example.sromiksathi.data.model.LoanType
import com.example.sromiksathi.data.repository.AuthHelper
import com.example.sromiksathi.data.repository.BackupRepository
import com.example.sromiksathi.data.repository.LedgerRepository
import com.example.sromiksathi.data.repository.WorkerRepository
import com.example.sromiksathi.data.repository.authStateFlow
import com.example.sromiksathi.ui.auth.AuthScreen
import com.example.sromiksathi.ui.calendar.CalendarScreen
import com.example.sromiksathi.ui.dashboard.DashboardScreen
import com.example.sromiksathi.ui.hisab.HisabHubScreen
import com.example.sromiksathi.ui.hisab.IncomeExpenseScreen
import com.example.sromiksathi.ui.hisab.LoansScreen
import com.example.sromiksathi.ui.hisab.OvertimeScreen
import com.example.sromiksathi.ui.hisab.SalaryCalculatorScreen
import com.example.sromiksathi.ui.hisab.ShopCreditScreen
import com.example.sromiksathi.ui.profile.AppLockGateScreen
import com.example.sromiksathi.ui.profile.AboutScreen
import com.example.sromiksathi.ui.profile.LegalDocumentScreen
import com.example.sromiksathi.ui.profile.ProfileScreen
import com.example.sromiksathi.ui.profile.ProfileSettingsHubScreen
import com.example.sromiksathi.ui.profile.ProfileSettingsCategoryScreen
import com.example.sromiksathi.ui.reports.ReportsScreen
import com.example.sromiksathi.notifications.NotificationCenterScreen
import com.example.sromiksathi.notifications.NotificationHistoryRepository
import com.example.sromiksathi.ui.viewmodel.MainDataBundle
import com.example.sromiksathi.ui.viewmodel.MainViewModel
import com.example.sromiksathi.ui.viewmodel.UiState
import com.example.ui.theme.OvertimeBDTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val HISAB = "hisab"
    const val REPORTS = "reports"
    const val PROFILE = "profile"
    const val ABOUT = "about"
    const val PROFILE_DETAILS = "profile_details"
    const val SETTINGS_CATEGORY = "settings/{section}"
    const val LEGAL_DOCUMENT = "legal/{document}"
    const val OVERTIME = "overtime"
    const val SALARY_CALC = "salary_calc"
    const val SHOP_CREDIT = "shop_credit"
    const val LENT = "lent"
    const val BORROWED = "borrowed"
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val NOTIFICATIONS = "notifications"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun OvertimeBDAppRoot(
    initialFirebaseState: FirebaseInitResult? = null,
    onCheckForUpdates: () -> Unit = {},
    isCheckingForUpdates: Boolean = false
) {
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context.applicationContext) }
    val settings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()

    var firebaseState by remember {
        mutableStateOf(initialFirebaseState ?: FirebaseBootstrap.ensureInitialized(context.applicationContext))
    }

    OvertimeBDTheme(themeMode = settings.themeMode) {
        when (val fbState = firebaseState) {
            is FirebaseInitResult.ConfigurationError -> {
                FirebaseConfigErrorScreen(
                    error = fbState,
                    language = settings.language,
                    onToggleLanguage = {
                        scope.launch {
                            val next = if (settings.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                            settingsRepo.setLanguage(next)
                        }
                    },
                    onRetry = {
                        firebaseState = FirebaseBootstrap.ensureInitialized(context.applicationContext)
                    }
                )
            }

            is FirebaseInitResult.Ready -> {
                val firebaseAuth = remember(fbState) { Firebase.auth }
                val currentUser by remember(firebaseAuth) { firebaseAuth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)

                val user = currentUser
                var guestError by remember { mutableStateOf<String?>(null) }
                // Recreate the anonymous guest session whenever the user signs out.
                // Keying this effect to the auth state prevents the app from remaining
                // on the loading screen after FirebaseAuth.currentUser becomes null.
                LaunchedEffect(firebaseAuth, user?.uid) {
                    if (user == null) {
                        guestError = null
                        AuthHelper.ensureGuestSession(
                            scope = scope,
                            onReady = { guestError = null },
                            onError = { guestError = it }
                        )
                    }
                }
                if (user == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (guestError == null) {
                                CircularProgressIndicator()
                                Text(
                                    text = if (settings.language == AppLanguage.BN) "অ্যাপ প্রস্তুত হচ্ছে..." else "Preparing app...",
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            } else {
                                Text(guestError ?: "", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                                Button(
                                    onClick = {
                                        guestError = null
                                        AuthHelper.ensureGuestSession(scope, { guestError = null }, { guestError = it })
                                    },
                                    modifier = Modifier.padding(top = 12.dp)
                                ) { Text(if (settings.language == AppLanguage.BN) "আবার চেষ্টা করুন" else "Retry") }
                            }
                        }
                    }
                } else {
                    key(user.uid) {
                        AuthenticatedAppScaffold(
                            currentUserId = user.uid,
                            databaseId = fbState.databaseId,
                            onCheckForUpdates = onCheckForUpdates,
                            isCheckingForUpdates = isCheckingForUpdates
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FirebaseConfigErrorScreen(
    error: FirebaseInitResult.ConfigurationError,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onRetry: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("firebase_error_language_toggle")
                ) {
                    Text(if (isBn) "English" else "বাংলা")
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = if (isBn) error.titleBn else error.titleEn,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isBn) error.titleBn else error.titleEn,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isBn) error.messageBn else error.messageEn,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error.diagnosticCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("firebase_retry_button")
                    ) {
                        Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppScaffold(
    currentUserId: String,
    databaseId: String,
    onCheckForUpdates: () -> Unit,
    isCheckingForUpdates: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = "$currentUserId:$databaseId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    currentUserId = currentUserId,
                    workerRepo = WorkerRepository(db),
                    ledgerRepo = LedgerRepository(db),
                    backupRepo = BackupRepository(db),
                    settingsRepo = SettingsRepository(app)
                )
            }
        }
    )

    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val wageStructures by viewModel.wageStructures.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val notificationRepository = remember(context, currentUserId) { NotificationHistoryRepository(context.applicationContext, currentUserId, FirebaseFirestore.getInstance(databaseId)) }
    val notificationItems by notificationRepository.notifications.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(notificationRepository, currentUserId) {
        if (notificationRepository.cloudSyncEnabled) {
            runCatching { notificationRepository.uploadLocalHistory() }
            notificationRepository.observeCloudHistory().collect { cloudItems ->
                notificationRepository.replaceWithCloudSnapshot(cloudItems)
            }
        }
    }

    val strings = StringsProvider.get(settings.language)
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    var otPrefillDate by remember { mutableStateOf<String?>(null) }
    var sessionUnlocked by remember(currentUserId) { mutableStateOf(false) }
    var backgroundedAt by remember(currentUserId) { mutableStateOf<Long?>(null) }
    DisposableEffect(currentUserId, settings.autoLockTimeoutSeconds, settings.appLockPinHash) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && settings.appLockPinHash.isNotBlank()) {
                backgroundedAt = System.currentTimeMillis()
            } else if (event == Lifecycle.Event.ON_START) {
                val stoppedAt = backgroundedAt
                if (stoppedAt != null && settings.appLockPinHash.isNotBlank()) {
                    val timeoutMs = settings.autoLockTimeoutSeconds * 1000L
                    if (timeoutMs == 0L || System.currentTimeMillis() - stoppedAt >= timeoutMs) {
                        sessionUnlocked = false
                    }
                }
                backgroundedAt = null
            }
        }
        ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
        onDispose { ProcessLifecycleOwner.get().lifecycle.removeObserver(observer) }
    }
    var showGoogleSignIn by remember { mutableStateOf(false) }
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val requireGoogleAuth: (() -> Unit) -> Unit = { action ->
        if (Firebase.auth.currentUser?.isAnonymous == true) {
            pendingProtectedAction = action
            showGoogleSignIn = true
        } else action()
    }

    if (settings.appLockPinHash.isNotBlank() && !sessionUnlocked) {
        AppLockGateScreen(
            storedPinHash = settings.appLockPinHash,
            language = settings.language,
            biometricEnabled = settings.biometricUnlockEnabled,
            onBiometricUnlock = { onError ->
                BiometricAuth.authenticate(
                    context = context,
                    title = "Overtime BD",
                    subtitle = "Unlock with fingerprint",
                    onSuccess = { sessionUnlocked = true },
                    onError = onError
                )
            },
            onUnlocked = { sessionUnlocked = true },
            onSignOut = { AuthHelper.signOut(credentialManager, scope) }
        )
        return
    }

    val bottomTabs = listOf(
        BottomNavTab(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavTab(Routes.CALENDAR, strings.navCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
        BottomNavTab(Routes.HISAB, strings.navHisab, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_hisab"),
        BottomNavTab(Routes.REPORTS, strings.navReports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
        BottomNavTab(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val serviceDestinations = listOf(
        Triple(Routes.CALENDAR, if (settings.language == AppLanguage.BN) "ক্যালেন্ডার" else "Calendar", Icons.Filled.CalendarMonth),
        Triple(Routes.HISAB, if (settings.language == AppLanguage.BN) "হিসাব হাব" else "Hisab Hub", Icons.Filled.AccountBalanceWallet),
        Triple(Routes.OVERTIME, if (settings.language == AppLanguage.BN) "ওভারটাইম" else "Overtime", Icons.Filled.AccessTime),
        Triple(Routes.SALARY_CALC, if (settings.language == AppLanguage.BN) "বেতন ক্যালকুলেটর" else "Salary Calculator", Icons.Filled.Calculate),
        Triple(Routes.INCOME, if (settings.language == AppLanguage.BN) "আয় ও ব্যয়" else "Income & Expense", Icons.Filled.Payments),
        Triple(Routes.SHOP_CREDIT, if (settings.language == AppLanguage.BN) "দোকানের বাকি" else "Shop Credit", Icons.Filled.Storefront),
        Triple(Routes.LENT, if (settings.language == AppLanguage.BN) "ধার দিয়েছি" else "Money Lent", Icons.Filled.AccountBalanceWallet),
        Triple(Routes.BORROWED, if (settings.language == AppLanguage.BN) "ধার নিয়েছি" else "Money Borrowed", Icons.Filled.ShoppingCart),
        Triple(Routes.REPORTS, if (settings.language == AppLanguage.BN) "রিপোর্ট" else "Reports", Icons.Filled.Assessment)
    )
    val serviceRoutes = serviceDestinations.map { it.first }
    var servicesExpanded by remember(currentRoute) {
        mutableStateOf(currentRoute in serviceRoutes)
    }
    val serviceIconColors = listOf(
        Color(0xFF8B5CF6), // Calendar - violet
        Color(0xFF0D9488), // Hisab Hub - teal
        Color(0xFFF59E0B), // Overtime - amber
        Color(0xFF6366F1), // Salary Calculator - indigo
        Color(0xFF10B981), // Income & Expense - emerald
        Color(0xFF3B82F6), // Shop Credit - blue
        Color(0xFF14B8A6), // Money Lent - teal
        Color(0xFFF97316), // Money Borrowed - orange
        Color(0xFF64748B)  // Reports - slate
    )
    val dashboardColor = Color(0xFF2563EB)
    val profileColor = Color(0xFFEC4899)
    val settingsColor = Color(0xFF64748B)
    val legalColor = Color(0xFF0EA5E9)

    val navigateFromDrawer: (String) -> Unit = { route ->
        scope.launch {
            drawerState.close()
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Legal WebView pages need edge swipes for reliable scrolling; prevent the
        // global drawer gesture from intercepting touches that begin at the left edge.
        gesturesEnabled = currentRoute != Routes.LEGAL_DOCUMENT && currentRoute != Routes.ABOUT,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp)) {
                        Text("Overtime BD", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            if (settings.language == AppLanguage.BN) "আপনার কাজ ও হিসাব, একসাথে" else "Work and finances, together",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "ড্যাশবোর্ড" else "Dashboard") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(dashboardColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null, tint = dashboardColor, modifier = Modifier.size(20.dp))
                            }
                        },
                        selected = currentRoute == Routes.HOME,
                        onClick = { navigateFromDrawer(Routes.HOME) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "সার্ভিসসমূহ" else "Services") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0D9488).copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                            }
                        },
                        badge = {
                            Icon(
                                imageVector = if (servicesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (servicesExpanded) "Collapse services" else "Expand services",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        selected = currentRoute in serviceRoutes,
                        onClick = { servicesExpanded = !servicesExpanded },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    if (servicesExpanded) {
                        serviceDestinations.forEachIndexed { index, destination ->
                            val iconColor = serviceIconColors[index]
                            NavigationDrawerItem(
                                label = { Text(destination.second) },
                                icon = {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(iconColor.copy(alpha = 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(destination.third, contentDescription = destination.second, tint = iconColor, modifier = Modifier.size(20.dp))
                                    }
                                },
                                selected = currentRoute == destination.first,
                                onClick = { navigateFromDrawer(destination.first) },
                                modifier = Modifier.padding(start = 28.dp, end = 12.dp)
                            )
                        }
                    }

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "প্রোফাইল" else "Profile") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(profileColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = profileColor, modifier = Modifier.size(20.dp))
                            }
                        },
                        selected = currentRoute == Routes.PROFILE_DETAILS,
                        onClick = { navigateFromDrawer(Routes.PROFILE_DETAILS) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "সেটিংস" else "Settings") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(settingsColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, tint = settingsColor, modifier = Modifier.size(20.dp))
                            }
                        },
                        selected = currentRoute == Routes.PROFILE || currentRoute?.startsWith("settings/") == true,
                        onClick = { navigateFromDrawer(Routes.PROFILE) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "গোপনীয়তা নীতি" else "Privacy Policy") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(legalColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = legalColor, modifier = Modifier.size(20.dp))
                            }
                        },
                        selected = currentRoute == Routes.LEGAL_DOCUMENT,
                        onClick = { navigateFromDrawer("legal/privacy") },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(if (settings.language == AppLanguage.BN) "অ্যাপ সম্পর্কে" else "About") },
                        icon = {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(legalColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = legalColor, modifier = Modifier.size(20.dp))
                            }
                        },
                        selected = currentRoute == Routes.ABOUT,
                        onClick = { navigateFromDrawer(Routes.ABOUT) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showBottomBar) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            if (settings.language == AppLanguage.BN) "Overtime BD" else "Overtime BD",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.testTag("open_navigation_drawer")) {
                            Icon(Icons.Filled.Menu, contentDescription = if (settings.language == AppLanguage.BN) "মেনু খুলুন" else "Open menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true } }, modifier = Modifier.testTag("dashboard_notifications_button")) {
                            Box {
                                Icon(Icons.Filled.Notifications, contentDescription = if (settings.language == AppLanguage.BN) "নোটিফিকেশন" else "Notifications")
                                val unreadCount = notificationItems.count { !it.isRead }
                                if (unreadCount > 0) {
                                    Surface(color = MaterialTheme.colorScheme.error, shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopEnd).size(17.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = if (unreadCount > 9) "9+" else unreadCount.toString(), color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    viewModel.setThemeMode(if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
                                }
                            },
                            modifier = Modifier.testTag("dashboard_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (settings.themeMode == ThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (settings.themeMode == ThemeMode.DARK) "Switch to light mode" else "Switch to dark mode"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            when (val state = dataState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Text(strings.loading, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Button(onClick = { AuthHelper.signOut(credentialManager, scope) }, modifier = Modifier.padding(top = 16.dp)) {
                                Text(strings.signOut)
                            }
                        }
                    }
                }

                is UiState.Success<MainDataBundle> -> {
                    val bundle = state.data
                    val summary = remember(bundle, selectedMonthKey) {
                        viewModel.computeDashboardSummary(bundle, selectedMonthKey)
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                bundle = bundle,
                                summary = summary,
                                strings = strings,
                                language = settings.language,
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSetupProfile = { navController.navigate(Routes.PROFILE) },
                                onOpenOvertime = { otPrefillDate = null; navController.navigate(Routes.OVERTIME) },
                                onOpenShopCredit = { navController.navigate(Routes.SHOP_CREDIT) },
                                onOpenLent = { navController.navigate(Routes.LENT) },
                                onOpenBorrowed = { navController.navigate(Routes.BORROWED) },
                                onOpenExpenses = { navController.navigate(Routes.EXPENSE) },
                                onOpenIncome = { navController.navigate(Routes.INCOME) },
                                onOpenSalaryCalculator = { navController.navigate(Routes.SALARY_CALC) },
                                isGuest = Firebase.auth.currentUser?.isAnonymous == true,
                                onSignIn = {
                                    pendingProtectedAction = null
                                    showGoogleSignIn = true
                                }
                            )
                        }

                        composable(Routes.CALENDAR) {
                            CalendarScreen(
                                monthKey = selectedMonthKey,
                                attendanceRecords = bundle.attendanceRecords,
                                overtimeRecords = bundle.overtimeRecords,
                                strings = strings,
                                language = settings.language,
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveAttendance = { date, status, notes -> requireGoogleAuth { viewModel.saveAttendance(date, status, notes) } },
                                onOpenOvertimeForDate = { date ->
                                    otPrefillDate = date
                                    navController.navigate(Routes.OVERTIME)
                                }
                            )
                        }

                        composable(Routes.HISAB) {
                            HisabHubScreen(
                                summary = summary,
                                strings = strings,
                                language = settings.language,
                                onOpenOvertime = { otPrefillDate = null; navController.navigate(Routes.OVERTIME) },
                                onOpenSalaryCalculator = { navController.navigate(Routes.SALARY_CALC) },
                                onOpenShopCredit = { navController.navigate(Routes.SHOP_CREDIT) },
                                onOpenLent = { navController.navigate(Routes.LENT) },
                                onOpenBorrowed = { navController.navigate(Routes.BORROWED) },
                                onOpenIncome = { navController.navigate(Routes.INCOME) },
                                onOpenExpenses = { navController.navigate(Routes.EXPENSE) }
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                bundle = bundle,
                                summary = summary,
                                strings = strings,
                                language = settings.language,
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onGeneratePdf = { type, onReady ->
                                    viewModel.generatePdf(context, type, bundle, onReady)
                                },
                                onExportBackup = { onReady ->
                                    viewModel.exportBackupJson(context, onReady)
                                },
                                onImportBackup = { jsonText ->
                                    requireGoogleAuth { viewModel.importBackupJson(jsonText) }
                                },
                                onMessage = { viewModel.postMessage(it) }
                            )
                        }

                        composable(Routes.NOTIFICATIONS) {
                            NotificationCenterScreen(
                                notifications = notificationItems,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onOpen = { item ->
                                    scope.launch { notificationRepository.markRead(item.id) }
                                    val destination = when (item.kind) {
                                        "DAILY_OT" -> Routes.OVERTIME
                                        "SALARY" -> Routes.SALARY_CALC
                                        "DUES" -> Routes.HISAB
                                        else -> Routes.HOME
                                    }
                                    navController.navigate(destination) { launchSingleTop = true }
                                },
                                onMarkAllRead = { scope.launch { notificationRepository.markAllRead() } },
                                onMarkRead = { id -> scope.launch { notificationRepository.markRead(id) } },
                                onDelete = { id -> scope.launch { notificationRepository.delete(id) } },
                                onClearRead = { scope.launch { notificationRepository.clearRead() } }
                            )
                        }

                        composable(Routes.ABOUT) {
                            AboutScreen(
                                language = settings.language,
                                isCheckingForUpdates = isCheckingForUpdates,
                                onCheckForUpdates = onCheckForUpdates,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileSettingsHubScreen(
                                language = settings.language,
                                profile = bundle.profile,
                                onOpenProfile = { navController.navigate(Routes.PROFILE_DETAILS) },
                                onOpenSection = { section -> navController.navigate("settings/$section") }
                            )
                        }

                        composable(Routes.SETTINGS_CATEGORY) { entry ->
                            val section = entry.arguments?.getString("section").orEmpty()
                            ProfileSettingsCategoryScreen(
                                section = section,
                                settings = settings,
                                profile = bundle.profile,
                                attendanceRecords = bundle.attendanceRecords,
                                salaryRecords = bundle.salaryRecords,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetTheme = { viewModel.setThemeMode(it) },
                                onSetFontSize = { viewModel.setFontSizePreference(it) },
                                onSetFinancialPreferences = { day, month -> viewModel.setFinancialPreferences(day, month) },
                                onSetNotificationDelivery = { sound, vibration -> viewModel.setNotificationDeliveryPreferences(sound, vibration) },
                                onUpdateReminders = { d, salary, shop, loan, lock ->
                                    viewModel.updateReminderSettings(d, salary, shop, loan, lock)
                                },
                                onSaveEmergencyContact = { name, relation, phone -> viewModel.saveEmergencyContact(name, relation, phone) },
                                onSetAppLockPin = { pin ->
                                    sessionUnlocked = true
                                    viewModel.setAppLockPin(pin)
                                    if (pin.isBlank()) viewModel.setBiometricUnlockEnabled(false)
                                    viewModel.recordAccountActivity(if (pin.isBlank()) "App lock disabled" else "App lock PIN updated")
                                },
                                onSetBiometric = { enabled ->
                                    if (!enabled) viewModel.setBiometricUnlockEnabled(false)
                                    else BiometricAuth.authenticate(
                                        context = context,
                                        title = "Overtime BD",
                                        subtitle = "Confirm to enable biometric unlock",
                                        onSuccess = {
                                            viewModel.setBiometricUnlockEnabled(true)
                                            viewModel.recordAccountActivity("Biometric unlock enabled")
                                        },
                                        onError = { viewModel.postMessage(it) }
                                    )
                                },
                                onSetAutoLock = { viewModel.setAutoLockTimeout(it) },
                                onOpenBackup = { navController.navigate(Routes.REPORTS) },
                                onOpenHistory = { navController.navigate(Routes.CALENDAR) },
                                onOpenLegalDocument = { document ->
                                    if (document == "about") navController.navigate(Routes.ABOUT)
                                    else navController.navigate("legal/$document")
                                },
                                onEditProfile = { navController.navigate(Routes.PROFILE_DETAILS) },
                                onShowMessage = { viewModel.postMessage(it) },
                                onSignOut = { AuthHelper.signOut(credentialManager, scope) },
                                onDeleteAccount = {
                                    requireGoogleAuth {
                                        viewModel.deleteAccount {
                                            scope.launch { AuthHelper.clearCredentialStateOnly(credentialManager) }
                                        }
                                    }
                                }
                            )
                        }

                        composable(Routes.LEGAL_DOCUMENT) { entry ->
                            val document = entry.arguments?.getString("document").orEmpty()
                            LegalDocumentScreen(
                                document = document,
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PROFILE_DETAILS) {
                            ProfileScreen(
                                overtimeRecords = bundle.overtimeRecords,
                                attendanceRecords = bundle.attendanceRecords,
                                profile = bundle.profile,
                                profileExistsInDb = summary.profileExistsInDb,
                                wageStructures = wageStructures,
                                settings = settings,
                                strings = strings,
                                onSaveProfile = { p, exists -> requireGoogleAuth { viewModel.saveProfile(p, exists) } },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onUpdateReminders = { d, s, sh, l, lock ->
                                    requireGoogleAuth { viewModel.updateReminderSettings(d, s, sh, l, lock) }
                                },
                                onSetAppLockPin = { pin ->
                                    sessionUnlocked = true
                                    viewModel.setAppLockPin(pin)
                                    if (pin.isBlank()) viewModel.setBiometricUnlockEnabled(false)
                                    viewModel.recordAccountActivity(if (pin.isBlank()) "App lock disabled" else "App lock PIN updated")
                                },
                                onSetBiometricUnlock = { enabled ->
                                    if (!enabled) viewModel.setBiometricUnlockEnabled(false)
                                    else BiometricAuth.authenticate(
                                        context = context,
                                        title = "Overtime BD",
                                        subtitle = "Confirm to enable biometric unlock",
                                        onSuccess = {
                                            viewModel.setBiometricUnlockEnabled(true)
                                            viewModel.recordAccountActivity("Biometric unlock enabled")
                                        },
                                        onError = { viewModel.postMessage(it) }
                                    )
                                },
                                onSetAutoLockTimeout = { viewModel.setAutoLockTimeout(it) },
                                onSetFontSize = { viewModel.setFontSizePreference(it) },
                                onSetFinancialPreferences = { salaryDay, monthStart ->
                                    viewModel.setFinancialPreferences(salaryDay, monthStart)
                                },
                                onSetNotificationDelivery = { sound, vibration ->
                                    viewModel.setNotificationDeliveryPreferences(sound, vibration)
                                },
                                onSaveEmergencyContact = { name, relation, phone ->
                                    viewModel.saveEmergencyContact(name, relation, phone)
                                },
                                onOpenOvertime = {
                                    otPrefillDate = null
                                    navController.navigate(Routes.OVERTIME)
                                },
                                onOpenBackupExport = {
                                    navController.navigate(Routes.REPORTS) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onShowMessage = { viewModel.postMessage(it) },
                                onSignOut = { AuthHelper.signOut(credentialManager, scope) },
                                onDeleteAccount = {
                                    requireGoogleAuth {
                                        viewModel.deleteAccount {
                                            scope.launch { AuthHelper.clearCredentialStateOnly(credentialManager) }
                                        }
                                    }
                                },
                                showSettingsSections = false
                            )
                        }

                        composable(Routes.OVERTIME) {
                            OvertimeScreen(
                                initialDate = otPrefillDate,
                                monthKey = selectedMonthKey,
                                profile = bundle.profile,
                                overtimeRecords = bundle.overtimeRecords,
                                overtimeLockedDates = bundle.overtimeLockedDates,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveOvertime = { id, date, hrs, mins, notes ->
                                    requireGoogleAuth { viewModel.saveOvertime(id, date, hrs, mins, bundle.profile, notes) }
                                },
                                onDeleteOvertime = { id -> requireGoogleAuth { viewModel.deleteOvertime(id) } }
                            )
                        }

                        composable(Routes.SALARY_CALC) {
                            SalaryCalculatorScreen(
                                monthKey = selectedMonthKey,
                                profile = bundle.profile,
                                monthOtMinutes = summary.monthOtMinutes,
                                monthOtEarnings = summary.monthOtEarnings,
                                salaryRecords = bundle.salaryRecords,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveSalaryRecord = { record -> requireGoogleAuth { viewModel.saveSalaryRecord(record) } }
                            )
                        }

                        composable(Routes.SHOP_CREDIT) {
                            ShopCreditScreen(
                                shops = bundle.shops,
                                transactions = bundle.shopTransactions,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onCreateShop = { n, k, ph, a, o -> requireGoogleAuth { viewModel.createShop(n, k, ph, a, o) } },
                                onRecordPurchase = { shop, dt, prod, qty, up, tot, paid, notes ->
                                    requireGoogleAuth { viewModel.recordShopPurchase(shop, dt, prod, qty, up, tot, paid, notes) }
                                },
                                onRecordPayment = { shop, dt, paid, notes ->
                                    requireGoogleAuth { viewModel.recordShopPayment(shop, dt, paid, notes) }
                                },
                                onUpdateShop = { shop, n, k, ph, a ->
                                    requireGoogleAuth { viewModel.updateShop(shop, n, k, ph, a) }
                                },
                                onDeleteShop = { id -> requireGoogleAuth { viewModel.deleteShop(id) } },
                                onDeleteTransaction = { tx -> requireGoogleAuth { viewModel.deleteShopTransaction(tx) } }
                            )
                        }

                        composable(Routes.LENT) {
                            LoansScreen(
                                loanType = LoanType.LENT,
                                loans = bundle.loans,
                                loanTransactions = bundle.loanTransactions,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onCreateLoan = { per, ph, pr, intr, dt, ret, n ->
                                    requireGoogleAuth { viewModel.createLoan(LoanType.LENT, per, ph, pr, intr, dt, ret, n) }
                                },
                                onRecordRepayment = { loan, amt, dt, n ->
                                    requireGoogleAuth { viewModel.recordLoanRepayment(loan, amt, dt, n) }
                                },
                                onDeleteLoan = { id -> requireGoogleAuth { viewModel.deleteLoan(id) } }
                            )
                        }

                        composable(Routes.BORROWED) {
                            LoansScreen(
                                loanType = LoanType.BORROWED,
                                loans = bundle.loans,
                                loanTransactions = bundle.loanTransactions,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onCreateLoan = { per, ph, pr, intr, dt, ret, n ->
                                    requireGoogleAuth { viewModel.createLoan(LoanType.BORROWED, per, ph, pr, intr, dt, ret, n) }
                                },
                                onRecordRepayment = { loan, amt, dt, n ->
                                    requireGoogleAuth { viewModel.recordLoanRepayment(loan, amt, dt, n) }
                                },
                                onDeleteLoan = { id -> requireGoogleAuth { viewModel.deleteLoan(id) } }
                            )
                        }

                        composable(Routes.INCOME) {
                            IncomeExpenseScreen(
                                initialTab = 0,
                                monthKey = selectedMonthKey,
                                incomes = bundle.incomes,
                                expenses = bundle.expenses,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveIncome = { id, cat, t, amt, dt, n -> requireGoogleAuth { viewModel.saveIncome(id, cat, t, amt, dt, n) } },
                                onDeleteIncome = { id -> requireGoogleAuth { viewModel.deleteIncome(id) } },
                                onSaveExpense = { id, cat, t, amt, dt, n -> requireGoogleAuth { viewModel.saveExpense(id, cat, t, amt, dt, n) } },
                                onDeleteExpense = { id -> requireGoogleAuth { viewModel.deleteExpense(id) } }
                            )
                        }

                        composable(Routes.EXPENSE) {
                            IncomeExpenseScreen(
                                initialTab = 1,
                                monthKey = selectedMonthKey,
                                incomes = bundle.incomes,
                                expenses = bundle.expenses,
                                strings = strings,
                                language = settings.language,
                                onBack = { navController.popBackStack() },
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSaveIncome = { id, cat, t, amt, dt, n -> requireGoogleAuth { viewModel.saveIncome(id, cat, t, amt, dt, n) } },
                                onDeleteIncome = { id -> requireGoogleAuth { viewModel.deleteIncome(id) } },
                                onSaveExpense = { id, cat, t, amt, dt, n -> requireGoogleAuth { viewModel.saveExpense(id, cat, t, amt, dt, n) } },
                                onDeleteExpense = { id -> requireGoogleAuth { viewModel.deleteExpense(id) } }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoogleSignIn) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {
                showGoogleSignIn = false
                pendingProtectedAction = null
            },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            AuthScreen(
                language = settings.language,
                onToggleLanguage = {
                    scope.launch {
                        val next = if (settings.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                        viewModel.setLanguage(next)
                    }
                },
                autoSignInEnabled = false,
                onCancel = {
                    showGoogleSignIn = false
                    pendingProtectedAction = null
                },
                onAuthSuccess = {
                    showGoogleSignIn = false
                    val action = pendingProtectedAction
                    pendingProtectedAction = null
                    action?.invoke()
                }
            )
        }
    }
    }
}
