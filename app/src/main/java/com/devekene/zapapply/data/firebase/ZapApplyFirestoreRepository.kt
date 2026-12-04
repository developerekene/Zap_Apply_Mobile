package com.devekene.zapapply.data.firebase

import android.content.Context
import android.util.Log
import com.devekene.zapapply.R
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.StarCriterion
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ZapApplyUserDocument(
    val userSlice: UserSliceState = UserSliceState(),
    val resumeData: ResumeData = ResumeData(),
    val attachment: CvAttachmentMeta? = null,
    val rawCvText: String = "",
    val atsAudit: AtsAuditReport? = null,
    val trackedApplications: List<TrackedApplication> = emptyList()
)

class ZapApplyFirestoreRepository(
    private val db: FirebaseFirestore?,
    private val authOverride: FirebaseAuth? = null
) {
    constructor(context: Context) : this(
        runCatching {
            ensureFirebaseInitialized(context)
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        }.getOrNull()
    )

    private val auth: FirebaseAuth?
        get() = authOverride ?: runCatching { Firebase.auth }.getOrNull()

    private fun requireDb(): FirebaseFirestore =
        db ?: error("Cloud sync is currently unavailable.")

    private fun userDocRef(userId: String) = requireDb().collection("zapApply").document(userId)

    fun observeUserDocument(userId: String): Flow<ZapApplyUserDocument?> = flow {
        if (db == null) {
            emit(null)
            return@flow
        }
        require(userId.isNotBlank()) { "Authenticated userId is required." }
        val docRef = userDocRef(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        parseUserDocument(snapshot)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserDocumentExists(
        userId: String,
        displayName: String,
        email: String,
        avatarUrl: String
    ): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val currentUid = auth?.currentUser?.uid
                ?: error("User must be signed in with Google before accessing Firestore.")
            check(currentUid == userId) { "Signed-in user mismatch." }

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val parts = displayName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
                val firstName = parts.firstOrNull()?.take(100) ?: "Zap"
                val lastName = parts.drop(1).joinToString(" ").take(100).ifBlank { "Member" }
                val payload = mapOf(
                    "userId" to userId,
                    "personalDetails" to buildPersonalDetailsMap(
                        firstName = firstName,
                        lastName = lastName,
                        contact = ContactInfo(
                            fullName = displayName.ifBlank { "$firstName $lastName" },
                            email = email
                        )
                    ),
                    "userInformation" to mapOf(
                        "registrationDate" to ExperienceCalculator.todayIsoDate(),
                        "membershipTier" to MembershipTier.SILVER.id,
                        "provider" to AuthProvider.GOOGLE.id,
                        "avatarUrl" to avatarUrl,
                        "tailorsUsedThisMonth" to 0
                    ),
                    "profileInformation" to buildProfileInformationMap(
                        resume = ResumeData(
                            contact = ContactInfo(
                                fullName = displayName.ifBlank { "$firstName $lastName" },
                                email = email
                            )
                        ),
                        verifiedExp = VerifiedExperience()
                    ),
                    "atsMatchInformation" to buildAtsMatchMap(AtsAuditReport()),
                    "trackerInformation" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalDetails(
        userId: String,
        firstName: String,
        lastName: String,
        contact: ContactInfo
    ): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }
            docRef.update(
                mapOf(
                    "personalDetails" to buildPersonalDetailsMap(firstName, lastName, contact),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMembershipTier(userId: String, tier: MembershipTier): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }
            docRef.update(
                mapOf(
                    "userInformation.membershipTier" to tier.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementTailorUsage(userId: String): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }
            docRef.update(
                mapOf(
                    "userInformation.tailorsUsedThisMonth" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveMasterProfile(
        userId: String,
        resumeData: ResumeData,
        verifiedExperience: VerifiedExperience,
        attachment: CvAttachmentMeta?,
        rawCvText: String
    ): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }

            val updates = mutableMapOf<String, Any>(
                "profileInformation" to buildProfileInformationMap(resumeData, verifiedExperience),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (resumeData.contact.fullName.isNotBlank() || resumeData.contact.email.isNotBlank()) {
                val nameParts = resumeData.contact.fullName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
                val first = nameParts.firstOrNull().orEmpty()
                val last = nameParts.drop(1).joinToString(" ")
                updates["personalDetails"] = buildPersonalDetailsMap(first, last, resumeData.contact)
            }

            if (attachment != null || rawCvText.isNotBlank()) {
                updates["cvInformation"] = mapOf(
                    "fileName" to (attachment?.fileName ?: "").take(255),
                    "uploadDate" to (attachment?.uploadDate ?: ""),
                    "fileSize" to (attachment?.fileSize ?: ""),
                    "mimeType" to (attachment?.mimeType ?: ""),
                    "rawCvText" to rawCvText.take(50_000)
                )
            } else {
                updates["cvInformation"] = FieldValue.delete()
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAtsMatchInformation(userId: String, audit: AtsAuditReport): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }
            docRef.update(
                mapOf(
                    "atsMatchInformation" to buildAtsMatchMap(audit),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTrackerInformation(userId: String, applications: List<TrackedApplication>): Result<Unit> {
        if (db == null) return Result.failure(IllegalStateException("Cloud sync is unavailable."))
        val docRef = userDocRef(userId)
        return try {
            val uid = auth?.currentUser?.uid ?: error("User must be signed in.")
            check(uid == userId) { "Cross-user write blocked." }
            val mapped = applications.take(100).map(::trackedAppToMap)
            docRef.update(
                mapOf(
                    "trackerInformation" to mapped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun buildPersonalDetailsMap(
        firstName: String,
        lastName: String,
        contact: ContactInfo
    ): Map<String, Any> = mapOf(
        "firstName" to firstName.take(100),
        "lastName" to lastName.take(100),
        "email" to contact.email.take(200),
        "phone" to contact.phone,
        "location" to contact.location,
        "address" to contact.address,
        "postCode" to contact.postCode,
        "country" to contact.country,
        "linkedin" to contact.linkedin,
        "github" to contact.github,
        "portfolio" to contact.portfolio
    )

    private fun buildProfileInformationMap(
        resume: ResumeData,
        verifiedExp: VerifiedExperience
    ): Map<String, Any> = mapOf(
        "summary" to resume.summary.take(4000),
        "strengths" to resume.strengths.take(30),
        "experience" to resume.experience.take(40).map { exp ->
            mapOf(
                "id" to exp.id,
                "company" to exp.company,
                "role" to exp.role,
                "location" to exp.location,
                "startDate" to exp.startDate,
                "endDate" to exp.endDate,
                "current" to exp.current,
                "achievements" to exp.achievements
            )
        },
        "skills" to mapOf(
            "technical" to resume.skills.technical,
            "soft" to resume.skills.soft,
            "toolsAndFrameworks" to resume.skills.toolsAndFrameworks,
            "certifications" to resume.skills.certifications
        ),
        "education" to resume.education.take(20).map { edu ->
            mapOf(
                "id" to edu.id,
                "institution" to edu.institution,
                "degree" to edu.degree,
                "fieldOfStudy" to edu.fieldOfStudy,
                "startDate" to edu.startDate,
                "endDate" to edu.endDate,
                "grade" to edu.grade
            )
        },
        "projects" to resume.projects.take(30).map { proj ->
            mapOf(
                "id" to proj.id,
                "name" to proj.name,
                "description" to proj.description,
                "technologies" to proj.technologies,
                "link" to proj.link
            )
        },
        "verifiedExperienceLabel" to verifiedExp.formattedLabel,
        "verifiedExperienceMonths" to verifiedExp.totalMonths
    )

    private fun buildAtsMatchMap(audit: AtsAuditReport): Map<String, Any> = mapOf(
        "overallScore" to audit.overallScore.coerceIn(0, 100),
        "formattingIntegrityScore" to audit.formattingIntegrityScore.coerceIn(0, 100),
        "impactVerbsScore" to audit.impactVerbsScore.coerceIn(0, 100),
        "keywordDensityPercent" to audit.keywordDensityPercent,
        "matchedKeywords" to audit.matchedKeywords.take(50),
        "missingKeywords" to audit.missingKeywords.take(50),
        "complianceChecklist" to audit.complianceChecklist.map { check ->
            mapOf(
                "title" to check.title,
                "passed" to check.passed,
                "detail" to check.detail
            )
        },
        "recommendations" to audit.recommendations
    )

    private fun trackedAppToMap(app: TrackedApplication): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "appId" to app.id,
            "jobTitle" to app.jobTitle,
            "companyName" to app.companyName,
            "location" to app.location,
            "workMode" to app.workMode,
            "salaryRange" to app.salaryRange,
            "atsScore" to app.atsScore,
            "status" to app.status.name,
            "notes" to app.notes,
            "appliedDate" to app.appliedDate,
            "jobDescription" to app.jobDescription.take(15_000),
            "jobUrl" to app.jobUrl
        )
        app.tailoredPackage?.let { pkg ->
            base["tailoredPackage"] = mapOf(
                "jobTitle" to pkg.jobTitle,
                "companyName" to pkg.companyName,
                "jobLocation" to pkg.jobLocation,
                "verifiedExperienceStatement" to pkg.verifiedExperienceStatement,
                "tailoredResumePlainText" to pkg.tailoredResumePlainText.take(20_000),
                "coverLetter" to pkg.coverLetter.take(10_000),
                "coverLetterTone" to pkg.coverLetterTone.name,
                "personalStatementHeader" to pkg.personalStatementHeader,
                "starStatements" to pkg.starStatements.map { st ->
                    mapOf(
                        "id" to st.id,
                        "criterion" to st.criterion,
                        "situation" to st.situation,
                        "task" to st.task,
                        "action" to st.action,
                        "result" to st.result
                    )
                },
                "atsAudit" to buildAtsMatchMap(pkg.atsAudit),
                "interviewQaPrep" to pkg.interviewQaPrep,
                "generatedAt" to pkg.generatedAt
            )
        }
        return base
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseUserDocument(snapshot: DocumentSnapshot): ZapApplyUserDocument {
        val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()

        val pd = data["personalDetails"] as? Map<String, Any?> ?: emptyMap()
        val firstName = (pd["firstName"] as? String).orEmpty()
        val lastName = (pd["lastName"] as? String).orEmpty()
        val email = (pd["email"] as? String).orEmpty()
        val contact = ContactInfo(
            fullName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" "),
            email = email,
            phone = (pd["phone"] as? String).orEmpty(),
            location = (pd["location"] as? String).orEmpty(),
            address = (pd["address"] as? String).orEmpty(),
            postCode = (pd["postCode"] as? String).orEmpty(),
            country = (pd["country"] as? String).orEmpty(),
            linkedin = (pd["linkedin"] as? String).orEmpty(),
            github = (pd["github"] as? String).orEmpty(),
            portfolio = (pd["portfolio"] as? String).orEmpty()
        )

        val ui = data["userInformation"] as? Map<String, Any?> ?: emptyMap()
        val userSlice = UserSliceState(
            isAuthenticated = true,
            firstName = firstName,
            lastName = lastName,
            email = email,
            registrationDate = (ui["registrationDate"] as? String).orEmpty(),
            membershipTier = MembershipTier.fromId(ui["membershipTier"] as? String),
            provider = AuthProvider.fromId(ui["provider"] as? String),
            avatarUrl = (ui["avatarUrl"] as? String).orEmpty(),
            tailorsUsedThisMonth = (ui["tailorsUsedThisMonth"] as? Number)?.toInt() ?: 0
        )

        val cv = data["cvInformation"] as? Map<String, Any?>
        val attachment = if (cv != null && !(cv["fileName"] as? String).isNullOrBlank()) {
            CvAttachmentMeta(
                fileName = (cv["fileName"] as? String).orEmpty(),
                uploadDate = (cv["uploadDate"] as? String).orEmpty(),
                fileSize = (cv["fileSize"] as? String).orEmpty(),
                mimeType = (cv["mimeType"] as? String).orEmpty()
            )
        } else null
        val rawCvText = (cv?.get("rawCvText") as? String).orEmpty()

        val pi = data["profileInformation"] as? Map<String, Any?> ?: emptyMap()
        val strengths = (pi["strengths"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val experienceList = (pi["experience"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            ExperienceItem(
                id = (m["id"] as? String).orEmpty(),
                company = (m["company"] as? String).orEmpty(),
                role = (m["role"] as? String).orEmpty(),
                location = (m["location"] as? String).orEmpty(),
                startDate = (m["startDate"] as? String).orEmpty(),
                endDate = (m["endDate"] as? String).orEmpty(),
                current = (m["current"] as? Boolean) ?: false,
                achievements = (m["achievements"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        } ?: emptyList()

        val skillsMap = pi["skills"] as? Map<String, Any?> ?: emptyMap()
        val skills = SkillsProfile(
            technical = (skillsMap["technical"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            soft = (skillsMap["soft"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            toolsAndFrameworks = (skillsMap["toolsAndFrameworks"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            certifications = (skillsMap["certifications"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )

        val educationList = (pi["education"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            EducationItem(
                id = (m["id"] as? String).orEmpty(),
                institution = (m["institution"] as? String).orEmpty(),
                degree = (m["degree"] as? String).orEmpty(),
                fieldOfStudy = (m["fieldOfStudy"] as? String).orEmpty(),
                startDate = (m["startDate"] as? String).orEmpty(),
                endDate = (m["endDate"] as? String).orEmpty(),
                grade = (m["grade"] as? String).orEmpty()
            )
        } ?: emptyList()

        val projectList = (pi["projects"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            ProjectItem(
                id = (m["id"] as? String).orEmpty(),
                name = (m["name"] as? String).orEmpty(),
                description = (m["description"] as? String).orEmpty(),
                technologies = (m["technologies"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                link = (m["link"] as? String).orEmpty()
            )
        } ?: emptyList()

        val resumeData = ResumeData(
            contact = contact,
            summary = (pi["summary"] as? String).orEmpty(),
            strengths = strengths,
            experience = experienceList,
            skills = skills,
            education = educationList,
            projects = projectList
        )

        val atsMap = data["atsMatchInformation"] as? Map<String, Any?>
        val atsAudit = atsMap?.let { parseAtsAudit(it) }

        val trackerRaw = data["trackerInformation"] as? List<*> ?: emptyList<Any>()
        val trackedApps = trackerRaw.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            parseTrackedApp(m, resumeData)
        }

        return ZapApplyUserDocument(
            userSlice = userSlice,
            resumeData = resumeData,
            attachment = attachment,
            rawCvText = rawCvText,
            atsAudit = atsAudit,
            trackedApplications = trackedApps
        )
    }

    private fun parseAtsAudit(m: Map<String, Any?>): AtsAuditReport {
        val checklist = (m["complianceChecklist"] as? List<*>)?.mapNotNull { item ->
            val c = item as? Map<String, Any?> ?: return@mapNotNull null
            ComplianceCheckItem(
                title = (c["title"] as? String).orEmpty(),
                passed = (c["passed"] as? Boolean) ?: true,
                detail = (c["detail"] as? String).orEmpty()
            )
        } ?: emptyList()

        return AtsAuditReport(
            overallScore = (m["overallScore"] as? Number)?.toInt() ?: 0,
            formattingIntegrityScore = (m["formattingIntegrityScore"] as? Number)?.toInt() ?: 0,
            impactVerbsScore = (m["impactVerbsScore"] as? Number)?.toInt() ?: 0,
            keywordDensityPercent = (m["keywordDensityPercent"] as? Number)?.toDouble() ?: 0.0,
            matchedKeywords = (m["matchedKeywords"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            missingKeywords = (m["missingKeywords"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            complianceChecklist = checklist,
            recommendations = (m["recommendations"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )
    }

    private fun parseTrackedApp(m: Map<String, Any?>, resumeData: ResumeData): TrackedApplication {
        val pkgMap = m["tailoredPackage"] as? Map<String, Any?>
        val pkg = pkgMap?.let { p ->
            val stars = (p["starStatements"] as? List<*>)?.mapNotNull { item ->
                val s = item as? Map<String, Any?> ?: return@mapNotNull null
                StarCriterion(
                    id = (s["id"] as? String).orEmpty(),
                    criterion = (s["criterion"] as? String).orEmpty(),
                    situation = (s["situation"] as? String).orEmpty(),
                    task = (s["task"] as? String).orEmpty(),
                    action = (s["action"] as? String).orEmpty(),
                    result = (s["result"] as? String).orEmpty()
                )
            } ?: emptyList()
            val auditMap = p["atsAudit"] as? Map<String, Any?> ?: emptyMap()
            val toneName = (p["coverLetterTone"] as? String).orEmpty()
            val tone = CoverLetterTone.entries.firstOrNull { it.name == toneName } ?: CoverLetterTone.PROFESSIONAL
            TailoredPackage(
                jobTitle = (p["jobTitle"] as? String).orEmpty(),
                companyName = (p["companyName"] as? String).orEmpty(),
                jobLocation = (p["jobLocation"] as? String).orEmpty(),
                verifiedExperienceStatement = (p["verifiedExperienceStatement"] as? String).orEmpty(),
                tailoredResume = resumeData,
                tailoredResumePlainText = (p["tailoredResumePlainText"] as? String).orEmpty(),
                coverLetter = (p["coverLetter"] as? String).orEmpty(),
                coverLetterTone = tone,
                starStatements = stars,
                personalStatementHeader = (p["personalStatementHeader"] as? String).orEmpty(),
                atsAudit = parseAtsAudit(auditMap),
                interviewQaPrep = (p["interviewQaPrep"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                generatedAt = (p["generatedAt"] as? String).orEmpty()
            )
        }

        return TrackedApplication(
            id = (m["appId"] as? String).orEmpty(),
            jobTitle = (m["jobTitle"] as? String).orEmpty(),
            companyName = (m["companyName"] as? String).orEmpty(),
            location = (m["location"] as? String).orEmpty(),
            workMode = (m["workMode"] as? String) ?: "Hybrid",
            salaryRange = (m["salaryRange"] as? String).orEmpty(),
            atsScore = (m["atsScore"] as? Number)?.toInt() ?: 0,
            status = ApplicationStatus.fromLabel(m["status"] as? String),
            notes = (m["notes"] as? String).orEmpty(),
            appliedDate = (m["appliedDate"] as? String).orEmpty(),
            jobDescription = (m["jobDescription"] as? String).orEmpty(),
            jobUrl = (m["jobUrl"] as? String).orEmpty(),
            tailoredPackage = pkg
        )
    }
}
