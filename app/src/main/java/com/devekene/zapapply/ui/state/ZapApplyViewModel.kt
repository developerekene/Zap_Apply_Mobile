package com.devekene.zapapply.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devekene.zapapply.data.ai.AiRepository
import com.devekene.zapapply.data.ai.PlaceholderAiRepository
import com.devekene.zapapply.data.local.UserPreferencesDataStore
import com.devekene.zapapply.data.local.ZapApplyDatabase
import com.devekene.zapapply.data.local.ZapApplyRepository
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.ResumeDensity
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.domain.util.DocumentTextExtractor
import com.devekene.zapapply.domain.util.ExperienceCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class ZapApplyViewModel(application: Application) : AndroidViewModel(application) {

    private val userDataStore = UserPreferencesDataStore(application)
    private val repository = ZapApplyRepository(ZapApplyDatabase.getInstance(application).zapApplyDao())
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    private val _uiState = MutableStateFlow(
        ZapApplyRootUiState(isDemoAiMode = aiRepository.isDemoMode)
    )
    val uiState: StateFlow<ZapApplyRootUiState> = _uiState.asStateFlow()

    init {
        observeUserSlice()
        observeMasterProfile()
        observeTrackedApplications()
        performInitialJobSearch()
        recomputeLiveAtsAudit()
    }

    private fun observeUserSlice() {
        viewModelScope.launch {
            userDataStore.userSliceFlow.collect { user ->
                _uiState.update { it.copy(userSlice = user) }
            }
        }
    }

    private fun observeMasterProfile() {
        viewModelScope.launch {
            repository.masterProfileFlow.collect { stored ->
                val resume = stored?.resumeData ?: ResumeData()
                val verified = ExperienceCalculator.calculateVerifiedExperience(resume.experience)
                _uiState.update { state ->
                    val roleHint = state.jobsState.roleQuery.ifBlank {
                        resume.experience.firstOrNull()?.role.orEmpty()
                    }
                    val locHint = state.jobsState.locationQuery.ifBlank {
                        resume.contact.location.orEmpty()
                    }
                    state.copy(
                        profileState = state.profileState.copy(
                            resumeData = resume,
                            attachment = stored?.attachment,
                            rawCvText = stored?.rawCvText.orEmpty(),
                            verifiedExperience = verified
                        ),
                        jobsState = state.jobsState.copy(
                            roleQuery = roleHint,
                            locationQuery = locHint
                        )
                    )
                }
                recomputeLiveAtsAudit()
            }
        }
    }

    private fun observeTrackedApplications() {
        viewModelScope.launch {
            repository.trackedApplicationsFlow.collect { apps ->
                _uiState.update { it.copy(trackerState = it.trackerState.copy(applications = apps)) }
            }
        }
    }

    private fun performInitialJobSearch() {
        viewModelScope.launch {
            val state = _uiState.value
            val res = aiRepository.searchMatchingJobs(
                roleQuery = state.jobsState.roleQuery.ifBlank { "Senior Software Engineer" },
                locationQuery = state.jobsState.locationQuery.ifBlank { "London, UK" },
                resume = if (state.profileState.hasProfileData) state.profileState.resumeData else null,
                verifiedExperience = state.profileState.verifiedExperience
            )
            res.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        jobsState = it.jobsState.copy(
                            jobs = result.jobs,
                            agencies = result.recruitmentAgencies,
                            isSearching = false
                        )
                    )
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun handleDeepLink(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        when {
            uriString.contains("://auth") -> openAuthSheet(AuthMode.LOGIN)
            uriString.contains("://membership") -> openMembershipSheet()
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // --- Auth & Membership Actions ---

    fun openAuthSheet(mode: AuthMode) {
        _uiState.update { it.copy(authSheetMode = mode) }
    }

    fun closeAuthSheet() {
        _uiState.update { it.copy(authSheetMode = null) }
    }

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
        viewModelScope.launch {
            userDataStore.updateMembershipTier(tier)
            _uiState.update {
                it.copy(
                    showMembershipSheet = false,
                    pendingCheckoutTier = null,
                    snackbarMessage = "${tier.displayName} activated!"
                )
            }
        }
    }

    fun loginWithEmail(email: String, password: String) {
        if (email.isBlank() || !email.contains("@")) {
            showMessage("Please enter a valid email address.")
            return
        }
        if (password.length < 6) {
            showMessage("Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.userSlice
            val derivedName = email.substringBefore("@").replace('.', ' ')
                .split(" ")
                .filter { it.isNotBlank() }
            val firstName = current.firstName.ifBlank {
                derivedName.getOrNull(0)?.replaceFirstChar { it.titlecase(Locale.US) } ?: "Candidate"
            }
            val lastName = current.lastName.ifBlank {
                derivedName.getOrNull(1)?.replaceFirstChar { it.titlecase(Locale.US) } ?: "User"
            }
            userDataStore.loginUser(
                email = email,
                firstName = firstName,
                lastName = lastName,
                provider = AuthProvider.EMAIL
            )
            _uiState.update {
                it.copy(
                    authSheetMode = null,
                    snackbarMessage = "Welcome back, $firstName!"
                )
            }
        }
    }

    fun signupWithEmail(
        firstName: String,
        lastName: String,
        email: String,
        registrationDate: String
    ) {
        viewModelScope.launch {
            userDataStore.signupUser(
                firstName = firstName,
                lastName = lastName,
                email = email,
                registrationDate = registrationDate,
                provider = AuthProvider.EMAIL
            )
            _uiState.update {
                it.copy(
                    authSheetMode = null,
                    snackbarMessage = "Account created for $firstName $lastName!"
                )
            }
        }
    }

    fun socialAuth(provider: AuthProvider) {
        viewModelScope.launch {
            val defaultEmail = when (provider) {
                AuthProvider.GOOGLE -> "candidate.google@gmail.com"
                AuthProvider.FACEBOOK -> "candidate.fb@facebook.com"
                AuthProvider.EMAIL -> "candidate@zapapply.app"
            }
            userDataStore.loginUser(
                email = defaultEmail,
                firstName = "Alex",
                lastName = "Morgan",
                provider = provider
            )
            _uiState.update {
                it.copy(
                    authSheetMode = null,
                    snackbarMessage = "Signed in locally with ${provider.label} (Demo Profile)"
                )
            }
        }
    }

    fun logoutUser() {
        viewModelScope.launch {
            userDataStore.logoutUser()
            _uiState.update {
                it.copy(
                    showAccountDetailsSheet = false,
                    snackbarMessage = "You have been logged out."
                )
            }
        }
    }

    // --- Profile & CV Parser Actions ---

    fun importCvFromUri(uri: Uri) {
        if (!_uiState.value.userSlice.isAuthenticated) {
            openAuthSheet(AuthMode.LOGIN)
            showMessage("Please log in or sign up to upload your CV.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(profileState = it.profileState.copy(isParsing = true, errorMessage = null)) }
            try {
                val extraction = withContext(Dispatchers.IO) {
                    DocumentTextExtractor.extractFromUri(getApplication(), uri)
                }
                extraction.fold(
                    onSuccess = { doc ->
                        val parsed = aiRepository.parseResume(
                            rawText = doc.extractedText,
                            fileName = doc.fileName,
                            mimeType = doc.mimeType
                        )
                        parsed.fold(
                            onSuccess = { resumeData ->
                                val attachment = CvAttachmentMeta(
                                    fileName = doc.fileName,
                                    uploadDate = ExperienceCalculator.todayIsoDate(),
                                    fileSize = doc.fileSizeFormatted,
                                    mimeType = doc.mimeType
                                )
                                repository.saveMasterProfile(resumeData, attachment, doc.extractedText)
                                _uiState.update {
                                    it.copy(
                                        profileState = it.profileState.copy(isParsing = false),
                                        snackbarMessage = "CV imported and structured into Master Profile."
                                    )
                                }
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
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                profileState = it.profileState.copy(
                                    isParsing = false,
                                    errorMessage = err.localizedMessage ?: "Could not read selected file."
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

    fun importCvFromRawText(rawText: String) {
        if (!_uiState.value.userSlice.isAuthenticated) {
            openAuthSheet(AuthMode.LOGIN)
            showMessage("Please log in or sign up to import resume text.")
            return
        }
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
                        val attachment = CvAttachmentMeta(
                            fileName = "Pasted_Resume.txt",
                            uploadDate = ExperienceCalculator.todayIsoDate(),
                            fileSize = DocumentTextExtractor.formatFileSize(rawText.toByteArray().size.toLong()),
                            mimeType = "text/plain"
                        )
                        repository.saveMasterProfile(resumeData, attachment, rawText)
                        _uiState.update {
                            it.copy(
                                profileState = it.profileState.copy(isParsing = false),
                                snackbarMessage = "Resume text parsed into Master Profile."
                            )
                        }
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
        if (!_uiState.value.userSlice.isAuthenticated) {
            openAuthSheet(AuthMode.LOGIN)
            showMessage("Please log in or sign up to load a CV into your vault.")
            return
        }
        viewModelScope.launch {
            val sample = PlaceholderAiRepository.sampleResumeData(_uiState.value.userSlice.fullName)
            val meta = CvAttachmentMeta(
                fileName = "Sample_Software_Engineer_CV.pdf",
                uploadDate = ExperienceCalculator.todayIsoDate(),
                fileSize = "142.0 KB",
                mimeType = "application/pdf"
            )
            repository.saveMasterProfile(sample, meta, sample.summary)
            showMessage("Sample Master Profile loaded.")
        }
    }

    fun removeCvAttachment() {
        viewModelScope.launch {
            val current = _uiState.value.profileState
            repository.saveMasterProfile(current.resumeData, null, current.rawCvText)
            showMessage("Attached CV file removed. Profile data retained.")
        }
    }

    fun clearMasterProfile() {
        viewModelScope.launch {
            repository.clearMasterProfile()
            showMessage("Master Profile cleared.")
        }
    }

    fun updateContactInfo(contact: ContactInfo) {
        viewModelScope.launch {
            val current = _uiState.value.profileState
            repository.saveMasterProfile(
                current.resumeData.copy(contact = contact),
                current.attachment,
                current.rawCvText
            )
            showMessage("Contact details updated.")
        }
    }

    fun updateSummary(summary: String) {
        viewModelScope.launch {
            val current = _uiState.value.profileState
            repository.saveMasterProfile(
                current.resumeData.copy(summary = summary),
                current.attachment,
                current.rawCvText
            )
            showMessage("Summary updated.")
        }
    }

    fun addSkillToMasterTechnical(skill: String) {
        val cleaned = skill.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            val current = _uiState.value.profileState
            val existing = current.resumeData.skills.technical
            if (existing.any { it.equals(cleaned, ignoreCase = true) }) {
                showMessage("$cleaned is already in your technical skills.")
                return@launch
            }
            val updatedSkills = current.resumeData.skills.copy(technical = existing + cleaned)
            repository.saveMasterProfile(
                current.resumeData.copy(skills = updatedSkills),
                current.attachment,
                current.rawCvText
            )
            showMessage("Added \"$cleaned\" to Master Technical Skills.")
        }
    }

    fun exploreMatchingRolesFromProfile() {
        val resume = _uiState.value.profileState.resumeData
        val role = resume.experience.firstOrNull()?.role ?: "Software Engineer"
        val loc = resume.contact.location.ifBlank { "London, UK" }
        _uiState.update {
            it.copy(
                activeTab = MainTab.JOBS,
                jobsState = it.jobsState.copy(roleQuery = role, locationQuery = loc)
            )
        }
        searchJobs()
    }

    // --- 1-Click Tailor Studio Actions ---

    fun updateTailorInputs(
        jobTitle: String? = null,
        companyName: String? = null,
        jobLocation: String? = null,
        jobDescription: String? = null,
        customPrompt: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                tailorState = state.tailorState.copy(
                    jobTitle = jobTitle ?: state.tailorState.jobTitle,
                    companyName = companyName ?: state.tailorState.companyName,
                    jobLocation = jobLocation ?: state.tailorState.jobLocation,
                    jobDescription = jobDescription ?: state.tailorState.jobDescription,
                    customPrompt = customPrompt ?: state.tailorState.customPrompt
                )
            )
        }
        recomputeLiveAtsAudit()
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
        if (tState.jobTitle.isBlank() || tState.jobDescription.isBlank()) {
            showMessage("Enter a Job Title and Job Description to tailor.")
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
            PlaceholderAiRepository.sampleResumeData(state.userSlice.fullName)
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
                        jobTitle = tState.jobTitle,
                        companyName = tState.companyName,
                        jobLocation = tState.jobLocation,
                        jobDescription = tState.jobDescription,
                        customPrompt = tState.customPrompt,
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
                        userDataStore.incrementTailorUsage()
                        _uiState.update { cur ->
                            cur.copy(
                                tailorState = cur.tailorState.copy(
                                    isGenerating = false,
                                    currentStage = null,
                                    completedStages = TailorStage.entries.toSet(),
                                    tailoredPackage = pkg,
                                    editableCoverLetter = pkg.coverLetter
                                ),
                                liveAtsAudit = pkg.atsAudit,
                                snackbarMessage = "Tailored CV, Cover Letter & STAR Statement ready!"
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update { cur ->
                            cur.copy(
                                tailorState = cur.tailorState.copy(
                                    isGenerating = false,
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
        val activeResume = if (state.profileState.hasProfileData) {
            state.profileState.resumeData
        } else {
            PlaceholderAiRepository.sampleResumeData(state.userSlice.fullName)
        }
        val verifiedExp = ExperienceCalculator.calculateVerifiedExperience(activeResume.experience)
        viewModelScope.launch {
            _uiState.update { it.copy(tailorState = it.tailorState.copy(coverLetterTone = tone)) }
            val result = aiRepository.regenerateCoverLetter(
                request = TailorRequest(
                    jobTitle = state.tailorState.jobTitle,
                    companyName = state.tailorState.companyName,
                    jobLocation = state.tailorState.jobLocation,
                    jobDescription = state.tailorState.jobDescription,
                    customPrompt = state.tailorState.customPrompt,
                    tone = tone
                ),
                resume = activeResume,
                verifiedExperience = verifiedExp,
                tone = tone
            )
            result.onSuccess { letter ->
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
            }
        }
    }

    fun saveCurrentPackageToTracker() {
        val state = _uiState.value
        val pkg = state.tailorState.tailoredPackage ?: return
        viewModelScope.launch {
            val tracked = TrackedApplication(
                id = "app_${UUID.randomUUID().toString().take(8)}",
                jobTitle = pkg.jobTitle,
                companyName = pkg.companyName.ifBlank { "Direct Application" },
                location = pkg.jobLocation.ifBlank { state.profileState.resumeData.contact.location.ifBlank { "Remote" } },
                workMode = "Hybrid",
                salaryRange = "",
                atsScore = pkg.atsAudit.overallScore,
                status = ApplicationStatus.SAVED,
                notes = "Tailored with ${pkg.verifiedExperienceStatement} verified experience.",
                appliedDate = ExperienceCalculator.todayIsoDate(),
                jobDescription = state.tailorState.jobDescription,
                jobUrl = "",
                tailoredPackage = pkg.copy(coverLetter = state.tailorState.editableCoverLetter)
            )
            repository.upsertTrackedApplication(tracked)
            showMessage("Saved \"${tracked.jobTitle}\" to Application Tracker!")
        }
    }

    // --- Jobs & Recruitment Agencies Actions ---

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
                                    agencies = data.recruitmentAgencies
                                )
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                jobsState = it.jobsState.copy(
                                    isSearching = false,
                                    errorMessage = err.localizedMessage ?: "Job search failed."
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

    fun tailorWithZapFromJob(job: DirectJobRole) {
        _uiState.update { state ->
            state.copy(
                activeTab = MainTab.TAILOR,
                tailorState = state.tailorState.copy(
                    jobTitle = job.title,
                    companyName = job.company.removeSuffix(" (Sample)"),
                    jobLocation = job.location,
                    jobDescription = job.description,
                    selectedOutputTab = TailorOutputTab.TAILORED_CV
                )
            )
        }
        recomputeLiveAtsAudit()
        showMessage("Pre-filled Tailor Studio for ${job.title}!")
    }

    // --- Tracker Actions ---

    fun updateTrackerSearch(query: String) {
        _uiState.update { it.copy(trackerState = it.trackerState.copy(searchQuery = query)) }
    }

    fun selectTrackerStatusFilter(status: ApplicationStatus?) {
        _uiState.update { it.copy(trackerState = it.trackerState.copy(statusFilter = status)) }
    }

    fun updateTrackedApplicationStatus(id: String, status: ApplicationStatus) {
        viewModelScope.launch {
            repository.updateApplicationStatus(id, status)
        }
    }

    fun updateTrackedApplicationNotes(id: String, notes: String) {
        viewModelScope.launch {
            repository.updateApplicationNotes(id, notes)
            showMessage("Application notes saved.")
        }
    }

    fun deleteTrackedApplication(id: String) {
        viewModelScope.launch {
            repository.deleteTrackedApplication(id)
            showMessage("Application deleted from pipeline.")
        }
    }

    fun reopenApplicationInTailor(app: TrackedApplication) {
        _uiState.update { state ->
            state.copy(
                activeTab = MainTab.TAILOR,
                tailorState = state.tailorState.copy(
                    jobTitle = app.jobTitle,
                    companyName = app.companyName,
                    jobLocation = app.location,
                    jobDescription = app.jobDescription,
                    tailoredPackage = app.tailoredPackage,
                    editableCoverLetter = app.tailoredPackage?.coverLetter.orEmpty(),
                    selectedOutputTab = TailorOutputTab.TAILORED_CV
                )
            )
        }
        showMessage("Opened ${app.jobTitle} in Tailor Studio.")
    }

    // --- Live ATS Audit Computation ---

    private fun recomputeLiveAtsAudit() {
        val state = _uiState.value
        val existingPkgAudit = state.tailorState.tailoredPackage?.atsAudit
        if (existingPkgAudit != null && state.tailorState.jobDescription.isNotBlank()) {
            val skills = state.profileState.resumeData.skills.allSkills
            val matched = existingPkgAudit.matchedKeywords + existingPkgAudit.missingKeywords.filter { m ->
                skills.any { it.equals(m, ignoreCase = true) }
            }
            val missing = existingPkgAudit.missingKeywords.filterNot { m ->
                skills.any { it.equals(m, ignoreCase = true) }
            }
            val ratio = matched.size.toDouble() / (matched.size + missing.size).coerceAtLeast(1).toDouble()
            val updatedScore = (58 + ratio * 38).toInt().coerceIn(45, 98)
            _uiState.update {
                it.copy(
                    liveAtsAudit = existingPkgAudit.copy(
                        overallScore = updatedScore,
                        matchedKeywords = matched.distinct(),
                        missingKeywords = missing.distinct()
                    )
                )
            }
            return
        }

        val resume = state.profileState.resumeData
        val jd = state.tailorState.jobDescription
        val benchmarkKeywords = if (jd.isNotBlank()) {
            listOf(
                "Kotlin", "Jetpack Compose", "Android", "TypeScript", "React",
                "SQL", "REST API", "CI/CD", "System Design", "Testing", "Architecture"
            ).filter { jd.contains(it, ignoreCase = true) || state.tailorState.jobTitle.contains(it, ignoreCase = true) }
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

        _uiState.update {
            it.copy(
                liveAtsAudit = AtsAuditReport(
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
            )
        }
    }
}
