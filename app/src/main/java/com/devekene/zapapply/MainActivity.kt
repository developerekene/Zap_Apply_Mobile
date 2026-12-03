package com.devekene.zapapply

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.devekene.zapapply.data.ai.GeminiAiRepository
import com.devekene.zapapply.data.firebase.ZapApplyFirestoreRepository
import com.devekene.zapapply.data.firebase.authStateFlow
import com.devekene.zapapply.data.firebase.configureAppCheck
import com.devekene.zapapply.data.firebase.onGoogleSignInClicked
import com.devekene.zapapply.data.firebase.signOutFromGoogleAndFirebase
import com.devekene.zapapply.domain.util.NotificationHelper
import com.devekene.zapapply.domain.util.ZapNotification
import com.devekene.zapapply.domain.util.ZapNotificationCategory
import com.devekene.zapapply.ui.components.AccountDetailsSheet
import com.devekene.zapapply.ui.components.InAppNotificationBanner
import com.devekene.zapapply.ui.components.MembershipDialog
import com.devekene.zapapply.ui.components.NotificationsBottomSheet
import com.devekene.zapapply.ui.components.ZapBottomNavigationBar
import com.devekene.zapapply.ui.components.ZapNavigationRail
import com.devekene.zapapply.ui.components.ZapTopAppBar
import com.devekene.zapapply.ui.screens.AtsMatchScreen
import com.devekene.zapapply.ui.screens.JobsScreen
import com.devekene.zapapply.ui.screens.MoreScreen
import com.devekene.zapapply.ui.screens.OnboardingScreen
import com.devekene.zapapply.ui.screens.ProfileScreen
import com.devekene.zapapply.ui.screens.SplashConstants
import com.devekene.zapapply.ui.screens.SplashScreen
import com.devekene.zapapply.ui.screens.TailorScreen
import com.devekene.zapapply.ui.screens.TrackerScreen
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.ZapApplyViewModel
import com.devekene.zapapply.ui.theme.Slate100
import com.devekene.zapapply.ui.theme.ZapApplyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var pendingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
            .onFailure { android.util.Log.w("MainActivity", "enableEdgeToEdge skipped: ${it.message}") }
        try {
            if (com.google.firebase.FirebaseApp.getApps(this).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(this)
            }
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "FirebaseApp initializeApp error", t)
        }
        try {
            configureAppCheck(this, intent)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "configureAppCheck error", t)
        }
        try {
            NotificationHelper.ensureChannel(this)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "NotificationHelper ensureChannel error", t)
        }
        pendingDeepLink = intent?.dataString

        setContent {
            ZapApplyTheme {
                AppNavigation(
                    deepLinkUri = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        try {
            configureAppCheck(this, intent)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "configureAppCheck onNewIntent error", t)
        }
        pendingDeepLink = intent.dataString
    }
}

@Composable
fun AppNavigation(
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit
) {
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val authFlow = remember(auth) { auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null) }
    val currentUser by authFlow.collectAsStateWithLifecycle(
        initialValue = runCatching { auth?.currentUser }.getOrNull()
    )
    val user = currentUser

    var splashFinished by rememberSaveable { mutableStateOf(false) }
    var showOnboarding by rememberSaveable { mutableStateOf(true) }
    var hasEnteredHome by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!splashFinished) {
            delay(SplashConstants.SPLASH_DURATION_MS)
            splashFinished = true
        }
    }

    when {
        !splashFinished -> {
            SplashScreen()
        }
        showOnboarding -> {
            BackHandler(enabled = hasEnteredHome) {
                showOnboarding = false
            }
            OnboardingScreen(
                onFinishOnboarding = {
                    hasEnteredHome = true
                    showOnboarding = false
                }
            )
        }
        else -> {
            val sessionKey = user?.uid ?: "local"
            key(sessionKey) {
                ZapApplyHomeRoot(
                    firebaseUser = user,
                    deepLinkUri = deepLinkUri,
                    onConsumeDeepLink = onConsumeDeepLink,
                    onOpenOnboarding = { showOnboarding = true }
                )
            }
        }
    }
}

@Composable
private fun ZapApplyHomeRoot(
    firebaseUser: FirebaseUser?,
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ZapApplyViewModel = viewModel(
        key = firebaseUser?.uid ?: "local",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = runCatching {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    FirebaseFirestore.getInstance(databaseId)
                }.getOrElse {
                    runCatching { FirebaseFirestore.getInstance() }.getOrNull()
                }
                ZapApplyViewModel(
                    firestoreRepository = ZapApplyFirestoreRepository(db),
                    aiRepository = GeminiAiRepository(),
                    currentUserId = firebaseUser?.uid,
                    initialDisplayName = firebaseUser?.displayName.orEmpty(),
                    initialEmail = firebaseUser?.email.orEmpty(),
                    initialAvatarUrl = firebaseUser?.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    LaunchedEffect(deepLinkUri) {
        if (!deepLinkUri.isNullOrBlank()) {
            viewModel.handleDeepLink(deepLinkUri)
            onConsumeDeepLink()
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (granted) {
            NotificationHelper.postSystemNotification(
                context,
                ZapNotification(
                    title = "Push Notifications Enabled",
                    message = "You will receive alerts for tailored CVs, PDF downloads, and account activity.",
                    category = ZapNotificationCategory.AUTH
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        NotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.systemNotificationEvents.collect { notification ->
            NotificationHelper.postSystemNotification(context, notification)
        }
    }

    LaunchedEffect(state.activeInAppBanner?.id) {
        if (state.activeInAppBanner != null) {
            delay(4_200L)
            viewModel.dismissInAppBanner()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(state.syncError) {
        val err = state.syncError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    // BackHandler pops ATS_MATCH / TRACKER back to MORE, and other tabs back to TAILOR
    BackHandler(enabled = state.activeDestination != AppDestination.TAILOR) {
        when (state.activeDestination) {
            AppDestination.ATS_MATCH, AppDestination.TRACKER ->
                viewModel.selectDestination(AppDestination.MORE)
            else ->
                viewModel.selectDestination(AppDestination.TAILOR)
        }
    }

    val performSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { /* authStateFlow updates and switches session automatically */ },
            onAuthError = { msg -> viewModel.showMessage(msg) },
            scope = scope,
            onAuthCancelled = {}
        )
    }

    val performLogout: () -> Unit = {
        viewModel.closeAccountDetailsSheet()
        if (firebaseUser != null) {
            NotificationHelper.postSystemNotification(
                context,
                ZapNotification(
                    title = "Signed Out of Zap.AI",
                    message = "You have safely signed out of your synced account.",
                    category = ZapNotificationCategory.AUTH
                )
            )
            signOutFromGoogleAndFirebase(credentialManager, scope)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Slate100)) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Slate100,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                ZapTopAppBar(
                    userSlice = state.userSlice,
                    unreadNotificationCount = state.unreadNotificationCount,
                    onOpenNotifications = viewModel::openNotificationsSheet,
                    onOpenMembership = viewModel::openMembershipSheet,
                    onOpenAccountDetails = viewModel::openAccountDetailsSheet,
                    onSignIn = performSignIn,
                    onLogout = performLogout
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    ZapBottomNavigationBar(
                        activeTab = state.activeBottomTab,
                        onSelectTab = viewModel::selectMainTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    ZapNavigationRail(
                        activeTab = state.activeBottomTab,
                        onSelectTab = viewModel::selectMainTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.activeDestination) {
                        AppDestination.TAILOR -> TailorScreen(
                            tailorState = state.tailorState,
                            verifiedExperience = state.profileState.verifiedExperience,
                            onJobDetailsInputChanged = viewModel::updateTailorJobDetailsInput,
                            onRunTailor = viewModel::runOneClickTailor,
                            onSelectOutputTab = viewModel::selectTailorOutputTab,
                            onToggleDensity = viewModel::toggleResumeDensity,
                            onChangeCoverLetterText = viewModel::updateEditableCoverLetter,
                            onRegenerateTone = viewModel::regenerateCoverLetterTone,
                            onSaveToTracker = viewModel::saveCurrentPackageToTracker,
                            onShowMessage = viewModel::showMessage,
                            onNotifyAction = viewModel::notifyAction,
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.JOBS -> JobsScreen(
                            jobsState = state.jobsState,
                            resumeData = state.profileState.resumeData,
                            verifiedExperience = state.profileState.verifiedExperience,
                            onQueryChanged = viewModel::updateJobSearchQuery,
                            onSearch = viewModel::searchJobs,
                            onSelectSubTab = viewModel::selectJobsSubTab,
                            onSelectWorkMode = viewModel::selectWorkModeFilter,
                            onTailorWithZap = viewModel::tailorWithZapFromJob,
                            onShowMessage = viewModel::showMessage,
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.PROFILE -> ProfileScreen(
                            profileState = state.profileState,
                            onImportDocument = viewModel::importExtractedDocument,
                            onImportError = viewModel::setProfileParseError,
                            onImportRawText = viewModel::importCvFromRawText,
                            onLoadSampleCv = viewModel::loadSampleCv,
                            onRemoveCvAttachment = viewModel::removeCvAttachment,
                            onClearProfile = viewModel::clearMasterProfile,
                            onUpdateContact = viewModel::updateContactInfo,
                            onUpdateSummary = viewModel::updateSummary,
                            onExploreMatchingRoles = viewModel::exploreMatchingRolesFromProfile,
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.MORE -> MoreScreen(
                            userSlice = state.userSlice,
                            atsScore = state.liveAtsAudit.overallScore,
                            trackedCount = state.trackerState.totalCount,
                            onOpenAtsMatch = { viewModel.selectDestination(AppDestination.ATS_MATCH) },
                            onOpenTracker = { viewModel.selectDestination(AppDestination.TRACKER) },
                            onOpenAccountDetails = viewModel::openAccountDetailsSheet,
                            onOpenMembership = viewModel::openMembershipSheet,
                            onOpenOnboarding = onOpenOnboarding,
                            onSelectDestination = viewModel::selectDestination
                        )

                        AppDestination.ATS_MATCH -> AtsMatchScreen(
                            audit = state.liveAtsAudit,
                            onAddSkillToMaster = viewModel::addSkillToMasterTechnical,
                            onBackToMore = { viewModel.selectDestination(AppDestination.MORE) },
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.TRACKER -> TrackerScreen(
                            trackerState = state.trackerState,
                            onSearchChanged = viewModel::updateTrackerSearch,
                            onStatusFilterSelected = viewModel::selectTrackerStatusFilter,
                            onStatusUpdated = viewModel::updateTrackedApplicationStatus,
                            onNotesUpdated = viewModel::updateTrackedApplicationNotes,
                            onDeleteApplication = viewModel::deleteTrackedApplication,
                            onReopenInTailor = viewModel::reopenApplicationInTailor,
                            onBackToMore = { viewModel.selectDestination(AppDestination.MORE) },
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )
                    }

                    InAppNotificationBanner(
                        notification = state.activeInAppBanner,
                        onOpenCenter = viewModel::openNotificationsSheet,
                        onDismiss = viewModel::dismissInAppBanner,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (state.showAccountDetailsSheet) {
        AccountDetailsSheet(
            userSlice = state.userSlice,
            onDismiss = viewModel::closeAccountDetailsSheet,
            onSaveNames = viewModel::updatePersonalNames,
            onUpgradeMembership = viewModel::openMembershipSheet,
            onSignIn = performSignIn,
            onLogout = performLogout
        )
    }

    if (state.showMembershipSheet) {
        MembershipDialog(
            currentTier = state.userSlice.membershipTier,
            pendingCheckoutTier = state.pendingCheckoutTier,
            onSelectCheckoutTier = viewModel::selectCheckoutTier,
            onConfirmPlan = viewModel::confirmMembershipUpgrade,
            onDismiss = viewModel::closeMembershipSheet
        )
    }

    if (state.showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = state.notifications,
            hasSystemPermission = hasNotificationPermission,
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onClearAll = viewModel::clearAllNotifications,
            onDismiss = viewModel::closeNotificationsSheet
        )
    }
}
