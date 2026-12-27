package com.devekene.zapapply.data.firebase

import android.content.Context
import com.devekene.zapapply.R
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.CvTemplateStyle
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SavedJobAlert
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ZapApplyUserDocument(
    val userSlice: UserSliceState = UserSliceState(),
    val resumeData: ResumeData = ResumeData(),
    val attachment: CvAttachmentMeta? = null,
    val rawCvText: String = "",
    val atsAudit: AtsAuditReport? = null,
    val trackedApplications: List<TrackedApplication> = emptyList(),
    val savedJobAlerts: List<SavedJobAlert> = emptyList()
)

class ZapApplyFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserDocument(userId: String): Flow<ZapApplyUserDocument?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for zapApply/$userId." }
        val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null else parseUserDocument(snapshot)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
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
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }

            val parts = displayName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
            val firstName = parts.firstOrNull().orEmpty().take(100)
            val lastName = parts.drop(1).joinToString(" ").take(100)
            val today = ExperienceCalculator.todayIsoDate()

            val initialPayload = mapOf(
                "userId" to uid,
                "personalDetails" to mapOf(
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "email" to email.take(200),
                    "phone" to "",
                    "location" to "",
                    "address" to "",
                    "postCode" to "",
                    "country" to "",
                    "linkedin" to "",
                    "github" to "",
                    "portfolio" to ""
                ),
                "userInformation" to mapOf(
                    "registrationDate" to today,
                    "membershipTier" to MembershipTier.SILVER.id,
                    "provider" to AuthProvider.GOOGLE.id,
                    "avatarUrl" to avatarUrl.take(500),
                    "tailorsUsedThisMonth" to 0L
                ),
                "profileInformation" to buildProfileInfoMap(
                    ResumeData(),
                    ExperienceCalculator.calculateVerifiedExperience(emptyList())
                ),
                "atsMatchInformation" to buildAtsAuditMap(AtsAuditReport()),
                "trackerInformation" to emptyList<Map<String, Any>>(),
                "savedJobAlerts" to emptyList<Map<String, Any>>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(initialPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalDetails(
        userId: String,
        firstName: String,
        lastName: String,
        contact: ContactInfo
    ): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            val payload = mapOf(
                "personalDetails" to mapOf(
                    "firstName" to firstName.trim().take(100),
                    "lastName" to lastName.trim().take(100),
                    "email" to contact.email.trim().take(200),
                    "phone" to contact.phone.trim().take(60),
                    "location" to contact.location.trim().take(150),
                    "address" to contact.address.trim().take(250),
                    "postCode" to contact.postCode.trim().take(30),
                    "country" to contact.country.trim().take(100),
                    "linkedin" to contact.linkedin.trim().take(300),
                    "github" to contact.github.trim().take(300),
                    "portfolio" to contact.portfolio.trim().take(300)
                ),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMembershipTier(userId: String, tier: MembershipTier): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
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
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementTailorUsage(userId: String): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            docRef.update(
                mapOf(
                    "userInformation.tailorsUsedThisMonth" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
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
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)

            val nameParts = resumeData.contact.fullName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
            val firstName = nameParts.firstOrNull().orEmpty().take(100)
            val lastName = nameParts.drop(1).joinToString(" ").take(100)

            val updates = mutableMapOf<String, Any?>(
                "personalDetails" to mapOf(
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "email" to resumeData.contact.email.trim().take(200),
                    "phone" to resumeData.contact.phone.trim().take(60),
                    "location" to resumeData.contact.location.trim().take(150),
                    "address" to resumeData.contact.address.trim().take(250),
                    "postCode" to resumeData.contact.postCode.trim().take(30),
                    "country" to resumeData.contact.country.trim().take(100),
                    "linkedin" to resumeData.contact.linkedin.trim().take(300),
                    "github" to resumeData.contact.github.trim().take(300),
                    "portfolio" to resumeData.contact.portfolio.trim().take(300)
                ),
                "profileInformation" to buildProfileInfoMap(resumeData, verifiedExperience),
                "cvInformation" to if (attachment != null || rawCvText.isNotBlank()) {
                    mapOf(
                        "fileName" to (attachment?.fileName.orEmpty()).take(255),
                        "uploadDate" to (attachment?.uploadDate.orEmpty()).take(40),
                        "fileSize" to (attachment?.fileSize.orEmpty()).take(40),
                        "mimeType" to (attachment?.mimeType.orEmpty()).take(120),
                        "rawCvText" to rawCvText.take(50000)
                    )
                } else {
                    null
                },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAtsMatchInformation(userId: String, audit: AtsAuditReport): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            docRef.update(
                mapOf(
                    "atsMatchInformation" to buildAtsAuditMap(audit),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTrackerInformation(
        userId: String,
        applications: List<TrackedApplication>
    ): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            val listPayload = applications.take(100).map { app ->
                mapOf(
                    "appId" to app.id,
                    "jobTitle" to app.jobTitle.take(200),
                    "companyName" to app.companyName.take(150),
                    "location" to app.location.take(150),
                    "workMode" to app.workMode.take(40),
                    "salaryRange" to app.salaryRange.take(80),
                    "atsScore" to app.atsScore.coerceIn(0, 100),
                    "status" to app.status.name,
                    "notes" to app.notes.take(1000),
                    "appliedDate" to app.appliedDate.take(40),
                    "jobDescription" to app.jobDescription.take(3000),
                    "jobUrl" to app.jobUrl.take(400),
                    "followUpDate" to app.followUpDate.take(40),
                    "followUpNote" to app.followUpNote.take(300),
                    "templateStyle" to app.templateStyle.id,
                    "savedTailoredCvText" to app.savedTailoredCvText.take(6000),
                    "savedCoverLetterText" to app.savedCoverLetterText.take(4000),
                    "savedStarText" to app.savedStarText.take(4000),
                    "missingKeywordsSnapshot" to app.missingKeywordsSnapshot.take(20)
                )
            }
            docRef.update(
                mapOf(
                    "trackerInformation" to listPayload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveJobAlerts(
        userId: String,
        alerts: List<SavedJobAlert>
    ): Result<Unit> {
        val docPath = "$COLLECTION_ZAP_APPLY/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection(COLLECTION_ZAP_APPLY).document(userId)
            val payload = alerts.take(20).map { alert ->
                mapOf(
                    "alertId" to alert.id,
                    "roleQuery" to alert.roleQuery.take(120),
                    "locationQuery" to alert.locationQuery.take(120),
                    "workMode" to alert.workMode.name,
                    "minMatchScore" to alert.minMatchScore.coerceIn(0, 100),
                    "enabled" to alert.enabled,
                    "createdDate" to alert.createdDate.take(40)
                )
            }
            docRef.update(
                mapOf(
                    "savedJobAlerts" to payload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------------
    // Serialization & Safe Deserialization Helpers
    // ------------------------------------------------------------------------

    private fun buildProfileInfoMap(
        resume: ResumeData,
        verified: VerifiedExperience
    ): Map<String, Any> = mapOf(
        "summary" to resume.summary.take(4000),
        "strengths" to resume.strengths.take(30),
        "experience" to resume.experience.take(40).map { exp ->
            mapOf(
                "expId" to exp.id,
                "company" to exp.company,
                "role" to exp.role,
                "location" to exp.location,
                "startDate" to exp.startDate,
                "endDate" to exp.endDate,
                "current" to exp.current,
                "achievements" to exp.achievements.take(12)
            )
        },
        "skills" to mapOf(
            "technical" to resume.skills.technical.take(40),
            "soft" to resume.skills.soft.take(30),
            "toolsAndFrameworks" to resume.skills.toolsAndFrameworks.take(40),
            "certifications" to resume.skills.certifications.take(20)
        ),
        "education" to resume.education.take(20).map { edu ->
            mapOf(
                "eduId" to edu.id,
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
                "projId" to proj.id,
                "name" to proj.name,
                "description" to proj.description,
                "technologies" to proj.technologies.take(20),
                "link" to proj.link
            )
        },
        "verifiedExperienceLabel" to verified.formattedLabel.take(100),
        "verifiedExperienceMonths" to verified.totalMonths.coerceIn(0, 1200)
    )

    private fun buildAtsAuditMap(audit: AtsAuditReport): Map<String, Any> = mapOf(
        "overallScore" to audit.overallScore.coerceIn(0, 100),
        "formattingIntegrityScore" to audit.formattingIntegrityScore.coerceIn(0, 100),
        "impactVerbsScore" to audit.impactVerbsScore.coerceIn(0, 100),
        "keywordDensityPercent" to audit.keywordDensityPercent.coerceIn(0.0, 100.0),
        "matchedKeywords" to audit.matchedKeywords.take(50),
        "missingKeywords" to audit.missingKeywords.take(50),
        "complianceChecklist" to audit.complianceChecklist.take(20).map { item ->
            mapOf(
                "title" to item.title,
                "passed" to item.passed,
                "detail" to item.detail
            )
        },
        "recommendations" to audit.recommendations.take(20)
    )

    @Suppress("UNCHECKED_CAST")
    private fun parseUserDocument(snapshot: DocumentSnapshot): ZapApplyUserDocument {
        val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        val pd = data["personalDetails"] as? Map<String, Any?> ?: emptyMap()
        val ui = data["userInformation"] as? Map<String, Any?> ?: emptyMap()
        val cv = data["cvInformation"] as? Map<String, Any?>
        val pi = data["profileInformation"] as? Map<String, Any?> ?: emptyMap()
        val ats = data["atsMatchInformation"] as? Map<String, Any?>
        val trackerRaw = data["trackerInformation"] as? List<Map<String, Any?>> ?: emptyList()

        val firstName = pd["firstName"] as? String ?: ""
        val lastName = pd["lastName"] as? String ?: ""
        val email = pd["email"] as? String ?: ""
        val fullName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")

        val userSlice = UserSliceState(
            isAuthenticated = true,
            firstName = firstName,
            lastName = lastName,
            email = email,
            registrationDate = ui["registrationDate"] as? String ?: "",
            membershipTier = MembershipTier.fromId(ui["membershipTier"] as? String),
            provider = AuthProvider.fromId(ui["provider"] as? String ?: AuthProvider.GOOGLE.id),
            avatarUrl = ui["avatarUrl"] as? String ?: "",
            tailorsUsedThisMonth = (ui["tailorsUsedThisMonth"] as? Number)?.toInt() ?: 0
        )

        val contact = ContactInfo(
            fullName = fullName,
            email = email,
            phone = pd["phone"] as? String ?: "",
            location = pd["location"] as? String ?: "",
            address = pd["address"] as? String ?: "",
            postCode = pd["postCode"] as? String ?: "",
            country = pd["country"] as? String ?: "",
            linkedin = pd["linkedin"] as? String ?: "",
            github = pd["github"] as? String ?: "",
            portfolio = pd["portfolio"] as? String ?: ""
        )

        val skillsMap = pi["skills"] as? Map<String, Any?> ?: emptyMap()
        val skills = SkillsProfile(
            technical = asStringList(skillsMap["technical"]),
            soft = asStringList(skillsMap["soft"]),
            toolsAndFrameworks = asStringList(skillsMap["toolsAndFrameworks"]),
            certifications = asStringList(skillsMap["certifications"])
        )

        val expList = (pi["experience"] as? List<Map<String, Any?>> ?: emptyList()).mapIndexed { i, item ->
            ExperienceItem(
                id = (item["expId"] as? String) ?: (item["id"] as? String) ?: "exp_$i",
                company = item["company"] as? String ?: "",
                role = item["role"] as? String ?: "",
                location = item["location"] as? String ?: "",
                startDate = item["startDate"] as? String ?: "",
                endDate = item["endDate"] as? String ?: "",
                current = item["current"] as? Boolean ?: false,
                achievements = asStringList(item["achievements"])
            )
        }

        val eduList = (pi["education"] as? List<Map<String, Any?>> ?: emptyList()).mapIndexed { i, item ->
            EducationItem(
                id = (item["eduId"] as? String) ?: (item["id"] as? String) ?: "edu_$i",
                institution = item["institution"] as? String ?: "",
                degree = item["degree"] as? String ?: "",
                fieldOfStudy = item["fieldOfStudy"] as? String ?: "",
                startDate = item["startDate"] as? String ?: "",
                endDate = item["endDate"] as? String ?: "",
                grade = item["grade"] as? String ?: ""
            )
        }

        val projList = (pi["projects"] as? List<Map<String, Any?>> ?: emptyList()).mapIndexed { i, item ->
            ProjectItem(
                id = (item["projId"] as? String) ?: (item["id"] as? String) ?: "proj_$i",
                name = item["name"] as? String ?: "",
                description = item["description"] as? String ?: "",
                technologies = asStringList(item["technologies"]),
                link = item["link"] as? String ?: ""
            )
        }

        val resumeData = ResumeData(
            contact = contact,
            summary = pi["summary"] as? String ?: "",
            strengths = asStringList(pi["strengths"]),
            experience = expList,
            skills = skills,
            education = eduList,
            projects = projList
        )

        val attachment = cv?.let {
            val fileName = it["fileName"] as? String ?: ""
            if (fileName.isBlank()) null else CvAttachmentMeta(
                fileName = fileName,
                uploadDate = it["uploadDate"] as? String ?: "",
                fileSize = it["fileSize"] as? String ?: "",
                mimeType = it["mimeType"] as? String ?: ""
            )
        }
        val rawCvText = cv?.get("rawCvText") as? String ?: ""

        val atsAudit = ats?.let {
            val checks = (it["complianceChecklist"] as? List<Map<String, Any?>> ?: emptyList()).map { chk ->
                ComplianceCheckItem(
                    title = chk["title"] as? String ?: "",
                    passed = chk["passed"] as? Boolean ?: true,
                    detail = chk["detail"] as? String ?: ""
                )
            }
            AtsAuditReport(
                overallScore = (it["overallScore"] as? Number)?.toInt() ?: 0,
                formattingIntegrityScore = (it["formattingIntegrityScore"] as? Number)?.toInt() ?: 0,
                impactVerbsScore = (it["impactVerbsScore"] as? Number)?.toInt() ?: 0,
                keywordDensityPercent = (it["keywordDensityPercent"] as? Number)?.toDouble() ?: 0.0,
                matchedKeywords = asStringList(it["matchedKeywords"]),
                missingKeywords = asStringList(it["missingKeywords"]),
                complianceChecklist = checks,
                recommendations = asStringList(it["recommendations"])
            )
        }

        val tracked = trackerRaw.mapIndexed { idx, item ->
            TrackedApplication(
                id = (item["appId"] as? String) ?: "app_$idx",
                jobTitle = item["jobTitle"] as? String ?: "",
                companyName = item["companyName"] as? String ?: "",
                location = item["location"] as? String ?: "",
                workMode = item["workMode"] as? String ?: "Hybrid",
                salaryRange = item["salaryRange"] as? String ?: "",
                atsScore = (item["atsScore"] as? Number)?.toInt() ?: 0,
                status = ApplicationStatus.fromLabel(item["status"] as? String),
                notes = item["notes"] as? String ?: "",
                appliedDate = item["appliedDate"] as? String ?: "",
                jobDescription = item["jobDescription"] as? String ?: "",
                jobUrl = item["jobUrl"] as? String ?: "",
                followUpDate = item["followUpDate"] as? String ?: "",
                followUpNote = item["followUpNote"] as? String ?: "",
                templateStyle = CvTemplateStyle.fromId(item["templateStyle"] as? String),
                savedTailoredCvText = item["savedTailoredCvText"] as? String ?: "",
                savedCoverLetterText = item["savedCoverLetterText"] as? String ?: "",
                savedStarText = item["savedStarText"] as? String ?: "",
                missingKeywordsSnapshot = asStringList(item["missingKeywordsSnapshot"])
            )
        }

        val alertsRaw = data["savedJobAlerts"] as? List<Map<String, Any?>> ?: emptyList()
        val alerts = alertsRaw.mapIndexed { idx, item ->
            val wmName = item["workMode"] as? String
            val wm = WorkMode.entries.firstOrNull { it.name.equals(wmName, ignoreCase = true) } ?: WorkMode.ALL
            SavedJobAlert(
                id = (item["alertId"] as? String) ?: "alert_$idx",
                roleQuery = item["roleQuery"] as? String ?: "",
                locationQuery = item["locationQuery"] as? String ?: "",
                workMode = wm,
                minMatchScore = (item["minMatchScore"] as? Number)?.toInt() ?: 75,
                enabled = item["enabled"] as? Boolean ?: true,
                createdDate = item["createdDate"] as? String ?: ""
            )
        }

        return ZapApplyUserDocument(
            userSlice = userSlice,
            resumeData = resumeData,
            attachment = attachment,
            rawCvText = rawCvText,
            atsAudit = atsAudit,
            trackedApplications = tracked,
            savedJobAlerts = alerts
        )
    }

    private fun asStringList(raw: Any?): List<String> =
        (raw as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotBlank() } ?: emptyList()

    companion object {
        const val COLLECTION_ZAP_APPLY = "zapApply"
    }
}
