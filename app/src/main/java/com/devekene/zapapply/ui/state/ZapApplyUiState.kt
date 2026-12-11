package com.devekene.zapapply.ui.state

import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.RecruitmentAgency
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.ResumeDensity
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.domain.util.ZapNotification

enum class MainTab(val route: String, val label: String) {
    TAILOR("tailor", "Tailor"),
    JOBS("jobs", "Jobs"),
    PROFILE("profile", "Profile"),
    MORE("more", "More")
}

enum class AppDestination(val route: String, val label: String) {
    TAILOR("tailor", "Tailor"),
    JOBS("jobs", "Jobs"),
    PROFILE("profile", "Profile"),
    MORE("more", "More"),
    ATS_MATCH("ats_match", "ATS Match"),
    TRACKER("tracker", "Tracker");

    fun toMainTab(): MainTab = when (this) {
        TAILOR -> MainTab.TAILOR
        JOBS -> MainTab.JOBS
        PROFILE -> MainTab.PROFILE
        MORE, ATS_MATCH, TRACKER -> MainTab.MORE
    }
}

enum class TailorOutputTab(val label: String) {
    TAILORED_CV("Tailored CV"),
    COVER_LETTER("Cover Letter"),
    STAR_STATEMENT("STAR Statement"),
    ATS_AUDIT("ATS Audit")
}

enum class JobsSubTab(val label: String) {
    DIRECT_ROLES("Direct Company Roles"),
    RECRUITMENT_AGENCIES("Recruitment Agencies")
}

data class MasterProfileUiState(
    val resumeData: ResumeData = ResumeData(),
    val attachment: CvAttachmentMeta? = null,
    val rawCvText: String = "",
    val verifiedExperience: VerifiedExperience = VerifiedExperience(),
    val isParsing: Boolean = false,
    val errorMessage: String? = null
) {
    val hasProfileData: Boolean
        get() = resumeData.contact.fullName.isNotBlank() ||
            resumeData.experience.isNotEmpty() ||
            resumeData.skills.allSkills.isNotEmpty()
}

data class TailorUiState(
    val jobDetailsInput: String = "",
    val isGenerating: Boolean = false,
    val currentStage: TailorStage? = null,
    val completedStages: Set<TailorStage> = emptySet(),
    val selectedOutputTab: TailorOutputTab = TailorOutputTab.TAILORED_CV,
    val resumeDensity: ResumeDensity = ResumeDensity.STANDARD,
    val coverLetterTone: CoverLetterTone = CoverLetterTone.PROFESSIONAL,
    val editableCoverLetter: String = "",
    val tailoredPackage: TailoredPackage? = null,
    val errorMessage: String? = null
)

data class JobsUiState(
    val roleQuery: String = "",
    val locationQuery: String = "",
    val selectedSubTab: JobsSubTab = JobsSubTab.DIRECT_ROLES,
    val workModeFilter: WorkMode = WorkMode.ALL,
    val isSearching: Boolean = false,
    val jobs: List<DirectJobRole> = emptyList(),
    val agencies: List<RecruitmentAgency> = emptyList(),
    val errorMessage: String? = null
)

data class TrackerUiState(
    val applications: List<TrackedApplication> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: ApplicationStatus? = null
) {
    val filteredApplications: List<TrackedApplication>
        get() = applications.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.jobTitle.contains(searchQuery, ignoreCase = true) ||
                app.companyName.contains(searchQuery, ignoreCase = true) ||
                app.location.contains(searchQuery, ignoreCase = true)
            val matchesStatus = statusFilter == null || app.status == statusFilter
            matchesQuery && matchesStatus
        }

    val totalCount: Int get() = applications.size
    val avgAtsScore: Int get() = if (applications.isEmpty()) 0 else applications.map { it.atsScore }.average().toInt()
    val appliedCount: Int get() = applications.count { it.status == ApplicationStatus.APPLIED }
    val interviewCount: Int get() = applications.count { it.status == ApplicationStatus.INTERVIEW_SCHEDULED }
    val offerCount: Int get() = applications.count { it.status == ApplicationStatus.OFFER_RECEIVED }
    val archivedCount: Int get() = applications.count { it.status == ApplicationStatus.REJECTED }
}

data class ZapApplyRootUiState(
    val activeDestination: AppDestination = AppDestination.TAILOR,
    val isSyncingProfile: Boolean = false,
    val syncError: String? = null,
    val userSlice: UserSliceState = UserSliceState(),
    val profileState: MasterProfileUiState = MasterProfileUiState(),
    val tailorState: TailorUiState = TailorUiState(),
    val jobsState: JobsUiState = JobsUiState(),
    val trackerState: TrackerUiState = TrackerUiState(),
    val liveAtsAudit: AtsAuditReport = AtsAuditReport(),
    val showAccountDetailsSheet: Boolean = false,
    val showMembershipSheet: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val showAuthSheet: Boolean = false,
    val authSheetStartInSignUp: Boolean = false,
    val authErrorMessage: String? = null,
    val pendingCheckoutTier: MembershipTier? = null,
    val notifications: List<ZapNotification> = emptyList(),
    val activeInAppBanner: ZapNotification? = null,
    val snackbarMessage: String? = null
) {
    val activeBottomTab: MainTab
        get() = activeDestination.toMainTab()

    val unreadNotificationCount: Int
        get() = notifications.count { !it.isRead }
}
