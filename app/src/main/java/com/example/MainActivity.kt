package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.FirebaseConfigStatus
import com.example.data.FirebaseService
import com.example.data.LanguagePreferences
import com.example.data.LocalAppLanguage
import com.example.data.LocalNotificationHelper
import com.example.data.LocalizedCopy
import com.example.data.SearchNavigationTarget
import com.example.data.ThemePreference
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AnrivonSplashScreen
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.FloatingWhatsAppButton
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.SaasListLoadingSkeleton
import com.example.ui.components.openExternalSocialUrl
import com.example.ui.components.saasInteractive
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminSubTab
import com.example.ui.screens.AiChatbotScreen
import com.example.ui.screens.ClientPortalScreen
import com.example.ui.screens.EngageSubTab
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PortalSubTab
import com.example.ui.screens.PricingAndEngageScreen
import com.example.ui.screens.SolutionsScreen
import com.example.ui.screens.SolutionsSubTab
import com.example.ui.theme.AnrivonTheme
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanDeep
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusRose
import com.example.viewmodel.AiChatViewModel
import com.example.viewmodel.AnrivonViewModel
import com.example.viewmodel.WhatsAppAutomationViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check FIRST (before Firebase/AI calls or setContent)
        configureAppCheck(this, intent)
        FirebaseService.initialize(applicationContext)
        LocalNotificationHelper.ensureChannel(applicationContext)
        enableEdgeToEdge()
        setContent {
            var themePreference by remember {
                mutableStateOf(ThemePreferences.load(applicationContext))
            }
            var appLanguage by remember {
                mutableStateOf(LanguagePreferences.load(applicationContext))
            }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themePreference) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> systemDark
            }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
                AnrivonTheme(darkTheme = darkTheme) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnrivonRootApp(
                            themePreference = themePreference,
                            isDarkTheme = darkTheme,
                            appLanguage = appLanguage,
                            onChangeTheme = { next ->
                                themePreference = next
                                ThemePreferences.save(applicationContext, next)
                            },
                            onChangeLanguage = { next ->
                                appLanguage = next
                                LanguagePreferences.save(applicationContext, next)
                            }
                        )
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 420))
                        ) {
                            AnrivonSplashScreen(
                                onFinished = { showSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagName: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SOLUTIONS("Services", Icons.Filled.Apps, Icons.Outlined.Apps, "nav_solutions"),
    PRICING("Pricing ₹", Icons.Filled.CurrencyRupee, Icons.Outlined.CurrencyRupee, "nav_pricing"),
    AI_CHAT("AI Chat", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_chat"),
    PORTAL("Portal", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_portal"),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin");

    fun localizedLabel(strings: LocalizedCopy): String = when (this) {
        HOME -> strings.navHome
        SOLUTIONS -> strings.navServices
        PRICING -> strings.navPricing
        AI_CHAT -> strings.navAiChat
        PORTAL -> strings.navPortal
        ADMIN -> strings.navAdmin
    }
}

@Composable
private fun AnrivonRootApp(
    themePreference: ThemePreference,
    isDarkTheme: Boolean,
    appLanguage: AppLanguage,
    onChangeTheme: (ThemePreference) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val configStatus by FirebaseService.status.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        FirebaseService.initialize(context)
    }

    when (val status = configStatus) {
        is FirebaseConfigStatus.Error -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BackendErrorCard(
                        title = "Firebase Configuration Error",
                        message = status.message,
                        modifier = Modifier.widthIn(max = 520.dp)
                    )
                }
            }
        }

        FirebaseConfigStatus.Uninitialized -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SaasListLoadingSkeleton(
                        count = 3,
                        modifier = Modifier.widthIn(max = 520.dp)
                    )
                }
            }
        }

        is FirebaseConfigStatus.Ready -> {
            val currentUser by remember { FirebaseService.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = FirebaseService.auth.currentUser)

            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = {})
            } else {
                key(user.uid) {
                    AnrivonAuthenticatedShell(
                        user = user,
                        themePreference = themePreference,
                        isDarkTheme = isDarkTheme,
                        appLanguage = appLanguage,
                        onChangeTheme = onChangeTheme,
                        onChangeLanguage = onChangeLanguage
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnrivonAuthenticatedShell(
    user: FirebaseUser,
    themePreference: ThemePreference,
    isDarkTheme: Boolean,
    appLanguage: AppLanguage,
    onChangeTheme: (ThemePreference) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit
) {
    val strings = AppStrings.current()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: AnrivonViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AnrivonViewModel(
                    repository = FirebaseService.createRepository(app),
                    extRepository = FirebaseService.createExtendedRepository(app),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val aiChatViewModel: AiChatViewModel = viewModel(key = "ai_${user.uid}")

    val whatsAppViewModel: WhatsAppAutomationViewModel = viewModel(
        key = "wa_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                WhatsAppAutomationViewModel(
                    repository = FirebaseService.createWhatsAppRepository(app)
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val pricingPlansState by viewModel.pricingPlansState.collectAsStateWithLifecycle()
    val quotationsState by viewModel.quotationsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val deletionRequestsState by viewModel.deletionRequestsState.collectAsStateWithLifecycle()
    val siteContent by viewModel.siteContentState.collectAsStateWithLifecycle()
    val demoRequestsState by viewModel.demoRequestsState.collectAsStateWithLifecycle()
    val leadsState by viewModel.leadsState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val supportTicketsState by viewModel.supportTicketsState.collectAsStateWithLifecycle()
    val allClientsState by viewModel.allClientsState.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsState.collectAsStateWithLifecycle()
    val socialMediaConfig by viewModel.socialMediaState.collectAsStateWithLifecycle()
    val confirmedDemoRecords by viewModel.demoAuditRecords.collectAsStateWithLifecycle()

    val aiMessages by aiChatViewModel.messages.collectAsStateWithLifecycle()
    val aiStatus by aiChatViewModel.status.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var solutionsSubTab by rememberSaveable { mutableStateOf(SolutionsSubTab.SERVICES) }
    var engageSubTab by rememberSaveable { mutableStateOf(EngageSubTab.PRICING) }
    var portalSubTab by rememberSaveable { mutableStateOf(PortalSubTab.SOFTWARE) }
    var requestedAdminSubTab by remember { mutableStateOf<AdminSubTab?>(null) }
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var preselectedDemoProduct by rememberSaveable { mutableStateOf<String?>(null) }
    var preselectedInquirySubject by rememberSaveable { mutableStateOf<String?>(null) }
    var preselectedQuoteServices by remember { mutableStateOf<List<String>>(emptyList()) }
    var preselectedQuoteNotes by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = currentTab != MainNavTab.HOME) {
        currentTab = MainNavTab.HOME
    }

    val navItems = remember(isAdmin) {
        if (isAdmin) {
            listOf(MainNavTab.HOME, MainNavTab.SOLUTIONS, MainNavTab.PRICING, MainNavTab.PORTAL, MainNavTab.ADMIN)
        } else {
            listOf(MainNavTab.HOME, MainNavTab.SOLUTIONS, MainNavTab.PRICING, MainNavTab.AI_CHAT, MainNavTab.PORTAL)
        }
    }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val pricingPlans = (pricingPlansState as? UiState.Success)?.data.orEmpty()
    val quotations = (quotationsState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val activityLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()
    val deletionRequests = (deletionRequestsState as? UiState.Success)?.data.orEmpty()
    val demoRequests = (demoRequestsState as? UiState.Success)?.data.orEmpty()
    val leads = (leadsState as? UiState.Success)?.data.orEmpty()
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val tickets = (supportTicketsState as? UiState.Success)?.data.orEmpty()
    val clients = (allClientsState as? UiState.Success)?.data.orEmpty()
    val userProfile = (userProfileState as? UiState.Success)?.data

    // Gate admin-only WhatsApp Firestore snapshot listeners strictly on verified admin role
    LaunchedEffect(isAdmin) {
        whatsAppViewModel.setAdminAuthorized(isAdmin)
    }

    // Ground WhatsApp Gemini AI replies in live Firestore INR pricing plans, products & contact config
    LaunchedEffect(pricingPlans, products, socialMediaConfig) {
        whatsAppViewModel.syncCompanyCatalog(
            plans = pricingPlans,
            products = products,
            social = socialMediaConfig
        )
    }

    // Trigger local Android system notification when a genuinely new unread notification arrives mid-session
    var seenNotificationIds by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(notifications) {
        val currentIds = notifications.map { it.id }.toSet()
        val previous = seenNotificationIds
        if (previous != null) {
            notifications
                .filter { !it.read && it.id.isNotBlank() && it.id !in previous }
                .take(2)
                .forEach { fresh ->
                    LocalNotificationHelper.showAlertIfPermitted(
                        context = context,
                        notificationId = fresh.id.hashCode(),
                        title = fresh.title,
                        body = fresh.body
                    )
                }
        }
        if (notificationsState is UiState.Success) {
            seenNotificationIds = currentIds
        }
    }

    // Keep AI Assistant grounded in live Firestore INR plans, products, contact settings, and selected language
    LaunchedEffect(pricingPlans, products, socialMediaConfig, appLanguage) {
        aiChatViewModel.syncCompanyContext(
            plans = pricingPlans,
            products = products,
            social = socialMediaConfig,
            language = appLanguage
        )
    }

    val productsError = (productsState as? UiState.Error)?.message
    val pricingError = (pricingPlansState as? UiState.Error)?.message
    val portalError = listOf(
        projectsState,
        quotationsState,
        subscriptionsState,
        invoicesState,
        notificationsState,
        supportTicketsState,
        demoRequestsState,
        leadsState
    ).firstNotNullOfOrNull { (it as? UiState.Error)?.message }

    val jumpToDemo: (String?) -> Unit = { productName ->
        preselectedDemoProduct = productName
        engageSubTab = EngageSubTab.DEMO
        currentTab = MainNavTab.PRICING
    }

    val jumpToContact: (String?) -> Unit = { subject ->
        preselectedInquirySubject = subject
        engageSubTab = EngageSubTab.CONTACT
        currentTab = MainNavTab.PRICING
    }

    val jumpToQuotation: (List<String>, String?) -> Unit = { services, notes ->
        if (services.isNotEmpty()) preselectedQuoteServices = services
        if (!notes.isNullOrBlank()) preselectedQuoteNotes = notes
        engageSubTab = EngageSubTab.QUOTATION
        currentTab = MainNavTab.PRICING
    }

    val openExternalUrl: (String) -> Unit = { url ->
        openExternalSocialUrl(context, url) { err ->
            scope.launch { snackbarHostState.showSnackbar(err) }
        }
    }

    val showFeedback: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val handleSignOut: () -> Unit = {
        showAccountMenu = false
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    val resolvedDisplayName = userProfile?.fullName?.ifBlank { user.displayName.orEmpty() }
        ?: user.displayName.orEmpty()
    val accountInitial = resolvedDisplayName.ifBlank { user.email.orEmpty() }
        .trim()
        .firstOrNull()
        ?.uppercaseChar()
        ?.toString()
        ?: "U"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useDesktopSidebar = maxWidth >= 1040.dp
        val useTabletRail = maxWidth in 700.dp..1039.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab != MainNavTab.ADMIN && currentTab != MainNavTab.AI_CHAT) {
                    FloatingWhatsAppButton(
                        socialConfig = socialMediaConfig,
                        onLaunchUrl = openExternalUrl
                    )
                }
            },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(SaasGradients.brandTri)
                                        .padding(1.8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                                        contentDescription = stringResource(R.string.cd_brand_logo),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(9.5.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.brand_wordmark),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.brandTagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDarkTheme) SaasCyan else SaasCyanDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("topbar_global_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = strings.globalSearchTitle,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    portalSubTab = PortalSubTab.NOTIFICATIONS
                                    currentTab = MainNavTab.PORTAL
                                },
                                modifier = Modifier.testTag("topbar_notifications_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotificationsCount > 0) {
                                            Badge(containerColor = StatusRose, contentColor = Color.White) {
                                                Text(
                                                    text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Open Notifications Center",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onChangeTheme(
                                        if (isDarkTheme) ThemePreference.LIGHT else ThemePreference.DARK
                                    )
                                },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                    tint = if (isDarkTheme) SaasCyan else SaasPurple
                                )
                            }
                            IconButton(
                                onClick = { currentTab = MainNavTab.AI_CHAT },
                                modifier = Modifier.testTag("topbar_ai_chat_btn")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (currentTab == MainNavTab.AI_CHAT) {
                                                SaasGradients.primaryButton
                                            } else {
                                                SaasGradients.softSurfaceTint
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Open AI Sales & Support Assistant",
                                        tint = if (currentTab == MainNavTab.AI_CHAT) Color.White else SaasRoyalBlue,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (isAdmin) {
                                            Modifier.background(SaasGradients.primaryButton)
                                        } else {
                                            Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                                        }
                                    )
                                    .clickable {
                                        val next = appLanguage.toggle()
                                        onChangeLanguage(next)
                                        showFeedback("Language: ${next.nativeName}")
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .testTag("topbar_language_toggle")
                            ) {
                                Text(
                                    text = appLanguage.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(modifier = Modifier.padding(end = 4.dp)) {
                                val accountMenuCd = stringResource(R.string.cd_account_menu)
                                IconButton(
                                    onClick = { showAccountMenu = true },
                                    modifier = Modifier
                                        .semantics { contentDescription = accountMenuCd }
                                        .testTag("topbar_account_menu_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(SaasGradients.brandTri)
                                    ) {
                                        Text(
                                            text = accountInitial,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showAccountMenu,
                                    onDismissRequest = { showAccountMenu = false }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = resolvedDisplayName.ifBlank { "Google Account" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = user.email.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    DropdownMenuItem(
                                        text = { Text("Profile & Settings") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            portalSubTab = PortalSubTab.PROFILE
                                            currentTab = MainNavTab.PORTAL
                                        },
                                        modifier = Modifier.testTag("topbar_profile_item")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.sign_out),
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = handleSignOut,
                                        modifier = Modifier.testTag("topbar_sign_out_item")
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            },
            bottomBar = {
                if (!useDesktopSidebar && !useTabletRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { tab ->
                                val selected = currentTab == tab
                                val tabLabel = tab.localizedLabel(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SaasRoyalBlue,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTagName)
                                )
                            }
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
                if (useDesktopSidebar) {
                    DesktopSaasSidebar(
                        navItems = navItems,
                        currentTab = currentTab,
                        isAdmin = isAdmin,
                        unreadNotificationsCount = unreadNotificationsCount,
                        userName = userProfile?.fullName?.ifBlank { user.displayName.orEmpty() }
                            ?: user.displayName.orEmpty(),
                        userEmail = user.email.orEmpty(),
                        strings = strings,
                        onSelectTab = { currentTab = it },
                        onOpenGlobalSearch = { showGlobalSearch = true },
                        onOpenAiChat = { currentTab = MainNavTab.AI_CHAT },
                        onSignOut = handleSignOut
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                } else if (useTabletRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navItems.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.localizedLabel(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SaasRoyalBlue,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.testTagName)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1040.dp)
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                    slideInVertically(animationSpec = tween(220)) { it / 28 }) togetherWith
                                    fadeOut(animationSpec = tween(150))
                            },
                            label = "mainPageTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                MainNavTab.HOME -> HomeScreen(
                                    userName = userProfile?.fullName?.ifBlank { user.displayName.orEmpty() }
                                        ?: user.displayName.orEmpty(),
                                    isAdmin = isAdmin,
                                    products = products,
                                    pricingPlans = pricingPlans,
                                    productsLoading = productsState is UiState.Loading,
                                    productsError = productsError,
                                    socialConfig = socialMediaConfig,
                                    siteContent = siteContent,
                                    projectsCount = projects.size,
                                    quotationsCount = quotations.size,
                                    activeSubscriptionsCount = subscriptions.count { it.status == "ACTIVE" || it.status == "TRIAL" },
                                    openTicketsCount = tickets.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
                                    demoRequestsCount = demoRequests.size,
                                    onNavigateProducts = {
                                        solutionsSubTab = SolutionsSubTab.PRODUCTS
                                        currentTab = MainNavTab.SOLUTIONS
                                    },
                                    onNavigateServices = {
                                        solutionsSubTab = SolutionsSubTab.SERVICES
                                        currentTab = MainNavTab.SOLUTIONS
                                    },
                                    onNavigatePortfolio = {
                                        solutionsSubTab = SolutionsSubTab.PORTFOLIO
                                        currentTab = MainNavTab.SOLUTIONS
                                    },
                                    onNavigateAbout = {
                                        solutionsSubTab = SolutionsSubTab.ABOUT
                                        currentTab = MainNavTab.SOLUTIONS
                                    },
                                    onNavigatePricing = {
                                        engageSubTab = EngageSubTab.PRICING
                                        currentTab = MainNavTab.PRICING
                                    },
                                    onNavigateGetQuote = { jumpToQuotation(emptyList(), null) },
                                    onNavigateAiChat = { currentTab = MainNavTab.AI_CHAT },
                                    onNavigateRequestDemo = jumpToDemo,
                                    onNavigateContact = { jumpToContact(null) },
                                    onNavigateClientPortal = {
                                        portalSubTab = PortalSubTab.SOFTWARE
                                        currentTab = MainNavTab.PORTAL
                                    },
                                    onNavigateSupport = {
                                        portalSubTab = PortalSubTab.SUPPORT
                                        currentTab = MainNavTab.PORTAL
                                    },
                                    onNavigateAdmin = {
                                        if (isAdmin) currentTab = MainNavTab.ADMIN
                                    },
                                    onOpenGlobalSearch = { showGlobalSearch = true },
                                    onOpenExternalUrl = openExternalUrl
                                )

                                MainNavTab.SOLUTIONS -> SolutionsScreen(
                                    selectedSubTab = solutionsSubTab,
                                    onSelectSubTab = { solutionsSubTab = it },
                                    products = products,
                                    productsLoading = productsState is UiState.Loading,
                                    productsError = productsError,
                                    socialConfig = socialMediaConfig,
                                    onRequestDemoForProduct = { pName -> jumpToDemo(pName) },
                                    onRequestQuoteForService = { svc -> jumpToQuotation(listOf(svc), null) },
                                    onInquireService = { svc -> jumpToContact("Service Inquiry: $svc") },
                                    onNavigatePricing = {
                                        engageSubTab = EngageSubTab.PRICING
                                        currentTab = MainNavTab.PRICING
                                    },
                                    onOpenExternalUrl = openExternalUrl,
                                    onFeedback = showFeedback
                                )

                                MainNavTab.PRICING -> PricingAndEngageScreen(
                                    selectedSubTab = engageSubTab,
                                    onSelectSubTab = { engageSubTab = it },
                                    preselectedProduct = preselectedDemoProduct,
                                    preselectedInquirySubject = preselectedInquirySubject,
                                    preselectedQuoteServices = preselectedQuoteServices,
                                    preselectedQuoteNotes = preselectedQuoteNotes,
                                    pricingPlans = pricingPlans,
                                    pricingLoading = pricingPlansState is UiState.Loading,
                                    pricingError = pricingError,
                                    products = products,
                                    socialConfig = socialMediaConfig,
                                    userProfile = userProfile,
                                    fallbackName = user.displayName.orEmpty(),
                                    fallbackEmail = user.email.orEmpty(),
                                    isBusy = isBusy,
                                    onSubmitQuotation = viewModel::submitQuotationRequest,
                                    onSubmitDemo = viewModel::submitDemoRequest,
                                    onSubmitLead = viewModel::submitContactLead,
                                    onSelectPackageForQuote = { pkgName ->
                                        preselectedQuoteServices = listOf(pkgName)
                                    },
                                    onOpenAiAssistant = { currentTab = MainNavTab.AI_CHAT },
                                    onOpenExternalUrl = openExternalUrl
                                )

                                MainNavTab.AI_CHAT -> AiChatbotScreen(
                                    messages = aiMessages,
                                    status = aiStatus,
                                    onSendMessage = aiChatViewModel::sendMessage,
                                    onRetryError = aiChatViewModel::retryLastError,
                                    onClearChat = aiChatViewModel::clearConversation,
                                    onHandOffToQuotation = {
                                        val draft = aiChatViewModel.buildQuotationDraftFromChat()
                                        jumpToQuotation(draft.matchedServices, draft.requirementsSummary)
                                    }
                                )

                                MainNavTab.PORTAL -> ClientPortalScreen(
                                    selectedSubTab = portalSubTab,
                                    onSelectSubTab = { portalSubTab = it },
                                    userId = user.uid,
                                    userName = user.displayName.orEmpty(),
                                    userEmail = user.email.orEmpty(),
                                    isAdmin = isAdmin,
                                    userProfile = userProfile,
                                    siteContent = siteContent,
                                    themePreference = themePreference,
                                    appLanguage = appLanguage,
                                    products = products,
                                    projects = projects,
                                    quotations = quotations,
                                    subscriptions = subscriptions,
                                    invoices = invoices,
                                    notifications = notifications,
                                    tickets = tickets,
                                    demoRequests = demoRequests,
                                    leads = leads,
                                    deletionRequests = deletionRequests,
                                    portalError = portalError,
                                    isBusy = isBusy,
                                    onPostProjectComment = viewModel::addProjectComment,
                                    onConfirmProjectDelivery = viewModel::confirmProjectDeliveryClient,
                                    onDeclineQuotation = viewModel::declineQuotationClient,
                                    onMarkNotificationRead = viewModel::markNotificationRead,
                                    onMarkAllNotificationsRead = viewModel::markAllNotificationsRead,
                                    onCreateTicket = viewModel::createSupportTicket,
                                    onCloseTicket = viewModel::closeSupportTicket,
                                    onCancelDemo = viewModel::cancelDemoRequest,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onChangeTheme = onChangeTheme,
                                    onChangeLanguage = onChangeLanguage,
                                    onToggleConsent = viewModel::saveUserConsent,
                                    onSubmitDataDeletion = viewModel::submitDataDeletionRequest,
                                    onDeleteAccount = { reason ->
                                        viewModel.deleteAccountSelfService(reason) {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope
                                            )
                                        }
                                    },
                                    onRequestQuotation = { jumpToQuotation(emptyList(), null) },
                                    onRequestDemo = { jumpToDemo(null) },
                                    onOpenExternalUrl = openExternalUrl,
                                    onFeedback = showFeedback,
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )

                                MainNavTab.ADMIN -> AdminDashboardScreen(
                                    isAdmin = isAdmin,
                                    analytics = analytics,
                                    products = products,
                                    pricingPlans = pricingPlans,
                                    quotations = quotations,
                                    projects = projects,
                                    employees = employees,
                                    activityLogs = activityLogs,
                                    deletionRequests = deletionRequests,
                                    siteContent = siteContent,
                                    clients = clients,
                                    demoRequests = demoRequests,
                                    leads = leads,
                                    tickets = tickets,
                                    subscriptions = subscriptions,
                                    invoices = invoices,
                                    socialConfig = socialMediaConfig,
                                    isBusy = isBusy,
                                    onSaveProject = viewModel::saveProjectAdmin,
                                    onPostProjectComment = viewModel::addProjectComment,
                                    onSaveEmployee = viewModel::saveEmployeeAdmin,
                                    onDeleteEmployee = viewModel::deleteEmployeeAdmin,
                                    onSetUserRbacRole = viewModel::setUserRbacRoleAdmin,
                                    onSaveSiteContent = viewModel::saveSiteContentAdmin,
                                    onBroadcastAnnouncement = viewModel::broadcastAnnouncementAdmin,
                                    onUpdateDeletionRequest = viewModel::updateDeletionRequestAdmin,
                                    onSaveProduct = viewModel::saveProductAdmin,
                                    onDeleteProduct = viewModel::deleteProductAdmin,
                                    onSavePricingPlan = viewModel::savePricingPlanAdmin,
                                    onDeletePricingPlan = viewModel::deletePricingPlanAdmin,
                                    onUpdateQuotation = viewModel::updateQuotationAdmin,
                                    onUpdateClientStatus = viewModel::updateClientAccountStatus,
                                    onUpdateDemoStatus = viewModel::updateDemoRequestAdmin,
                                    onUpdateLeadCrm = viewModel::updateLeadCrmAdmin,
                                    onAutoAssignLead = viewModel::autoAssignLeadAdmin,
                                    onUpdateTicket = viewModel::updateSupportTicketAdmin,
                                    onCreateSubscription = viewModel::createSubscriptionAdmin,
                                    onUpdateSubscriptionStatus = viewModel::updateSubscriptionStatusAdmin,
                                    onCreateInvoice = viewModel::createInvoiceAdmin,
                                    onUpdateInvoicePayment = viewModel::updateInvoicePaymentAdmin,
                                    onSaveSocialMedia = viewModel::saveSocialMediaAdmin,
                                    confirmedDemoRecords = confirmedDemoRecords,
                                    onScanDemoRecords = viewModel::scanConfirmedDemoRecordsAdmin,
                                    onPurgeDemoRecords = viewModel::purgeConfirmedDemoRecordsAdmin,
                                    onOpenExternalUrl = openExternalUrl,
                                    onFeedback = showFeedback,
                                    whatsAppViewModel = whatsAppViewModel,
                                    requestedSubTab = requestedAdminSubTab,
                                    onRequestedSubTabConsumed = { requestedAdminSubTab = null }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showGlobalSearch) {
            GlobalSearchDialog(
                isAdmin = isAdmin,
                products = products,
                pricingPlans = pricingPlans,
                projects = projects,
                quotations = quotations,
                invoices = invoices,
                tickets = tickets,
                leads = leads,
                clients = clients,
                activityLogs = activityLogs,
                onDismiss = { showGlobalSearch = false },
                onSelectTarget = { target ->
                    showGlobalSearch = false
                    when (target) {
                        SearchNavigationTarget.Services -> {
                            solutionsSubTab = SolutionsSubTab.SERVICES
                            currentTab = MainNavTab.SOLUTIONS
                        }
                        SearchNavigationTarget.Products -> {
                            solutionsSubTab = SolutionsSubTab.PRODUCTS
                            currentTab = MainNavTab.SOLUTIONS
                        }
                        SearchNavigationTarget.Pricing -> {
                            engageSubTab = EngageSubTab.PRICING
                            currentTab = MainNavTab.PRICING
                        }
                        is SearchNavigationTarget.Quotation -> {
                            jumpToQuotation(
                                target.serviceName?.let { listOf(it) } ?: emptyList(),
                                null
                            )
                        }
                        SearchNavigationTarget.PortalProjects -> {
                            portalSubTab = PortalSubTab.SOFTWARE
                            currentTab = MainNavTab.PORTAL
                        }
                        SearchNavigationTarget.PortalQuotations -> {
                            portalSubTab = PortalSubTab.QUOTATIONS
                            currentTab = MainNavTab.PORTAL
                        }
                        SearchNavigationTarget.PortalInvoices -> {
                            portalSubTab = PortalSubTab.INVOICES
                            currentTab = MainNavTab.PORTAL
                        }
                        SearchNavigationTarget.PortalTickets -> {
                            portalSubTab = PortalSubTab.SUPPORT
                            currentTab = MainNavTab.PORTAL
                        }
                        SearchNavigationTarget.AdminProjects -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.PROJECTS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminQuotations -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.QUOTATIONS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminBilling -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.BILLING
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminLeads -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.LEADS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminClients -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.CLIENTS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminTickets -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.TICKETS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                        SearchNavigationTarget.AdminLogs -> {
                            if (isAdmin) {
                                requestedAdminSubTab = AdminSubTab.LOGS
                                currentTab = MainNavTab.ADMIN
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun DesktopSaasSidebar(
    navItems: List<MainNavTab>,
    currentTab: MainNavTab,
    isAdmin: Boolean,
    unreadNotificationsCount: Int,
    userName: String,
    userEmail: String,
    strings: LocalizedCopy,
    onSelectTab: (MainNavTab) -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenAiChat: () -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenGlobalSearch)
                        .testTag("sidebar_global_search_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.globalSearchTitle,
                            tint = SaasRoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.globalSearchTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "WORKSPACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                navItems.forEach { tab ->
                    val selected = tab == currentTab
                    val tabLabel = tab.localizedLabel(strings)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isHovered by interactionSource.collectIsHoveredAsState()
                    val shape = RoundedCornerShape(14.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .saasInteractive(interactionSource, hoverScale = 1.015f, pressScale = 0.98f)
                            .clip(shape)
                            .then(
                                when {
                                    selected -> Modifier.background(SaasGradients.primaryButton)
                                    isHovered -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                    else -> Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple(
                                    color = if (selected) Color.White else SaasRoyalBlue
                                ),
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag(tab.testTagName)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tabLabel,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (tab == MainNavTab.PORTAL && unreadNotificationsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) Color.White.copy(alpha = 0.24f) else StatusRose
                            ) {
                                Text(
                                    text = "$unreadNotificationsCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (isAdmin && currentTab != MainNavTab.AI_CHAT) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, SaasPurple.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenAiChat)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = SaasPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "AI Sales Assistant",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = userName.ifBlank { "Partner" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sidebar_sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_out),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
