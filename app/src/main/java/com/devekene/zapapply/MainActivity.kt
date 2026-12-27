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
import com.devekene.zapapply.data.firebase.signOutFromGoogleAndFirebase
import com.devekene.zapapply.domain.util.NotificationHelper
import com.devekene.zapapply.domain.util.ZapNotification
import com.devekene.zapapply.domain.util.ZapNotificationCategory
import com.devekene.zapapply.ui.components.AccountDetailsSheet
import com.devekene.zapapply.ui.components.GoogleAuthScreen
import com.devekene.zapapply.ui.components.InAppNotificationBanner
import com.devekene.zapapply.ui.components.MembershipDialog
import com.devekene.zapapply.ui.components.NotificationsBottomSheet
import com.devekene.zapapply.ui.components.ZapBottomNavigationBar
import com.devekene.zapapply.ui.components.ZapNavigationRail
import com.devekene.zapapply.ui.components.ZapTopAppBar
import com.devekene.zapapply.ui.screens.AiCoachScreen
import com.devekene.zapapply.ui.screens.AnalyticsScreen
import com.devekene.zapapply.ui.screens.AtsMatchScreen
import com.devekene.zapapply.ui.screens.InterviewPrepScreen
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
    private var pendingSharedJobText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check BEFORE setContent, ViewModels, or any Firebase calls.
        configureAppCheck(this, intent)

        runCatching { enableEdgeToEdge() }
            .onFailure { android.util.Log.w("MainActivity", "enableEdgeToEdge skipped: ${it.message}") }
        try {
            NotificationHelper.ensureChannel(this)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "NotificationHelper ensureChannel error", t)
        }
        extractIncomingIntent(intent)

        setContent {
            ZapApplyTheme {
                AppNavigation(
                    deepLinkUri = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null },
                    sharedJobText = pendingSharedJobText,
                    onConsumeSharedJobText = { pendingSharedJobText = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingIntent(intent)
    }

    private fun extractIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
            val body = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
            val combined = listOf(subject, body).filter { it.isNotBlank() }.joinToString("\n\n")
            if (combined.isNotBlank()) {
                pendingSharedJobText = combined
            }
        } else if (!intent.dataString.isNullOrBlank()) {
            pendingDeepLink = intent.dataString
        }
    }
}

@Composable
fun AppNavigation(
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit,
    sharedJobText: String?,
    onConsumeSharedJobText: () -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var splashFinished by rememberSaveable { mutableStateOf(false) }
    var showOnboarding by rememberSaveable { mutableStateOf(true) }
    var hasEnteredHome by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!splashFinished) {
            delay(SplashConstants.SPLASH_DURATION_MS)
            splashFinished = true
        }
    }

    // If user shared a job into Zap Apply, skip splash/onboarding right to signed-in experience
    LaunchedEffect(sharedJobText) {
        if (!sharedJobText.isNullOrBlank()) {
            splashFinished = true
            showOnboarding = false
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
        currentUser == null -> {
            GoogleAuthScreen(
                onAuthSuccess = {
                    // authStateFlow updates currentUser automatically on sign-in
                }
            )
        }
        else -> {
            val signedInUser = currentUser ?: return
            key(signedInUser.uid) {
                ZapApplyHomeRoot(
                    firebaseUser = signedInUser,
                    deepLinkUri = deepLinkUri,
                    onConsumeDeepLink = onConsumeDeepLink,
                    sharedJobText = sharedJobText,
                    onConsumeSharedJobText = onConsumeSharedJobText,
                    onOpenOnboarding = { showOnboarding = true }
                )
            }
        }
    }
}

@Composable
private fun ZapApplyHomeRoot(
    firebaseUser: FirebaseUser,
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit,
    sharedJobText: String?,
    onConsumeSharedJobText: () -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ZapApplyViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(
                    app.getString(R.string.firestore_database_id)
                )
                ZapApplyViewModel(
                    firestoreRepository = ZapApplyFirestoreRepository(db = db),
                    aiRepository = GeminiAiRepository(app.applicationContext),
                    currentUserId = firebaseUser.uid,
                    initialDisplayName = firebaseUser.displayName.orEmpty(),
                    initialEmail = firebaseUser.email.orEmpty(),
                    initialAvatarUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    val handleSignOut: () -> Unit = {
        viewModel.closeAccountDetailsSheet()
        signOutFromGoogleAndFirebase(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    LaunchedEffect(deepLinkUri) {
        if (!deepLinkUri.isNullOrBlank()) {
            viewModel.handleDeepLink(deepLinkUri)
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(sharedJobText) {
        if (!sharedJobText.isNullOrBlank()) {
            viewModel.handleSharedJobText(sharedJobText)
            onConsumeSharedJobText()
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
                    message = "You will receive alerts for tailored CVs, job alerts, follow-ups, and account activity.",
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
            viewModel.clearSyncError()
        }
    }

    // BackHandler pops sub-screens back to MORE, and primary tabs back to TAILOR
    BackHandler(enabled = state.activeDestination != AppDestination.TAILOR) {
        when (state.activeDestination) {
            AppDestination.ATS_MATCH,
            AppDestination.TRACKER,
            AppDestination.INTERVIEW_PREP,
            AppDestination.ANALYTICS ->
                viewModel.selectDestination(AppDestination.MORE)
            else ->
                viewModel.selectDestination(AppDestination.TAILOR)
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
                    onLogout = handleSignOut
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
                            onDismissSharedNotice = viewModel::dismissSharedNotice,
                            onRunTailor = viewModel::runOneClickTailor,
                            onSelectOutputTab = viewModel::selectTailorOutputTab,
                            onToggleDensity = viewModel::toggleResumeDensity,
                            onSelectTemplate = viewModel::selectCvTemplate,
                            onChangeCoverLetterText = viewModel::updateEditableCoverLetter,
                            onRegenerateTone = viewModel::regenerateCoverLetterTone,
                            onSaveToTracker = viewModel::saveCurrentPackageToTracker,
                            onAskCoachAboutJob = viewModel::askCoachWithPrompt,
                            onShowMessage = viewModel::showMessage,
                            onNotifyAction = viewModel::notifyAction,
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.COACH -> AiCoachScreen(
                            coachState = state.coachState,
                            hasProfileData = state.profileState.hasProfileData,
                            verifiedExperience = state.profileState.verifiedExperience,
                            atsScore = state.liveAtsAudit.overallScore,
                            trackedCount = state.trackerState.totalCount,
                            onSendMessage = viewModel::sendCoachMessage,
                            onClearChat = viewModel::clearCoachChat,
                            onShowMessage = viewModel::showMessage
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
                            onBookmarkJob = viewModel::bookmarkJobToTracker,
                            onCreateJobAlert = viewModel::createJobAlert,
                            onToggleJobAlert = viewModel::toggleJobAlert,
                            onDeleteJobAlert = viewModel::deleteJobAlert,
                            onApplyJobAlert = viewModel::applyJobAlert,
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
                            onSaveExperience = viewModel::saveExperience,
                            onDeleteExperience = viewModel::deleteExperience,
                            onMoveExperience = viewModel::moveExperience,
                            onUpdateSkills = viewModel::updateSkills,
                            onSaveEducation = viewModel::saveEducation,
                            onDeleteEducation = viewModel::deleteEducation,
                            onSaveProject = viewModel::saveProject,
                            onDeleteProject = viewModel::deleteProject,
                            onOpenBulletCoach = viewModel::openBulletCoach,
                            onRunBulletCoach = viewModel::runBulletCoach,
                            onApplyBulletRewrite = viewModel::applyBulletRewrite,
                            onDismissBulletCoach = viewModel::dismissBulletCoach,
                            onExploreMatchingRoles = viewModel::exploreMatchingRolesFromProfile,
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.MORE -> MoreScreen(
                            userSlice = state.userSlice,
                            atsScore = state.liveAtsAudit.overallScore,
                            trackedCount = state.trackerState.totalCount,
                            onOpenAiCoach = { viewModel.selectDestination(AppDestination.COACH) },
                            onOpenInterviewPrep = { viewModel.selectDestination(AppDestination.INTERVIEW_PREP) },
                            onOpenAnalytics = { viewModel.selectDestination(AppDestination.ANALYTICS) },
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
                            onScheduleFollowUp = viewModel::scheduleFollowUp,
                            onDeleteApplication = viewModel::deleteTrackedApplication,
                            onReopenInTailor = viewModel::reopenApplicationInTailor,
                            onOpenOutreach = viewModel::openOutreachDialog,
                            onGenerateOutreach = viewModel::generateOutreach,
                            onDismissOutreach = viewModel::dismissOutreachDialog,
                            onOpenVault = viewModel::openVaultDialog,
                            onDismissVault = viewModel::dismissVaultDialog,
                            onOpenInterviewPrep = viewModel::openInterviewPrepForApp,
                            onShowMessage = viewModel::showMessage,
                            onBackToMore = { viewModel.selectDestination(AppDestination.MORE) },
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.INTERVIEW_PREP -> InterviewPrepScreen(
                            prepState = state.interviewPrepState,
                            onUpdateTargetRole = viewModel::updateInterviewPrepTarget,
                            onGenerateQuestions = viewModel::generateInterviewPrepQuestions,
                            onUpdateDraftAnswer = viewModel::updateInterviewDraftAnswer,
                            onEvaluateAnswer = viewModel::evaluateInterviewAnswer,
                            onAskCoachAboutInterview = viewModel::askCoachWithPrompt,
                            onBackToMore = { viewModel.selectDestination(AppDestination.MORE) },
                            onSelectDestination = viewModel::selectDestination,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        AppDestination.ANALYTICS -> AnalyticsScreen(
                            applications = state.trackerState.applications,
                            liveAtsAudit = state.liveAtsAudit,
                            tailorsUsedThisMonth = state.userSlice.tailorsUsedThisMonth,
                            onAddMissingSkill = viewModel::addSkillToMasterTechnical,
                            onAskCoachStrategy = viewModel::askCoachWithPrompt,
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
            onLogout = handleSignOut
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
