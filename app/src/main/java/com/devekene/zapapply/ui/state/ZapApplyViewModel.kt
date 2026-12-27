package com.devekene.zapapply.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devekene.zapapply.data.ai.AiRepository
import com.devekene.zapapply.data.firebase.ZapApplyFirestoreRepository
import com.devekene.zapapply.data.firebase.ZapApplyUserDocument
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.ChatRole
import com.devekene.zapapply.domain.model.CoachChatMessage
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.CvTemplateStyle
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.OutreachType
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.ResumeDensity
import com.devekene.zapapply.domain.model.SavedJobAlert
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.domain.util.DocumentTextExtractor
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.devekene.zapapply.domain.util.ExtractedDocument
import com.devekene.zapapply.domain.util.SampleCvFixtures
import com.devekene.zapapply.domain.util.ZapNotification
import com.devekene.zapapply.domain.util.ZapNotificationCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class ZapApplyViewModel(
    private val firestoreRepository: ZapApplyFirestoreRepository,
    private val aiRepository: AiRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialAvatarUrl: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ZapApplyRootUiState(
            isSyncingProfile = true,
            userSlice = buildInitialUserSlice(initialDisplayName, initialEmail, initialAvatarUrl)
        )
    )
    val uiState: StateFlow<ZapApplyRootUiState> = _uiState.asStateFlow()

    private val _systemNotificationEvents = MutableSharedFlow<ZapNotification>(extraBufferCapacity = 32)
    val systemNotificationEvents: SharedFlow<ZapNotification> = _systemNotificationEvents.asSharedFlow()

    private var hasNotifiedSessionWelcome = false

    init {
        startFirestoreSync()
    }

    private fun buildInitialUserSlice(
        displayName: String,
        email: String,
        avatarUrl: String
    ): UserSliceState {
        val parts = displayName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        return UserSliceState(
            isAuthenticated = true,
            firstName = parts.firstOrNull().orEmpty(),
            lastName = parts.drop(1).joinToString(" "),
            email = email,
            registrationDate = ExperienceCalculator.todayIsoDate(),
            membershipTier = MembershipTier.SILVER,
            provider = AuthProvider.GOOGLE,
            avatarUrl = avatarUrl,
            tailorsUsedThisMonth = 0
        )
    }

    private fun startFirestoreSync() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingProfile = true, syncError = null) }
            val ensureResult = firestoreRepository.ensureUserDocumentExists(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                avatarUrl = initialAvatarUrl
            )
            ensureResult.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncingProfile = false,
                        syncError = err.localizedMessage ?: "Unable to initialize cloud profile."
                    )
                }
            }

            firestoreRepository.observeUserDocument(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            isSyncingProfile = false,
                            syncError = firestoreError?.localizedMessage
                                ?: error.localizedMessage
                                ?: "Cloud sync interrupted."
                        )
                    }
                }
                .collect { doc ->
                    if (doc != null) {
                        applyFirestoreDocument(doc)
                    } else {
                        _uiState.update { it.copy(isSyncingProfile = false) }
                    }
                }
        }
    }

    private fun applyFirestoreDocument(doc: ZapApplyUserDocument) {
        val verified = ExperienceCalculator.calculateVerifiedExperience(doc.resumeData.experience)
        val roleHint = doc.resumeData.experience.firstOrNull()?.role.orEmpty()
        val locHint = doc.resumeData.contact.location

        _uiState.update { state ->
            val mergedApps = doc.trackedApplications.map { remoteApp ->
                val localPkg = state.trackerState.applications
                    .firstOrNull { it.id == remoteApp.id }
                    ?.tailoredPackage
                remoteApp.copy(tailoredPackage = remoteApp.tailoredPackage ?: localPkg)
            }
            val effectiveAts = doc.atsAudit?.takeIf {
                it.overallScore > 0 || it.matchedKeywords.isNotEmpty()
            } ?: state.liveAtsAudit

            state.copy(
                isSyncingProfile = false,
                syncError = null,
                userSlice = doc.userSlice.copy(isAuthenticated = true, provider = AuthProvider.GOOGLE),
                profileState = state.profileState.copy(
                    resumeData = doc.resumeData,
                    attachment = doc.attachment,
                    rawCvText = doc.rawCvText,
                    verifiedExperience = verified
                ),
                jobsState = state.jobsState.copy(
                    roleQuery = state.jobsState.roleQuery.ifBlank { roleHint },
                    locationQuery = state.jobsState.locationQuery.ifBlank { locHint },
                    savedAlerts = doc.savedJobAlerts
                ),
                trackerState = state.trackerState.copy(
                    applications = mergedApps
                ),
                liveAtsAudit = effectiveAts
            )
        }

        val currentAudit = _uiState.value.liveAtsAudit
        if (currentAudit.overallScore == 0 && currentAudit.matchedKeywords.isEmpty()) {
            recomputeLiveAtsAudit(persist = false)
        }
        notifySessionWelcome()
    }

    fun clearSyncError() {
        _uiState.update { it.copy(syncError = null) }
    }

    fun selectMainTab(tab: MainTab) {
        val dest = when (tab) {
            MainTab.TAILOR -> AppDestination.TAILOR
            MainTab.COACH -> AppDestination.COACH
            MainTab.JOBS -> AppDestination.JOBS
            MainTab.PROFILE -> AppDestination.PROFILE
            MainTab.MORE -> AppDestination.MORE
        }
        selectDestination(dest)
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(activeDestination = destination) }
        if (destination == AppDestination.JOBS) {
            val jobsState = _uiState.value.jobsState
            if (jobsState.jobs.isEmpty() && !jobsState.isSearching && jobsState.errorMessage == null) {
                searchJobs()
            }
        }
    }

    fun handleDeepLink(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        if (uriString.contains("://membership")) {
            openMembershipSheet()
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    private fun notifySessionWelcome() {
        if (hasNotifiedSessionWelcome) return
        hasNotifiedSessionWelcome = true
        val user = _uiState.value.userSlice
        notifyAction(
            title = "Welcome back, ${user.firstName.ifBlank { "Member" }}",
            message = "Your Zap.AI profile, tailored CVs & application tracker are synced.",
            category = ZapNotificationCategory.AUTH
        )
    }

    fun notifyAction(
        title: String,
        message: String,
        category: ZapNotificationCategory
    ) {
        val item = ZapNotification(
            title = title,
            message = message,
            category = category
        )
        _uiState.update { state ->
            state.copy(
                notifications = (listOf(item) + state.notifications).take(40),
                activeInAppBanner = item
            )
        }
        _systemNotificationEvents.tryEmit(item)
    }

    fun dismissInAppBanner() {
        _uiState.update { it.copy(activeInAppBanner = null) }
    }

    fun openNotificationsSheet() {
        _uiState.update { state ->
            state.copy(
                showNotificationsSheet = true,
                activeInAppBanner = null
            )
        }
    }

    fun closeNotificationsSheet() {
        _uiState.update { it.copy(showNotificationsSheet = false) }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
        }
    }

    fun clearAllNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    // --- Account & Membership Actions ---

    fun openAccountDetailsSheet() {
        _uiState.update { it.copy(showAccountDetailsSheet = true) }
    }

    fun closeAccountDetailsSheet() {
        _uiState.update { it.copy(showAccountDetailsSheet = false) }
    }

    fun openMembershipSheet() {
        _uiState.update { it.copy(showMembershipSheet = true, pendingCheckoutTier = null) }
    }

    fun closeMembershipSheet() {
        _uiState.update { it.copy(showMembershipSheet = false, pendingCheckoutTier = null) }
    }

    fun selectCheckoutTier(tier: MembershipTier?) {
        _uiState.update { it.copy(pendingCheckoutTier = tier) }
    }

    fun confirmMembershipUpgrade(tier: MembershipTier) {
        _uiState.update {
            it.copy(
                userSlice = it.userSlice.copy(membershipTier = tier),
                showMembershipSheet = false,
                pendingCheckoutTier = null
            )
        }
        viewModelScope.launch {
            firestoreRepository.updateMembershipTier(currentUserId, tier)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(syncError = err.localizedMessage ?: "Failed to save membership tier.")
                    }
                }
        }
        notifyAction(
            title = "Membership Updated",
            message = "${tier.displayName} membership is now active on your account.",
            category = ZapNotificationCategory.MEMBERSHIP
        )
    }

    fun updatePersonalNames(firstName: String, lastName: String) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val currentContact = _uiState.value.profileState.resumeData.contact
        val fullName = listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ")
        val updatedContact = currentContact.copy(fullName = fullName)

        _uiState.update { state ->
            state.copy(
                userSlice = state.userSlice.copy(firstName = cleanFirst, lastName = cleanLast),
                profileState = state.profileState.copy(
                    resumeData = state.profileState.resumeData.copy(contact = updatedContact)
                )
            )
        }
        viewModelScope.launch {
            firestoreRepository.updatePersonalDetails(
                userId = currentUserId,
                firstName = cleanFirst,
                lastName = cleanLast,
                contact = updatedContact
            ).onFailure { err ->
                _uiState.update {
                    it.copy(syncError = err.localizedMessage ?: "Failed to save personal details.")
                }
            }
        }
        notifyAction(
            title = "Personal Details Saved",
            message = "Updated your account profile name to $fullName.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    // --- Profile & CV Parser Actions ---

    private fun persistMasterProfileToFirestore() {
        val state = _uiState.value
        val profile = state.profileState
        val audit = state.liveAtsAudit
        viewModelScope.launch {
            firestoreRepository.saveMasterProfile(
                userId = currentUserId,
                resumeData = profile.resumeData,
                verifiedExperience = profile.verifiedExperience,
                attachment = profile.attachment,
                rawCvText = profile.rawCvText
            ).onFailure { err ->
                _uiState.update {
                    it.copy(syncError = err.localizedMessage ?: "Failed to sync profile.")
                }
            }
            firestoreRepository.saveAtsMatchInformation(currentUserId, audit)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(syncError = err.localizedMessage ?: "Failed to sync ATS audit.")
                    }
                }
        }
    }

    fun importExtractedDocument(doc: ExtractedDocument) {
        viewModelScope.launch {
            _uiState.update { it.copy(profileState = it.profileState.copy(isParsing = true, errorMessage = null)) }
            try {
                val parsed = aiRepository.parseResume(
                    rawText = doc.extractedText,
                    fileName = doc.fileName,
                    mimeType = doc.mimeType,
                    imageBitmap = doc.imageBitmap
                )
                parsed.fold(
                    onSuccess = { resumeData ->
                        val verified = ExperienceCalculator.calculateVerifiedExperience(resumeData.experience)
                        val attachment = CvAttachmentMeta(
                            fileName = doc.fileName,
                            uploadDate = ExperienceCalculator.todayIsoDate(),
                            fileSize = doc.fileSizeFormatted,
                            mimeType = doc.mimeType
                        )
                        _uiState.update { state ->
                            state.copy(
                                profileState = state.profileState.copy(
                                    resumeData = resumeData,
                                    verifiedExperience = verified,
                                    attachment = attachment,
                                    rawCvText = doc.extractedText,
                                    isParsing = false
                                ),
                                jobsState = state.jobsState.copy(
                                    roleQuery = state.jobsState.roleQuery.ifBlank {
                                        resumeData.experience.firstOrNull()?.role.orEmpty()
                                    },
                                    locationQuery = state.jobsState.locationQuery.ifBlank {
                                        resumeData.contact.location
                                    }
                                )
                            )
                        }
                        recomputeLiveAtsAudit(persist = false)
                        persistMasterProfileToFirestore()
                        notifyAction(
                            title = "CV Imported & Parsed",
                            message = "${doc.fileName} structured into Master Profile (${verified.formattedLabel}).",
                            category = ZapNotificationCategory.PROFILE
                        )
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                profileState = it.profileState.copy(
                                    isParsing = false,
                                    errorMessage = err.localizedMessage ?: "Failed to parse CV."
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun setProfileParseError(message: String) {
        _uiState.update {
            it.copy(profileState = it.profileState.copy(isParsing = false, errorMessage = message))
        }
    }

    fun importCvFromRawText(rawText: String) {
        if (rawText.isBlank()) {
            showMessage("Please paste your resume text first.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(profileState = it.profileState.copy(isParsing = true, errorMessage = null)) }
            try {
                val parsed = aiRepository.parseResume(
                    rawText = rawText,
                    fileName = "Pasted_Resume.txt",
                    mimeType = "text/plain"
                )
                parsed.fold(
                    onSuccess = { resumeData ->
                        val verified = ExperienceCalculator.calculateVerifiedExperience(resumeData.experience)
                        val attachment = CvAttachmentMeta(
                            fileName = "Pasted_Resume.txt",
                            uploadDate = ExperienceCalculator.todayIsoDate(),
                            fileSize = DocumentTextExtractor.formatFileSize(rawText.toByteArray().size.toLong()),
                            mimeType = "text/plain"
                        )
                        _uiState.update { state ->
                            state.copy(
                                profileState = state.profileState.copy(
                                    resumeData = resumeData,
                                    verifiedExperience = verified,
                                    attachment = attachment,
                                    rawCvText = rawText,
                                    isParsing = false
                                ),
                                jobsState = state.jobsState.copy(
                                    roleQuery = state.jobsState.roleQuery.ifBlank {
                                        resumeData.experience.firstOrNull()?.role.orEmpty()
                                    },
                                    locationQuery = state.jobsState.locationQuery.ifBlank {
                                        resumeData.contact.location
                                    }
                                )
                            )
                        }
                        recomputeLiveAtsAudit(persist = false)
                        persistMasterProfileToFirestore()
                        notifyAction(
                            title = "Resume Text Parsed",
                            message = "Structured pasted CV into your Master Profile (${verified.formattedLabel}).",
                            category = ZapNotificationCategory.PROFILE
                        )
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                profileState = it.profileState.copy(
                                    isParsing = false,
                                    errorMessage = err.localizedMessage ?: "Parsing failed."
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun loadSampleCv() {
        val user = _uiState.value.userSlice
        val sample = SampleCvFixtures.sampleResumeData(user.fullName, user.email)
        val verified = ExperienceCalculator.calculateVerifiedExperience(sample.experience)
        val meta = CvAttachmentMeta(
            fileName = "Sample_Software_Engineer_CV.pdf",
            uploadDate = ExperienceCalculator.todayIsoDate(),
            fileSize = "142.0 KB",
            mimeType = "application/pdf"
        )
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = sample,
                    verifiedExperience = verified,
                    attachment = meta,
                    rawCvText = sample.summary
                ),
                jobsState = state.jobsState.copy(
                    roleQuery = state.jobsState.roleQuery.ifBlank {
                        sample.experience.firstOrNull()?.role.orEmpty()
                    },
                    locationQuery = state.jobsState.locationQuery.ifBlank {
                        sample.contact.location
                    }
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Sample CV Loaded",
            message = "Sample candidate profile ready (${verified.formattedLabel} verified).",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun removeCvAttachment() {
        _uiState.update { it.copy(profileState = it.profileState.copy(attachment = null, rawCvText = "")) }
        persistMasterProfileToFirestore()
        notifyAction(
            title = "CV Attachment Removed",
            message = "Removed attached CV file while retaining your Master Profile.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun clearMasterProfile() {
        val user = _uiState.value.userSlice
        val emptyResume = ResumeData(
            contact = ContactInfo(
                fullName = user.fullName,
                email = user.email
            )
        )
        val emptyVerified = ExperienceCalculator.calculateVerifiedExperience(emptyList())
        _uiState.update {
            it.copy(
                profileState = it.profileState.copy(
                    resumeData = emptyResume,
                    verifiedExperience = emptyVerified,
                    attachment = null,
                    rawCvText = ""
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Master Profile Cleared",
            message = "Reset your Master Candidate Profile.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun updateContactInfo(contact: ContactInfo) {
        val current = _uiState.value.profileState
        val updated = current.resumeData.copy(contact = contact)
        _uiState.update { it.copy(profileState = it.profileState.copy(resumeData = updated)) }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Contact Details Saved",
            message = "Updated contact header in your Master Profile.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun updateSummary(summary: String) {
        val current = _uiState.value.profileState
        val updated = current.resumeData.copy(summary = summary)
        _uiState.update { it.copy(profileState = it.profileState.copy(resumeData = updated)) }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Profile Summary Saved",
            message = "Updated executive summary in your Master Profile.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun addSkillToMasterTechnical(skill: String) {
        val cleaned = skill.trim()
        if (cleaned.isBlank()) return
        val current = _uiState.value.profileState
        val existing = current.resumeData.skills.technical
        if (existing.any { it.equals(cleaned, ignoreCase = true) }) {
            showMessage("$cleaned is already in your technical skills.")
            return
        }
        val updatedSkills = current.resumeData.skills.copy(technical = existing + cleaned)
        val updatedResume = current.resumeData.copy(skills = updatedSkills)
        _uiState.update { it.copy(profileState = it.profileState.copy(resumeData = updatedResume)) }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "ATS Skill Added",
            message = "Added \"$cleaned\" to your Master Technical Skills.",
            category = ZapNotificationCategory.ATS
        )
    }

    // --- Upgrade #1: Full Interactive Master Profile Editor (Experience, Education, Projects, Skills) ---

    fun saveExperience(item: ExperienceItem) {
        val current = _uiState.value.profileState.resumeData
        val existingIdx = current.experience.indexOfFirst { it.id == item.id }
        val updatedList = if (existingIdx >= 0) {
            current.experience.toMutableList().apply { set(existingIdx, item) }
        } else {
            listOf(item) + current.experience
        }
        val verified = ExperienceCalculator.calculateVerifiedExperience(updatedList)
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(experience = updatedList),
                    verifiedExperience = verified
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Experience Saved",
            message = "Updated ${item.role} at ${item.company} (${verified.formattedLabel} verified).",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun deleteExperience(id: String) {
        val current = _uiState.value.profileState.resumeData
        val updatedList = current.experience.filterNot { it.id == id }
        val verified = ExperienceCalculator.calculateVerifiedExperience(updatedList)
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(experience = updatedList),
                    verifiedExperience = verified
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        showMessage("Removed experience role.")
    }

    fun moveExperience(fromIndex: Int, toIndex: Int) {
        val list = _uiState.value.profileState.resumeData.experience
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val mutable = list.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = state.profileState.resumeData.copy(experience = mutable)
                )
            )
        }
        persistMasterProfileToFirestore()
    }

    fun updateSkills(skills: SkillsProfile) {
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = state.profileState.resumeData.copy(skills = skills)
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "Skills Matrix Saved",
            message = "Updated ${skills.allSkills.size} skills across your Master Profile.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun saveEducation(item: EducationItem) {
        val current = _uiState.value.profileState.resumeData
        val existingIdx = current.education.indexOfFirst { it.id == item.id }
        val updated = if (existingIdx >= 0) {
            current.education.toMutableList().apply { set(existingIdx, item) }
        } else {
            listOf(item) + current.education
        }
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(education = updated)
                )
            )
        }
        persistMasterProfileToFirestore()
        showMessage("Education entry saved.")
    }

    fun deleteEducation(id: String) {
        val current = _uiState.value.profileState.resumeData
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(education = current.education.filterNot { it.id == id })
                )
            )
        }
        persistMasterProfileToFirestore()
        showMessage("Education entry removed.")
    }

    fun saveProject(item: ProjectItem) {
        val current = _uiState.value.profileState.resumeData
        val existingIdx = current.projects.indexOfFirst { it.id == item.id }
        val updated = if (existingIdx >= 0) {
            current.projects.toMutableList().apply { set(existingIdx, item) }
        } else {
            listOf(item) + current.projects
        }
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(projects = updated)
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        showMessage("Project saved to Master Profile.")
    }

    fun deleteProject(id: String) {
        val current = _uiState.value.profileState.resumeData
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(projects = current.projects.filterNot { it.id == id })
                )
            )
        }
        persistMasterProfileToFirestore()
        showMessage("Project removed.")
    }

    // --- Upgrade #9: Inline Gemini CV Bullet Impact Coach ---

    fun openBulletCoach(expId: String, bulletIndex: Int) {
        val exp = _uiState.value.profileState.resumeData.experience.firstOrNull { it.id == expId } ?: return
        val bullet = exp.achievements.getOrNull(bulletIndex) ?: return
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    bulletCoach = BulletCoachUiState(
                        experienceId = expId,
                        bulletIndex = bulletIndex,
                        roleTitle = exp.role,
                        company = exp.company,
                        originalBullet = bullet
                    )
                )
            )
        }
    }

    fun runBulletCoach(metricContext: String) {
        val coach = _uiState.value.profileState.bulletCoach
        if (!coach.isOpen) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    profileState = state.profileState.copy(
                        bulletCoach = state.profileState.bulletCoach.copy(isLoading = true, errorMessage = null)
                    )
                )
            }
            val res = aiRepository.strengthenBullet(
                roleTitle = coach.roleTitle,
                company = coach.company,
                originalBullet = coach.originalBullet,
                metricContext = metricContext
            )
            res.fold(
                onSuccess = { improved ->
                    _uiState.update { state ->
                        state.copy(
                            profileState = state.profileState.copy(
                                bulletCoach = state.profileState.bulletCoach.copy(
                                    isLoading = false,
                                    result = improved,
                                    errorMessage = null
                                )
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            profileState = state.profileState.copy(
                                bulletCoach = state.profileState.bulletCoach.copy(
                                    isLoading = false,
                                    errorMessage = err.localizedMessage ?: "Unable to strengthen bullet."
                                )
                            )
                        )
                    }
                }
            )
        }
    }

    fun applyBulletRewrite(newText: String) {
        val coach = _uiState.value.profileState.bulletCoach
        if (!coach.isOpen || newText.isBlank()) return
        val current = _uiState.value.profileState.resumeData
        val updatedExp = current.experience.map { exp ->
            if (exp.id == coach.experienceId && coach.bulletIndex in exp.achievements.indices) {
                val mutableBullets = exp.achievements.toMutableList()
                mutableBullets[coach.bulletIndex] = newText.trim()
                exp.copy(achievements = mutableBullets)
            } else {
                exp
            }
        }
        _uiState.update { state ->
            state.copy(
                profileState = state.profileState.copy(
                    resumeData = current.copy(experience = updatedExp),
                    bulletCoach = BulletCoachUiState()
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        persistMasterProfileToFirestore()
        notifyAction(
            title = "CV Bullet Upgraded",
            message = "Replaced bullet with Gemini impact-quantified rewrite.",
            category = ZapNotificationCategory.PROFILE
        )
    }

    fun dismissBulletCoach() {
        _uiState.update { state ->
            state.copy(profileState = state.profileState.copy(bulletCoach = BulletCoachUiState()))
        }
    }

    fun exploreMatchingRolesFromProfile() {
        val resume = _uiState.value.profileState.resumeData
        val role = resume.experience.firstOrNull()?.role ?: "Software Engineer"
        val loc = resume.contact.location.ifBlank { "London, UK" }
        _uiState.update {
            it.copy(
                activeDestination = AppDestination.JOBS,
                jobsState = it.jobsState.copy(roleQuery = role, locationQuery = loc)
            )
        }
        searchJobs()
    }

    // --- 1-Click Tailor Studio Actions & Upgrade #3 (Share-to-Zap) & #4 (CV Templates) ---

    fun handleSharedJobText(sharedText: String) {
        val cleaned = sharedText.trim()
        if (cleaned.isBlank()) return
        _uiState.update { state ->
            state.copy(
                activeDestination = AppDestination.TAILOR,
                tailorState = state.tailorState.copy(
                    jobDetailsInput = cleaned,
                    sharedImportNotice = "Imported shared job listing from another app — ready for 1-Click Gemini Tailoring!",
                    errorMessage = null
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        notifyAction(
            title = "Share-to-Zap Imported",
            message = "Loaded shared job details directly into Tailor Studio.",
            category = ZapNotificationCategory.TAILOR
        )
    }

    fun dismissSharedNotice() {
        _uiState.update { it.copy(tailorState = it.tailorState.copy(sharedImportNotice = null)) }
    }

    fun selectCvTemplate(style: CvTemplateStyle) {
        _uiState.update { state ->
            state.copy(
                tailorState = state.tailorState.copy(
                    selectedTemplate = style,
                    tailoredPackage = state.tailorState.tailoredPackage?.copy(templateStyle = style)
                )
            )
        }
    }

    fun updateTailorJobDetailsInput(input: String) {
        _uiState.update { state ->
            state.copy(
                tailorState = state.tailorState.copy(
                    jobDetailsInput = input,
                    errorMessage = null
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
    }

    fun selectTailorOutputTab(tab: TailorOutputTab) {
        _uiState.update { it.copy(tailorState = it.tailorState.copy(selectedOutputTab = tab)) }
    }

    fun toggleResumeDensity(density: ResumeDensity) {
        _uiState.update { it.copy(tailorState = it.tailorState.copy(resumeDensity = density)) }
    }

    fun updateEditableCoverLetter(text: String) {
        _uiState.update { it.copy(tailorState = it.tailorState.copy(editableCoverLetter = text)) }
    }

    fun runOneClickTailor() {
        val state = _uiState.value
        val tState = state.tailorState
        if (tState.jobDetailsInput.isBlank()) {
            showMessage("Paste the job details and requirements in the form to tailor.")
            return
        }
        val tierLimit = state.userSlice.membershipTier.monthlyTailorLimit
        if (tierLimit != null && state.userSlice.tailorsUsedThisMonth >= tierLimit) {
            showMessage("Silver Mode monthly limit (2 tailored CVs) reached. Upgrade to Gold for unlimited.")
            openMembershipSheet()
            return
        }

        val activeResume = if (state.profileState.hasProfileData) {
            state.profileState.resumeData
        } else {
            showMessage("Tip: Upload your CV in Profile for personalized tailoring. Using your profile context.")
            state.profileState.resumeData
        }
        val verifiedExp = ExperienceCalculator.calculateVerifiedExperience(activeResume.experience)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    tailorState = it.tailorState.copy(
                        isGenerating = true,
                        currentStage = TailorStage.EXTRACTING_KEYWORDS,
                        completedStages = emptySet(),
                        errorMessage = null
                    )
                )
            }
            try {
                val result = aiRepository.tailorApplication(
                    request = TailorRequest(
                        jobDetailsInput = tState.jobDetailsInput,
                        tone = tState.coverLetterTone
                    ),
                    resume = activeResume,
                    verifiedExperience = verifiedExp,
                    membershipTier = state.userSlice.membershipTier,
                    onStageProgress = { stage ->
                        _uiState.update { cur ->
                            val done = TailorStage.entries.filter { it.stepIndex < stage.stepIndex }.toSet()
                            cur.copy(
                                tailorState = cur.tailorState.copy(
                                    currentStage = stage,
                                    completedStages = done
                                )
                            )
                        }
                    }
                )
                result.fold(
                    onSuccess = { pkg ->
                        val pkgWithTemplate = pkg.copy(templateStyle = _uiState.value.tailorState.selectedTemplate)
                        _uiState.update { cur ->
                            cur.copy(
                                userSlice = cur.userSlice.copy(
                                    tailorsUsedThisMonth = cur.userSlice.tailorsUsedThisMonth + 1
                                ),
                                tailorState = cur.tailorState.copy(
                                    isGenerating = false,
                                    currentStage = null,
                                    completedStages = TailorStage.entries.toSet(),
                                    tailoredPackage = pkgWithTemplate,
                                    editableCoverLetter = pkgWithTemplate.coverLetter
                                ),
                                liveAtsAudit = pkgWithTemplate.atsAudit
                            )
                        }
                        firestoreRepository.incrementTailorUsage(currentUserId)
                            .onFailure { err ->
                                _uiState.update {
                                    it.copy(syncError = err.localizedMessage ?: "Failed to update tailor usage.")
                                }
                            }
                        firestoreRepository.saveAtsMatchInformation(currentUserId, pkg.atsAudit)
                            .onFailure { err ->
                                _uiState.update {
                                    it.copy(syncError = err.localizedMessage ?: "Failed to save ATS audit.")
                                }
                            }
                        notifyAction(
                            title = "Tailored CV Ready (${pkg.atsAudit.overallScore}% ATS)",
                            message = "Created tailored CV, cover letter & STAR statements for ${pkg.jobTitle}.",
                            category = ZapNotificationCategory.TAILOR
                        )
                    },
                    onFailure = { err ->
                        _uiState.update { cur ->
                            cur.copy(
                                tailorState = cur.tailorState.copy(
                                    isGenerating = false,
                                    currentStage = null,
                                    errorMessage = err.localizedMessage ?: "Tailoring failed."
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun regenerateCoverLetterTone(tone: CoverLetterTone) {
        val state = _uiState.value
        val activeResume = state.profileState.resumeData
        val verifiedExp = ExperienceCalculator.calculateVerifiedExperience(activeResume.experience)
        viewModelScope.launch {
            _uiState.update { it.copy(tailorState = it.tailorState.copy(coverLetterTone = tone)) }
            val result = aiRepository.regenerateCoverLetter(
                request = TailorRequest(
                    jobDetailsInput = state.tailorState.jobDetailsInput,
                    tone = tone
                ),
                resume = activeResume,
                verifiedExperience = verifiedExp,
                tone = tone
            )
            result.fold(
                onSuccess = { letter ->
                    _uiState.update {
                        it.copy(
                            tailorState = it.tailorState.copy(
                                editableCoverLetter = letter,
                                tailoredPackage = it.tailorState.tailoredPackage?.copy(
                                    coverLetter = letter,
                                    coverLetterTone = tone
                                )
                            )
                        )
                    }
                    notifyAction(
                        title = "Cover Letter Regenerated",
                        message = "Updated cover letter using ${tone.label} tone.",
                        category = ZapNotificationCategory.TAILOR
                    )
                },
                onFailure = { err ->
                    showMessage(err.localizedMessage ?: "Failed to regenerate cover letter.")
                }
            )
        }
    }

    fun saveCurrentPackageToTracker() {
        val state = _uiState.value
        val pkg = state.tailorState.tailoredPackage ?: return
        val letter = state.tailorState.editableCoverLetter.ifBlank { pkg.coverLetter }
        val starPlain = pkg.starStatements.joinToString("\n\n") { it.toPlainText() }
        val tracked = TrackedApplication(
            id = "app_${UUID.randomUUID().toString().take(8)}",
            jobTitle = pkg.jobTitle,
            companyName = pkg.companyName.ifBlank { "Direct Application" },
            location = pkg.jobLocation.ifBlank { state.profileState.resumeData.contact.location.ifBlank { "Remote" } },
            workMode = "Hybrid",
            salaryRange = "",
            atsScore = pkg.atsAudit.overallScore,
            status = ApplicationStatus.SAVED,
            notes = pkg.verifiedExperienceStatement,
            appliedDate = ExperienceCalculator.todayIsoDate(),
            jobDescription = state.tailorState.jobDetailsInput,
            jobUrl = "",
            templateStyle = state.tailorState.selectedTemplate,
            savedTailoredCvText = pkg.tailoredResumePlainText,
            savedCoverLetterText = letter,
            savedStarText = starPlain,
            missingKeywordsSnapshot = pkg.atsAudit.missingKeywords,
            tailoredPackage = pkg.copy(coverLetter = letter, templateStyle = state.tailorState.selectedTemplate)
        )
        val updated = listOf(tracked) + state.trackerState.applications.filterNot { it.id == tracked.id }
        _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = updated)) }
        persistTrackerToFirestore(updated)
        notifyAction(
            title = "Saved to Tracker & Document Vault",
            message = "Vaulted tailored CV, cover letter & STAR snapshot for \"${tracked.jobTitle}\".",
            category = ZapNotificationCategory.TRACKER
        )
    }

    // --- Upgrade #2: Embedded Streaming Google Gemini Career Coach Chat ---

    fun sendCoachMessage(prompt: String) {
        val cleaned = prompt.trim()
        if (cleaned.isBlank() || _uiState.value.coachState.isSending) return

        val priorHistory = _uiState.value.coachState.messages
        val userMsg = CoachChatMessage(role = ChatRole.USER, content = cleaned)
        val assistantId = UUID.randomUUID().toString()
        val streamingPlaceholder = CoachChatMessage(
            id = assistantId,
            role = ChatRole.ASSISTANT,
            content = "",
            isStreaming = true
        )

        _uiState.update { state ->
            state.copy(
                coachState = state.coachState.copy(
                    messages = state.coachState.messages + userMsg + streamingPlaceholder,
                    isSending = true,
                    errorMessage = null
                )
            )
        }

        val snapshot = _uiState.value
        viewModelScope.launch {
            val result = aiRepository.sendCoachMessageStream(
                userMessage = cleaned,
                history = priorHistory,
                resume = snapshot.profileState.resumeData,
                verifiedExperience = snapshot.profileState.verifiedExperience,
                atsAudit = snapshot.liveAtsAudit,
                currentJobInput = snapshot.tailorState.jobDetailsInput,
                trackedApplications = snapshot.trackerState.applications,
                onDelta = { delta ->
                    _uiState.update { cur ->
                        val updatedMsgs = cur.coachState.messages.map { msg ->
                            if (msg.id == assistantId) msg.copy(content = msg.content + delta) else msg
                        }
                        cur.copy(coachState = cur.coachState.copy(messages = updatedMsgs))
                    }
                }
            )
            result.fold(
                onSuccess = { fullText ->
                    _uiState.update { cur ->
                        val updatedMsgs = cur.coachState.messages.map { msg ->
                            if (msg.id == assistantId) {
                                msg.copy(content = fullText.ifBlank { msg.content }, isStreaming = false)
                            } else {
                                msg
                            }
                        }
                        cur.copy(
                            coachState = cur.coachState.copy(
                                messages = updatedMsgs,
                                isSending = false,
                                errorMessage = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { cur ->
                        val cleanedMsgs = cur.coachState.messages.filterNot {
                            it.id == assistantId && it.content.isBlank()
                        }.map { msg ->
                            if (msg.id == assistantId) msg.copy(isStreaming = false) else msg
                        }
                        cur.copy(
                            coachState = cur.coachState.copy(
                                messages = cleanedMsgs,
                                isSending = false,
                                errorMessage = err.localizedMessage ?: "Gemini Career Coach request failed."
                            )
                        )
                    }
                }
            )
        }
    }

    fun askCoachWithPrompt(prompt: String) {
        _uiState.update { it.copy(activeDestination = AppDestination.COACH) }
        sendCoachMessage(prompt)
    }

    fun clearCoachChat() {
        _uiState.update { it.copy(coachState = CoachUiState()) }
        showMessage("Started a fresh Gemini Career Coach conversation.")
    }

    // --- Jobs & Recruitment Agencies Actions (Internet Required) ---

    fun updateJobSearchQuery(role: String? = null, location: String? = null) {
        _uiState.update { state ->
            state.copy(
                jobsState = state.jobsState.copy(
                    roleQuery = role ?: state.jobsState.roleQuery,
                    locationQuery = location ?: state.jobsState.locationQuery
                )
            )
        }
    }

    fun selectJobsSubTab(subTab: JobsSubTab) {
        _uiState.update { it.copy(jobsState = it.jobsState.copy(selectedSubTab = subTab)) }
    }

    fun selectWorkModeFilter(workMode: WorkMode) {
        _uiState.update { it.copy(jobsState = it.jobsState.copy(workModeFilter = workMode)) }
    }

    fun searchJobs() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(jobsState = it.jobsState.copy(isSearching = true, errorMessage = null)) }
            try {
                val res = aiRepository.searchMatchingJobs(
                    roleQuery = state.jobsState.roleQuery,
                    locationQuery = state.jobsState.locationQuery,
                    resume = if (state.profileState.hasProfileData) state.profileState.resumeData else null,
                    verifiedExperience = state.profileState.verifiedExperience
                )
                res.fold(
                    onSuccess = { data ->
                        _uiState.update {
                            it.copy(
                                jobsState = it.jobsState.copy(
                                    isSearching = false,
                                    jobs = data.jobs,
                                    agencies = data.recruitmentAgencies,
                                    errorMessage = null
                                )
                            )
                        }
                        val activeAlerts = _uiState.value.jobsState.savedAlerts.filter { it.enabled }
                        val alertMatches = if (activeAlerts.isNotEmpty()) {
                            data.jobs.count { job ->
                                activeAlerts.any { alert ->
                                    job.matchScore >= alert.minMatchScore &&
                                        (alert.workMode == WorkMode.ALL || job.workMode == alert.workMode)
                                }
                            }
                        } else {
                            0
                        }
                        val alertSuffix = if (alertMatches > 0) " ($alertMatches match your saved alerts!)" else ""
                        notifyAction(
                            title = "Jobs & Agencies Loaded",
                            message = "Found ${data.jobs.size} direct roles and ${data.recruitmentAgencies.size} agencies$alertSuffix.",
                            category = ZapNotificationCategory.JOBS
                        )
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                jobsState = it.jobsState.copy(
                                    isSearching = false,
                                    errorMessage = err.localizedMessage ?: "Job search failed. Check your internet connection."
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    // --- Upgrade #5: Bookmark Roles & Saved Job Alerts ---

    fun bookmarkJobToTracker(job: DirectJobRole) {
        val state = _uiState.value
        if (state.jobsState.bookmarkedJobIds.contains(job.id)) {
            showMessage("${job.title} is already bookmarked in your Tracker.")
            return
        }
        val combinedDetails = buildString {
            appendLine("Role: ${job.title}")
            appendLine("Company: ${job.company}")
            appendLine("Location: ${job.location} (${job.workMode.label})")
            if (job.salaryRange.isNotBlank()) appendLine("Compensation: ${job.salaryRange}")
            if (job.matchedSkills.isNotEmpty()) appendLine("Key Skills: ${job.matchedSkills.joinToString(", ")}")
            appendLine()
            append(job.description)
        }.trim()

        val tracked = TrackedApplication(
            id = "app_${UUID.randomUUID().toString().take(8)}",
            jobTitle = job.title,
            companyName = job.company,
            location = job.location,
            workMode = job.workMode.label,
            salaryRange = job.salaryRange,
            atsScore = job.matchScore,
            status = ApplicationStatus.SAVED,
            notes = "Bookmarked from Direct Jobs (${job.matchScore}% match).",
            appliedDate = ExperienceCalculator.todayIsoDate(),
            jobDescription = combinedDetails,
            jobUrl = job.companyCareersUrl
        )
        val updatedApps = listOf(tracked) + state.trackerState.applications
        _uiState.update { cur ->
            cur.copy(
                jobsState = cur.jobsState.copy(bookmarkedJobIds = cur.jobsState.bookmarkedJobIds + job.id),
                trackerState = cur.trackerState.copy(applications = updatedApps)
            )
        }
        persistTrackerToFirestore(updatedApps)
        notifyAction(
            title = "Role Bookmarked to Tracker",
            message = "Saved ${job.title} at ${job.company} (${job.matchScore}% match).",
            category = ZapNotificationCategory.JOBS
        )
    }

    fun createJobAlert() {
        val jState = _uiState.value.jobsState
        val role = jState.roleQuery.trim().ifBlank {
            _uiState.value.profileState.resumeData.experience.firstOrNull()?.role.orEmpty().ifBlank { "Software Engineer" }
        }
        val loc = jState.locationQuery.trim().ifBlank {
            _uiState.value.profileState.resumeData.contact.location.ifBlank { "Remote" }
        }
        val alert = SavedJobAlert(
            roleQuery = role,
            locationQuery = loc,
            workMode = jState.workModeFilter,
            minMatchScore = 75,
            enabled = true,
            createdDate = ExperienceCalculator.todayIsoDate()
        )
        val updated = (listOf(alert) + jState.savedAlerts).take(20)
        _uiState.update { it.copy(jobsState = it.jobsState.copy(savedAlerts = updated)) }
        persistJobAlertsToFirestore(updated)
        notifyAction(
            title = "Job Alert Saved",
            message = "Tracking \"$role\" in $loc (${alert.workMode.label}, ≥75% match).",
            category = ZapNotificationCategory.JOBS
        )
    }

    fun toggleJobAlert(alertId: String) {
        val updated = _uiState.value.jobsState.savedAlerts.map { alert ->
            if (alert.id == alertId) alert.copy(enabled = !alert.enabled) else alert
        }
        _uiState.update { it.copy(jobsState = it.jobsState.copy(savedAlerts = updated)) }
        persistJobAlertsToFirestore(updated)
    }

    fun deleteJobAlert(alertId: String) {
        val updated = _uiState.value.jobsState.savedAlerts.filterNot { it.id == alertId }
        _uiState.update { it.copy(jobsState = it.jobsState.copy(savedAlerts = updated)) }
        persistJobAlertsToFirestore(updated)
        showMessage("Job alert deleted.")
    }

    fun applyJobAlert(alert: SavedJobAlert) {
        _uiState.update { state ->
            state.copy(
                jobsState = state.jobsState.copy(
                    roleQuery = alert.roleQuery,
                    locationQuery = alert.locationQuery,
                    workModeFilter = alert.workMode,
                    selectedSubTab = JobsSubTab.DIRECT_ROLES
                )
            )
        }
        searchJobs()
    }

    private fun persistJobAlertsToFirestore(alerts: List<SavedJobAlert>) {
        viewModelScope.launch {
            firestoreRepository.saveJobAlerts(currentUserId, alerts)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(syncError = err.localizedMessage ?: "Failed to sync saved job alerts.")
                    }
                }
        }
    }

    fun tailorWithZapFromJob(job: DirectJobRole) {
        val combinedDetails = buildString {
            appendLine("Role: ${job.title}")
            appendLine("Company: ${job.company}")
            appendLine("Location: ${job.location} (${job.workMode.label})")
            if (job.salaryRange.isNotBlank()) appendLine("Compensation: ${job.salaryRange}")
            if (job.matchedSkills.isNotEmpty()) appendLine("Key Skills: ${job.matchedSkills.joinToString(", ")}")
            appendLine()
            append(job.description)
        }.trim()

        _uiState.update { state ->
            state.copy(
                activeDestination = AppDestination.TAILOR,
                tailorState = state.tailorState.copy(
                    jobDetailsInput = combinedDetails,
                    selectedOutputTab = TailorOutputTab.TAILORED_CV,
                    errorMessage = null
                )
            )
        }
        recomputeLiveAtsAudit(persist = false)
        notifyAction(
            title = "Job Loaded in Tailor Studio",
            message = "Pre-filled Tailor Studio for ${job.title} at ${job.company}.",
            category = ZapNotificationCategory.TAILOR
        )
    }

    // --- Tracker Actions ---

    private fun persistTrackerToFirestore(applications: List<TrackedApplication>) {
        viewModelScope.launch {
            firestoreRepository.saveTrackerInformation(currentUserId, applications)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(syncError = err.localizedMessage ?: "Failed to sync application tracker.")
                    }
                }
        }
    }

    fun updateTrackerSearch(query: String) {
        _uiState.update { it.copy(trackerState = it.trackerState.copy(searchQuery = query)) }
    }

    fun selectTrackerStatusFilter(status: ApplicationStatus?) {
        _uiState.update { it.copy(trackerState = it.trackerState.copy(statusFilter = status)) }
    }

    fun updateTrackedApplicationStatus(id: String, status: ApplicationStatus) {
        val targetTitle = _uiState.value.trackerState.applications.firstOrNull { it.id == id }?.jobTitle ?: "Application"
        val updated = _uiState.value.trackerState.applications.map { app ->
            if (app.id == id) app.copy(status = status) else app
        }
        _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = updated)) }
        persistTrackerToFirestore(updated)
        notifyAction(
            title = "Pipeline Status Updated",
            message = "$targetTitle moved to ${status.label}.",
            category = ZapNotificationCategory.TRACKER
        )
    }

    fun updateTrackedApplicationNotes(id: String, notes: String) {
        val targetTitle = _uiState.value.trackerState.applications.firstOrNull { it.id == id }?.jobTitle ?: "Application"
        val updated = _uiState.value.trackerState.applications.map { app ->
            if (app.id == id) app.copy(notes = notes) else app
        }
        _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = updated)) }
        persistTrackerToFirestore(updated)
        notifyAction(
            title = "Tracker Notes Saved",
            message = "Updated notes for $targetTitle.",
            category = ZapNotificationCategory.TRACKER
        )
    }

    fun deleteTrackedApplication(id: String) {
        val targetTitle = _uiState.value.trackerState.applications.firstOrNull { it.id == id }?.jobTitle ?: "Application"
        val updated = _uiState.value.trackerState.applications.filterNot { it.id == id }
        _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = updated)) }
        persistTrackerToFirestore(updated)
        notifyAction(
            title = "Application Removed",
            message = "Removed $targetTitle from your pipeline.",
            category = ZapNotificationCategory.TRACKER
        )
    }

    fun reopenApplicationInTailor(app: TrackedApplication) {
        val combined = app.jobDescription.ifBlank {
            listOf(app.jobTitle, app.companyName, app.location).filter { it.isNotBlank() }.joinToString(" • ")
        }
        _uiState.update { state ->
            state.copy(
                activeDestination = AppDestination.TAILOR,
                tailorState = state.tailorState.copy(
                    jobDetailsInput = combined,
                    tailoredPackage = app.tailoredPackage,
                    editableCoverLetter = app.tailoredPackage?.coverLetter.orEmpty(),
                    selectedOutputTab = TailorOutputTab.TAILORED_CV
                )
            )
        }
        showMessage("Opened ${app.jobTitle} in Tailor Studio.")
    }

    // --- Upgrade #7 & #8: Follow-Up Reminders, Gemini Outreach & Application Document Vault ---

    fun scheduleFollowUp(appId: String, daysFromNow: Int?) {
        val targetDate = if (daysFromNow == null) {
            ""
        } else {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, daysFromNow)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
        val targetTitle = _uiState.value.trackerState.applications.firstOrNull { it.id == appId }?.jobTitle ?: "Application"
        val updated = _uiState.value.trackerState.applications.map { app ->
            if (app.id == appId) app.copy(followUpDate = targetDate) else app
        }
        _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = updated)) }
        persistTrackerToFirestore(updated)
        if (targetDate.isBlank()) {
            showMessage("Cleared follow-up reminder for $targetTitle.")
        } else {
            notifyAction(
                title = "Follow-Up Scheduled ($targetDate)",
                message = "Reminder set for $targetTitle in $daysFromNow days.",
                category = ZapNotificationCategory.TRACKER
            )
        }
    }

    fun openOutreachDialog(app: TrackedApplication) {
        _uiState.update { state ->
            state.copy(
                trackerState = state.trackerState.copy(
                    outreachState = OutreachUiState(targetApp = app)
                )
            )
        }
    }

    fun generateOutreach(type: OutreachType, recipientName: String, extraContext: String) {
        val target = _uiState.value.trackerState.outreachState.targetApp ?: return
        val profile = _uiState.value.profileState
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    trackerState = state.trackerState.copy(
                        outreachState = state.trackerState.outreachState.copy(isLoading = true, errorMessage = null)
                    )
                )
            }
            val result = aiRepository.generateOutreachMessage(
                type = type,
                jobTitle = target.jobTitle,
                companyName = target.companyName,
                recipientName = recipientName,
                resume = profile.resumeData,
                verifiedExperience = profile.verifiedExperience,
                extraContext = extraContext
            )
            result.fold(
                onSuccess = { msg ->
                    _uiState.update { state ->
                        state.copy(
                            trackerState = state.trackerState.copy(
                                outreachState = state.trackerState.outreachState.copy(
                                    isLoading = false,
                                    result = msg,
                                    errorMessage = null
                                )
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            trackerState = state.trackerState.copy(
                                outreachState = state.trackerState.outreachState.copy(
                                    isLoading = false,
                                    errorMessage = err.localizedMessage ?: "Failed to draft outreach message."
                                )
                            )
                        )
                    }
                }
            )
        }
    }

    fun dismissOutreachDialog() {
        _uiState.update { state ->
            state.copy(trackerState = state.trackerState.copy(outreachState = OutreachUiState()))
        }
    }

    fun openVaultDialog(app: TrackedApplication) {
        _uiState.update { state ->
            state.copy(trackerState = state.trackerState.copy(vaultPreviewApp = app))
        }
    }

    fun dismissVaultDialog() {
        _uiState.update { state ->
            state.copy(trackerState = state.trackerState.copy(vaultPreviewApp = null))
        }
    }

    // --- Upgrade #6: Gemini AI Interview Prep & Mock Q&A ---

    fun openInterviewPrepForApp(app: TrackedApplication) {
        _uiState.update { state ->
            state.copy(
                activeDestination = AppDestination.INTERVIEW_PREP,
                interviewPrepState = InterviewPrepUiState(
                    targetJobTitle = app.jobTitle,
                    targetCompany = app.companyName,
                    targetJobDescription = app.jobDescription
                )
            )
        }
        generateInterviewPrepQuestions()
    }

    fun updateInterviewPrepTarget(title: String, company: String, description: String) {
        _uiState.update { state ->
            state.copy(
                interviewPrepState = state.interviewPrepState.copy(
                    targetJobTitle = title,
                    targetCompany = company,
                    targetJobDescription = description,
                    errorMessage = null
                )
            )
        }
    }

    fun generateInterviewPrepQuestions() {
        val prep = _uiState.value.interviewPrepState
        val title = prep.targetJobTitle.trim().ifBlank {
            _uiState.value.tailorState.tailoredPackage?.jobTitle.orEmpty()
                .ifBlank { _uiState.value.profileState.resumeData.experience.firstOrNull()?.role.orEmpty() }
                .ifBlank { "Software Engineer" }
        }
        val company = prep.targetCompany.trim().ifBlank {
            _uiState.value.tailorState.tailoredPackage?.companyName.orEmpty().ifBlank { "Target Employer" }
        }
        val desc = prep.targetJobDescription.trim().ifBlank { _uiState.value.tailorState.jobDetailsInput }
        val profile = _uiState.value.profileState

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    interviewPrepState = state.interviewPrepState.copy(
                        targetJobTitle = title,
                        targetCompany = company,
                        targetJobDescription = desc,
                        isGenerating = true,
                        errorMessage = null
                    )
                )
            }
            val res = aiRepository.generateInterviewPrep(
                jobTitle = title,
                companyName = company,
                jobDescription = desc,
                resume = profile.resumeData,
                verifiedExperience = profile.verifiedExperience
            )
            res.fold(
                onSuccess = { qs ->
                    _uiState.update { state ->
                        state.copy(
                            interviewPrepState = state.interviewPrepState.copy(
                                isGenerating = false,
                                questions = qs,
                                errorMessage = null
                            )
                        )
                    }
                    notifyAction(
                        title = "Interview Prep Ready",
                        message = "Generated ${qs.size} custom questions for $title at $company.",
                        category = ZapNotificationCategory.TAILOR
                    )
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            interviewPrepState = state.interviewPrepState.copy(
                                isGenerating = false,
                                errorMessage = err.localizedMessage ?: "Failed to generate interview questions."
                            )
                        )
                    }
                }
            )
        }
    }

    fun updateInterviewDraftAnswer(questionId: String, draft: String) {
        _uiState.update { state ->
            state.copy(
                interviewPrepState = state.interviewPrepState.copy(
                    questions = state.interviewPrepState.questions.map { q ->
                        if (q.id == questionId) q.copy(userDraftAnswer = draft) else q
                    }
                )
            )
        }
    }

    fun evaluateInterviewAnswer(questionId: String) {
        val prep = _uiState.value.interviewPrepState
        val targetQ = prep.questions.firstOrNull { it.id == questionId } ?: return
        if (targetQ.userDraftAnswer.isBlank()) {
            showMessage("Type your practice answer first to get Gemini scoring.")
            return
        }
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    interviewPrepState = state.interviewPrepState.copy(
                        evaluatingQuestionId = questionId,
                        errorMessage = null
                    )
                )
            }
            val res = aiRepository.evaluateMockAnswer(
                question = targetQ.question,
                jobTitle = prep.targetJobTitle.ifBlank { "Target Role" },
                userAnswer = targetQ.userDraftAnswer,
                resume = _uiState.value.profileState.resumeData
            )
            res.fold(
                onSuccess = { fb ->
                    val summary = buildString {
                        if (fb.strengths.isNotEmpty()) {
                            appendLine("Strengths:")
                            fb.strengths.forEach { appendLine("• $it") }
                        }
                        if (fb.improvements.isNotEmpty()) {
                            appendLine("To Improve:")
                            fb.improvements.forEach { appendLine("• $it") }
                        }
                    }.trim()
                    _uiState.update { state ->
                        state.copy(
                            interviewPrepState = state.interviewPrepState.copy(
                                evaluatingQuestionId = null,
                                questions = state.interviewPrepState.questions.map { q ->
                                    if (q.id == questionId) {
                                        q.copy(
                                            aiFeedbackScore = fb.score,
                                            aiFeedbackText = summary,
                                            aiImprovedAnswer = fb.refinedAnswer
                                        )
                                    } else {
                                        q
                                    }
                                }
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            interviewPrepState = state.interviewPrepState.copy(
                                evaluatingQuestionId = null,
                                errorMessage = err.localizedMessage ?: "Unable to score answer."
                            )
                        )
                    }
                }
            )
        }
    }

    // --- Live ATS Audit Computation ---

    private fun recomputeLiveAtsAudit(persist: Boolean = false) {
        val state = _uiState.value
        val existingPkgAudit = state.tailorState.tailoredPackage?.atsAudit
        if (existingPkgAudit != null && state.tailorState.jobDetailsInput.isNotBlank()) {
            val skills = state.profileState.resumeData.skills.allSkills
            val matched = existingPkgAudit.matchedKeywords + existingPkgAudit.missingKeywords.filter { m ->
                skills.any { it.equals(m, ignoreCase = true) }
            }
            val missing = existingPkgAudit.missingKeywords.filterNot { m ->
                skills.any { it.equals(m, ignoreCase = true) }
            }
            val ratio = matched.size.toDouble() / (matched.size + missing.size).coerceAtLeast(1).toDouble()
            val updatedScore = (58 + ratio * 38).toInt().coerceIn(45, 98)
            val updatedAudit = existingPkgAudit.copy(
                overallScore = updatedScore,
                matchedKeywords = matched.distinct(),
                missingKeywords = missing.distinct()
            )
            _uiState.update { it.copy(liveAtsAudit = updatedAudit) }
            if (persist) {
                viewModelScope.launch {
                    firestoreRepository.saveAtsMatchInformation(currentUserId, updatedAudit)
                }
            }
            return
        }

        val resume = state.profileState.resumeData
        val jd = state.tailorState.jobDetailsInput
        val benchmarkKeywords = if (jd.isNotBlank()) {
            listOf(
                "Kotlin", "Jetpack Compose", "Android", "TypeScript", "React",
                "SQL", "REST API", "CI/CD", "System Design", "Testing", "Architecture"
            ).filter { jd.contains(it, ignoreCase = true) }
                .ifEmpty { listOf("System Design", "REST API", "Testing", "Agile", "Architecture", "CI/CD") }
        } else {
            listOf("Kotlin", "Jetpack Compose", "REST API", "SQL", "System Design", "CI/CD", "Testing", "Agile")
        }

        val skills = resume.skills.allSkills
        val matched = benchmarkKeywords.filter { kw ->
            skills.any { it.equals(kw, ignoreCase = true) } || resume.summary.contains(kw, ignoreCase = true)
        }
        val missing = benchmarkKeywords.filterNot { matched.contains(it) }
        val ratio = matched.size.toDouble() / benchmarkKeywords.size.coerceAtLeast(1).toDouble()
        val overall = if (state.profileState.hasProfileData) (54 + ratio * 42).toInt().coerceIn(48, 96) else 42

        val hasContact = resume.contact.fullName.isNotBlank() && resume.contact.email.isNotBlank()
        val hasMetrics = resume.experience.any { exp ->
            exp.achievements.any { Regex("""\d+%|\d+\+|£|\$""").containsMatchIn(it) }
        }

        val computedAudit = AtsAuditReport(
            overallScore = overall,
            formattingIntegrityScore = if (hasContact && resume.experience.isNotEmpty()) 93 else 68,
            impactVerbsScore = if (hasMetrics) 86 else if (resume.experience.isNotEmpty()) 72 else 48,
            keywordDensityPercent = (matched.size * 0.7).coerceIn(0.8, 6.5),
            matchedKeywords = matched,
            missingKeywords = missing,
            complianceChecklist = listOf(
                ComplianceCheckItem("Standard Section Headings", true, "ATS-friendly headings active."),
                ComplianceCheckItem("Keyword Density", matched.size >= 3, "${matched.size} target keywords matched."),
                ComplianceCheckItem("Quantified Impact Verbs", hasMetrics, if (hasMetrics) "Quantified metrics detected." else "Include % or scale metrics in bullets."),
                ComplianceCheckItem("Clean Parsable Contact Block", hasContact, if (hasContact) "Contact header complete." else "Add full name and email in Profile.")
            ),
            recommendations = listOf(
                if (missing.isNotEmpty()) "Tap any missing keyword below to add it to your Master Technical Skills." else "Strong keyword coverage across your profile.",
                "Run 1-Click Tailor Studio on a target job description for role-specific STAR mapping."
            )
        )
        _uiState.update { it.copy(liveAtsAudit = computedAudit) }
        if (persist) {
            viewModelScope.launch {
                firestoreRepository.saveAtsMatchInformation(currentUserId, computedAudit)
            }
        }
    }
}
