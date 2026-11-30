package com.devekene.zapapply

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.zapapply.ui.components.AccountDetailsSheet
import com.devekene.zapapply.ui.components.AuthModalSheet
import com.devekene.zapapply.ui.components.MembershipDialog
import com.devekene.zapapply.ui.components.ZapBottomNavigationBar
import com.devekene.zapapply.ui.components.ZapNavigationRail
import com.devekene.zapapply.ui.components.ZapTopAppBar
import com.devekene.zapapply.ui.screens.AtsMatchScreen
import com.devekene.zapapply.ui.screens.JobsScreen
import com.devekene.zapapply.ui.screens.ProfileScreen
import com.devekene.zapapply.ui.screens.TailorScreen
import com.devekene.zapapply.ui.screens.TrackerScreen
import com.devekene.zapapply.ui.state.MainTab
import com.devekene.zapapply.ui.state.ZapApplyViewModel
import com.devekene.zapapply.ui.theme.Slate100
import com.devekene.zapapply.ui.theme.ZapApplyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ZapApplyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleDeepLink(intent?.dataString)

        setContent {
            ZapApplyTheme {
                ZapApplyApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.handleDeepLink(intent.dataString)
    }
}

@Composable
fun ZapApplyApp(viewModel: ZapApplyViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // BackHandler returns secondary tabs cleanly back to Tailor Studio home tab
    BackHandler(enabled = state.activeTab != MainTab.TAILOR) {
        viewModel.selectTab(MainTab.TAILOR)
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
                    onOpenAuth = viewModel::openAuthSheet,
                    onOpenAccountDetails = viewModel::openAccountDetailsSheet,
                    onLogout = viewModel::logoutUser
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    ZapBottomNavigationBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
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
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.activeTab) {
                        MainTab.TAILOR -> TailorScreen(
                            isDemoAiMode = state.isDemoAiMode,
                            tailorState = state.tailorState,
                            verifiedExperience = state.profileState.verifiedExperience,
                            onInputsChanged = viewModel::updateTailorInputs,
                            onRunTailor = viewModel::runOneClickTailor,
                            onSelectOutputTab = viewModel::selectTailorOutputTab,
                            onToggleDensity = viewModel::toggleResumeDensity,
                            onChangeCoverLetterText = viewModel::updateEditableCoverLetter,
                            onRegenerateTone = viewModel::regenerateCoverLetterTone,
                            onSaveToTracker = viewModel::saveCurrentPackageToTracker,
                            onShowMessage = viewModel::showMessage,
                            onSelectTab = viewModel::selectTab,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        MainTab.JOBS -> JobsScreen(
                            isDemoAiMode = state.isDemoAiMode,
                            jobsState = state.jobsState,
                            resumeData = state.profileState.resumeData,
                            verifiedExperience = state.profileState.verifiedExperience,
                            onQueryChanged = viewModel::updateJobSearchQuery,
                            onSearch = viewModel::searchJobs,
                            onSelectSubTab = viewModel::selectJobsSubTab,
                            onSelectWorkMode = viewModel::selectWorkModeFilter,
                            onTailorWithZap = viewModel::tailorWithZapFromJob,
                            onShowMessage = viewModel::showMessage,
                            onSelectTab = viewModel::selectTab,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        MainTab.PROFILE -> ProfileScreen(
                            isAuthenticated = state.userSlice.isAuthenticated,
                            isDemoAiMode = state.isDemoAiMode,
                            profileState = state.profileState,
                            onOpenAuth = viewModel::openAuthSheet,
                            onImportUri = viewModel::importCvFromUri,
                            onImportRawText = viewModel::importCvFromRawText,
                            onLoadSampleCv = viewModel::loadSampleCv,
                            onRemoveCvAttachment = viewModel::removeCvAttachment,
                            onClearProfile = viewModel::clearMasterProfile,
                            onUpdateContact = viewModel::updateContactInfo,
                            onUpdateSummary = viewModel::updateSummary,
                            onExploreMatchingRoles = viewModel::exploreMatchingRolesFromProfile,
                            onSelectTab = viewModel::selectTab,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        MainTab.ATS_MATCH -> AtsMatchScreen(
                            isDemoAiMode = state.isDemoAiMode,
                            audit = state.liveAtsAudit,
                            onAddSkillToMaster = viewModel::addSkillToMasterTechnical,
                            onSelectTab = viewModel::selectTab,
                            onOpenMembership = viewModel::openMembershipSheet
                        )

                        MainTab.TRACKER -> TrackerScreen(
                            trackerState = state.trackerState,
                            onSearchChanged = viewModel::updateTrackerSearch,
                            onStatusFilterSelected = viewModel::selectTrackerStatusFilter,
                            onStatusUpdated = viewModel::updateTrackedApplicationStatus,
                            onNotesUpdated = viewModel::updateTrackedApplicationNotes,
                            onDeleteApplication = viewModel::deleteTrackedApplication,
                            onReopenInTailor = viewModel::reopenApplicationInTailor,
                            onSelectTab = viewModel::selectTab,
                            onOpenMembership = viewModel::openMembershipSheet
                        )
                    }
                }
            }
        }
    }

    state.authSheetMode?.let { mode ->
        AuthModalSheet(
            mode = mode,
            onSwitchMode = viewModel::openAuthSheet,
            onDismiss = viewModel::closeAuthSheet,
            onLoginSubmit = viewModel::loginWithEmail,
            onSignupSubmit = viewModel::signupWithEmail,
            onSocialAuth = viewModel::socialAuth
        )
    }

    if (state.showAccountDetailsSheet) {
        AccountDetailsSheet(
            userSlice = state.userSlice,
            onDismiss = viewModel::closeAccountDetailsSheet,
            onUpgradeMembership = viewModel::openMembershipSheet,
            onLogout = viewModel::logoutUser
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
