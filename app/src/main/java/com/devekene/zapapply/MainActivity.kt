package com.devekene.zapapply

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.setValue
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
import com.devekene.zapapply.ui.components.AccountDetailsSheet
import com.devekene.zapapply.ui.components.MembershipDialog
import com.devekene.zapapply.ui.components.ZapBottomNavigationBar
import com.devekene.zapapply.ui.components.ZapNavigationRail
import com.devekene.zapapply.ui.components.ZapTopAppBar
import com.devekene.zapapply.ui.screens.AtsMatchScreen
import com.devekene.zapapply.ui.screens.AuthScreen
import com.devekene.zapapply.ui.screens.JobsScreen
import com.devekene.zapapply.ui.screens.MoreScreen
import com.devekene.zapapply.ui.screens.ProfileScreen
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

class MainActivity : ComponentActivity() {

    private var pendingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Step 1: Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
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
        configureAppCheck(this, intent)
        pendingDeepLink = intent.dataString
    }
}

@Composable
fun AppNavigation(
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
    } else {
        key(user.uid) {
            ZapApplyAuthenticatedRoot(
                firebaseUser = user,
                deepLinkUri = deepLinkUri,
                onConsumeDeepLink = onConsumeDeepLink
            )
        }
    }
}

@Composable
private fun ZapApplyAuthenticatedRoot(
    firebaseUser: FirebaseUser,
    deepLinkUri: String?,
    onConsumeDeepLink: () -> Unit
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
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ZapApplyViewModel(
                    firestoreRepository = ZapApplyFirestoreRepository(db),
                    aiRepository = GeminiAiRepository(),
                    currentUserId = firebaseUser.uid,
                    initialDisplayName = firebaseUser.displayName.orEmpty(),
                    initialEmail = firebaseUser.email.orEmpty(),
                    initialAvatarUrl = firebaseUser.photoUrl?.toString().orEmpty()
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

    val performLogout: () -> Unit = {
        viewModel.closeAccountDetailsSheet()
        signOutFromGoogleAndFirebase(credentialManager, scope)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Slate100)) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Slate100,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                ZapTopAppBar(
                    userSlice = state.userSlice,
                    onOpenMembership = viewModel::openMembershipSheet,
                    onOpenAccountDetails = viewModel::openAccountDetailsSheet,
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
}
