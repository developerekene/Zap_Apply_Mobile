package com.devekene.zapapply.data.local

import android.content.Context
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
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.devekene.zapapply.domain.util.ZapNotification
import com.devekene.zapapply.domain.util.ZapNotificationCategory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

data class LocalWorkspaceSnapshot(
    val userSlice: UserSliceState = UserSliceState(),
    val resumeData: ResumeData = ResumeData(),
    val attachment: CvAttachmentMeta? = null,
    val rawCvText: String = "",
    val liveAtsAudit: AtsAuditReport = AtsAuditReport(),
    val trackedApplications: List<TrackedApplication> = emptyList(),
    val notifications: List<ZapNotification> = emptyList()
)

private data class StoredAccount(
    val email: String,
    val firstName: String,
    val lastName: String,
    val saltHex: String,
    val passwordHashHex: String,
    val registrationDate: String,
    val membershipTier: MembershipTier
)

/**
 * Persists all Zap Apply profile, resume, tailored applications, ATS audit, notifications,
 * and account credentials in private app storage with atomic file writes.
 */
class LocalWorkspaceRepository(
    private val storageDir: File
) {
    constructor(context: Context) : this(context.filesDir)

    private val lock = Any()
    private val workspaceFile: File get() = File(storageDir, "zapapply_workspace_v1.json")
    private val accountsFile: File get() = File(storageDir, "zapapply_accounts_v1.json")

    fun loadWorkspace(): LocalWorkspaceSnapshot = synchronized(lock) {
        if (!workspaceFile.exists()) return LocalWorkspaceSnapshot()
        return runCatching {
            val root = JSONObject(workspaceFile.readText(Charsets.UTF_8))
            LocalWorkspaceSnapshot(
                userSlice = root.optJSONObject("userSlice")?.let(::deserializeUserSlice) ?: UserSliceState(),
                resumeData = root.optJSONObject("resumeData")?.let(::deserializeResumeData) ?: ResumeData(),
                attachment = root.optJSONObject("attachment")?.let(::deserializeAttachment),
                rawCvText = root.optString("rawCvText", ""),
                liveAtsAudit = root.optJSONObject("liveAtsAudit")?.let(::deserializeAtsAudit) ?: AtsAuditReport(),
                trackedApplications = root.optJSONArray("trackedApplications")?.let(::deserializeTrackedList) ?: emptyList(),
                notifications = root.optJSONArray("notifications")?.let(::deserializeNotifications) ?: emptyList()
            )
        }.getOrDefault(LocalWorkspaceSnapshot())
    }

    fun saveWorkspace(snapshot: LocalWorkspaceSnapshot) = synchronized(lock) {
        runCatching {
            if (!storageDir.exists()) storageDir.mkdirs()
            val root = JSONObject().apply {
                put("userSlice", serializeUserSlice(snapshot.userSlice))
                put("resumeData", serializeResumeData(snapshot.resumeData))
                snapshot.attachment?.let { put("attachment", serializeAttachment(it)) }
                put("rawCvText", snapshot.rawCvText)
                put("liveAtsAudit", serializeAtsAudit(snapshot.liveAtsAudit))
                put("trackedApplications", serializeTrackedList(snapshot.trackedApplications))
                put("notifications", serializeNotifications(snapshot.notifications.take(40)))
            }
            atomicWriteText(workspaceFile, root.toString())
        }
    }

    fun signUpAccount(
        firstName: String,
        lastName: String,
        email: String,
        password: String
    ): Result<UserSliceState> = synchronized(lock) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanFirst.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your first name."))
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val accounts = loadAccountsLocked().toMutableList()
        if (accounts.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("An account with this email already exists. Please log in instead."))
        }

        val saltHex = generateSaltHex()
        val hashHex = sha256Hex("$saltHex:$password")
        val regDate = ExperienceCalculator.todayIsoDate()
        val newRecord = StoredAccount(
            email = cleanEmail,
            firstName = cleanFirst,
            lastName = cleanLast,
            saltHex = saltHex,
            passwordHashHex = hashHex,
            registrationDate = regDate,
            membershipTier = MembershipTier.SILVER
        )
        accounts.add(newRecord)
        saveAccountsLocked(accounts)

        Result.success(
            UserSliceState(
                isAuthenticated = true,
                firstName = cleanFirst,
                lastName = cleanLast,
                email = cleanEmail,
                registrationDate = regDate,
                membershipTier = MembershipTier.SILVER,
                provider = AuthProvider.EMAIL
            )
        )
    }

    fun signInAccount(
        email: String,
        password: String
    ): Result<UserSliceState> = synchronized(lock) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter both your email and password."))
        }

        val accounts = loadAccountsLocked()
        val match = accounts.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("No account found for that email. Tap Sign Up to create one."))

        val computedHash = sha256Hex("${match.saltHex}:$password")
        if (computedHash != match.passwordHashHex) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        Result.success(
            UserSliceState(
                isAuthenticated = true,
                firstName = match.firstName,
                lastName = match.lastName,
                email = match.email,
                registrationDate = match.registrationDate,
                membershipTier = match.membershipTier,
                provider = AuthProvider.EMAIL
            )
        )
    }

    fun updateAccountMetadata(
        email: String,
        firstName: String,
        lastName: String,
        membershipTier: MembershipTier
    ) = synchronized(lock) {
        if (email.isBlank()) return
        val accounts = loadAccountsLocked().toMutableList()
        val idx = accounts.indexOfFirst { it.email.equals(email.trim(), ignoreCase = true) }
        if (idx >= 0) {
            val current = accounts[idx]
            accounts[idx] = current.copy(
                firstName = firstName.ifBlank { current.firstName },
                lastName = lastName,
                membershipTier = membershipTier
            )
            saveAccountsLocked(accounts)
        }
    }

    private fun loadAccountsLocked(): List<StoredAccount> {
        if (!accountsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(accountsFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        StoredAccount(
                            email = obj.optString("email"),
                            firstName = obj.optString("firstName"),
                            lastName = obj.optString("lastName"),
                            saltHex = obj.optString("saltHex"),
                            passwordHashHex = obj.optString("passwordHashHex"),
                            registrationDate = obj.optString("registrationDate"),
                            membershipTier = MembershipTier.fromId(obj.optString("membershipTier"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAccountsLocked(accounts: List<StoredAccount>) {
        runCatching {
            if (!storageDir.exists()) storageDir.mkdirs()
            val arr = JSONArray()
            accounts.forEach { acc ->
                arr.put(
                    JSONObject().apply {
                        put("email", acc.email)
                        put("firstName", acc.firstName)
                        put("lastName", acc.lastName)
                        put("saltHex", acc.saltHex)
                        put("passwordHashHex", acc.passwordHashHex)
                        put("registrationDate", acc.registrationDate)
                        put("membershipTier", acc.membershipTier.id)
                    }
                )
            }
            atomicWriteText(accountsFile, arr.toString())
        }
    }

    private fun atomicWriteText(target: File, content: String) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeText(content, Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // ------------------------------------------------------------------------
    // JSON Serializers / Deserializers
    // ------------------------------------------------------------------------

    private fun serializeUserSlice(user: UserSliceState): JSONObject = JSONObject().apply {
        put("isAuthenticated", user.isAuthenticated)
        put("firstName", user.firstName)
        put("lastName", user.lastName)
        put("email", user.email)
        put("registrationDate", user.registrationDate)
        put("membershipTier", user.membershipTier.id)
        put("provider", user.provider.id)
        put("avatarUrl", user.avatarUrl)
        put("tailorsUsedThisMonth", user.tailorsUsedThisMonth)
    }

    private fun deserializeUserSlice(obj: JSONObject): UserSliceState = UserSliceState(
        isAuthenticated = obj.optBoolean("isAuthenticated", false),
        firstName = obj.optString("firstName", ""),
        lastName = obj.optString("lastName", ""),
        email = obj.optString("email", ""),
        registrationDate = obj.optString("registrationDate", ""),
        membershipTier = MembershipTier.fromId(obj.optString("membershipTier", "silver")),
        provider = AuthProvider.fromId(obj.optString("provider", "email")),
        avatarUrl = obj.optString("avatarUrl", ""),
        tailorsUsedThisMonth = obj.optInt("tailorsUsedThisMonth", 0)
    )

    private fun serializeAttachment(meta: CvAttachmentMeta): JSONObject = JSONObject().apply {
        put("fileName", meta.fileName)
        put("uploadDate", meta.uploadDate)
        put("fileSize", meta.fileSize)
        put("mimeType", meta.mimeType)
    }

    private fun deserializeAttachment(obj: JSONObject): CvAttachmentMeta = CvAttachmentMeta(
        fileName = obj.optString("fileName", ""),
        uploadDate = obj.optString("uploadDate", ""),
        fileSize = obj.optString("fileSize", ""),
        mimeType = obj.optString("mimeType", "")
    )

    private fun serializeResumeData(resume: ResumeData): JSONObject = JSONObject().apply {
        put("contact", JSONObject().apply {
            put("fullName", resume.contact.fullName)
            put("email", resume.contact.email)
            put("phone", resume.contact.phone)
            put("location", resume.contact.location)
            put("address", resume.contact.address)
            put("postCode", resume.contact.postCode)
            put("country", resume.contact.country)
            put("linkedin", resume.contact.linkedin)
            put("github", resume.contact.github)
            put("portfolio", resume.contact.portfolio)
        })
        put("summary", resume.summary)
        put("strengths", toJsonStringArray(resume.strengths))
        put("experience", JSONArray().apply {
            resume.experience.forEach { exp ->
                put(JSONObject().apply {
                    put("id", exp.id)
                    put("company", exp.company)
                    put("role", exp.role)
                    put("location", exp.location)
                    put("startDate", exp.startDate)
                    put("endDate", exp.endDate)
                    put("current", exp.current)
                    put("achievements", toJsonStringArray(exp.achievements))
                })
            }
        })
        put("skills", JSONObject().apply {
            put("technical", toJsonStringArray(resume.skills.technical))
            put("soft", toJsonStringArray(resume.skills.soft))
            put("toolsAndFrameworks", toJsonStringArray(resume.skills.toolsAndFrameworks))
            put("certifications", toJsonStringArray(resume.skills.certifications))
        })
        put("education", JSONArray().apply {
            resume.education.forEach { edu ->
                put(JSONObject().apply {
                    put("id", edu.id)
                    put("institution", edu.institution)
                    put("degree", edu.degree)
                    put("fieldOfStudy", edu.fieldOfStudy)
                    put("startDate", edu.startDate)
                    put("endDate", edu.endDate)
                    put("grade", edu.grade)
                })
            }
        })
        put("projects", JSONArray().apply {
            resume.projects.forEach { proj ->
                put(JSONObject().apply {
                    put("id", proj.id)
                    put("name", proj.name)
                    put("description", proj.description)
                    put("technologies", toJsonStringArray(proj.technologies))
                    put("link", proj.link)
                })
            }
        })
    }

    private fun deserializeResumeData(obj: JSONObject): ResumeData {
        val c = obj.optJSONObject("contact")
        val contact = if (c != null) {
            ContactInfo(
                fullName = c.optString("fullName", ""),
                email = c.optString("email", ""),
                phone = c.optString("phone", ""),
                location = c.optString("location", ""),
                address = c.optString("address", ""),
                postCode = c.optString("postCode", ""),
                country = c.optString("country", ""),
                linkedin = c.optString("linkedin", ""),
                github = c.optString("github", ""),
                portfolio = c.optString("portfolio", "")
            )
        } else {
            ContactInfo()
        }

        val expArr = obj.optJSONArray("experience")
        val experience = buildList {
            if (expArr != null) {
                for (i in 0 until expArr.length()) {
                    val item = expArr.optJSONObject(i) ?: continue
                    add(
                        ExperienceItem(
                            id = item.optString("id", "exp_$i"),
                            company = item.optString("company", ""),
                            role = item.optString("role", ""),
                            location = item.optString("location", ""),
                            startDate = item.optString("startDate", ""),
                            endDate = item.optString("endDate", ""),
                            current = item.optBoolean("current", false),
                            achievements = fromJsonStringArray(item.optJSONArray("achievements"))
                        )
                    )
                }
            }
        }

        val s = obj.optJSONObject("skills")
        val skills = if (s != null) {
            SkillsProfile(
                technical = fromJsonStringArray(s.optJSONArray("technical")),
                soft = fromJsonStringArray(s.optJSONArray("soft")),
                toolsAndFrameworks = fromJsonStringArray(s.optJSONArray("toolsAndFrameworks")),
                certifications = fromJsonStringArray(s.optJSONArray("certifications"))
            )
        } else {
            SkillsProfile()
        }

        val eduArr = obj.optJSONArray("education")
        val education = buildList {
            if (eduArr != null) {
                for (i in 0 until eduArr.length()) {
                    val item = eduArr.optJSONObject(i) ?: continue
                    add(
                        EducationItem(
                            id = item.optString("id", "edu_$i"),
                            institution = item.optString("institution", ""),
                            degree = item.optString("degree", ""),
                            fieldOfStudy = item.optString("fieldOfStudy", ""),
                            startDate = item.optString("startDate", ""),
                            endDate = item.optString("endDate", ""),
                            grade = item.optString("grade", "")
                        )
                    )
                }
            }
        }

        val projArr = obj.optJSONArray("projects")
        val projects = buildList {
            if (projArr != null) {
                for (i in 0 until projArr.length()) {
                    val item = projArr.optJSONObject(i) ?: continue
                    add(
                        ProjectItem(
                            id = item.optString("id", "proj_$i"),
                            name = item.optString("name", ""),
                            description = item.optString("description", ""),
                            technologies = fromJsonStringArray(item.optJSONArray("technologies")),
                            link = item.optString("link", "")
                        )
                    )
                }
            }
        }

        return ResumeData(
            contact = contact,
            summary = obj.optString("summary", ""),
            strengths = fromJsonStringArray(obj.optJSONArray("strengths")),
            experience = experience,
            skills = skills,
            education = education,
            projects = projects
        )
    }

    private fun serializeAtsAudit(audit: AtsAuditReport): JSONObject = JSONObject().apply {
        put("overallScore", audit.overallScore)
        put("formattingIntegrityScore", audit.formattingIntegrityScore)
        put("impactVerbsScore", audit.impactVerbsScore)
        put("keywordDensityPercent", audit.keywordDensityPercent)
        put("matchedKeywords", toJsonStringArray(audit.matchedKeywords))
        put("missingKeywords", toJsonStringArray(audit.missingKeywords))
        put("complianceChecklist", JSONArray().apply {
            audit.complianceChecklist.forEach { item ->
                put(JSONObject().apply {
                    put("title", item.title)
                    put("passed", item.passed)
                    put("detail", item.detail)
                })
            }
        })
        put("recommendations", toJsonStringArray(audit.recommendations))
    }

    private fun deserializeAtsAudit(obj: JSONObject): AtsAuditReport {
        val checkArr = obj.optJSONArray("complianceChecklist")
        val checklist = buildList {
            if (checkArr != null) {
                for (i in 0 until checkArr.length()) {
                    val item = checkArr.optJSONObject(i) ?: continue
                    add(
                        ComplianceCheckItem(
                            title = item.optString("title", ""),
                            passed = item.optBoolean("passed", true),
                            detail = item.optString("detail", "")
                        )
                    )
                }
            }
        }
        return AtsAuditReport(
            overallScore = obj.optInt("overallScore", 0),
            formattingIntegrityScore = obj.optInt("formattingIntegrityScore", 0),
            impactVerbsScore = obj.optInt("impactVerbsScore", 0),
            keywordDensityPercent = obj.optDouble("keywordDensityPercent", 0.0),
            matchedKeywords = fromJsonStringArray(obj.optJSONArray("matchedKeywords")),
            missingKeywords = fromJsonStringArray(obj.optJSONArray("missingKeywords")),
            complianceChecklist = checklist,
            recommendations = fromJsonStringArray(obj.optJSONArray("recommendations"))
        )
    }

    private fun serializeTailoredPackage(pkg: TailoredPackage): JSONObject = JSONObject().apply {
        put("jobTitle", pkg.jobTitle)
        put("companyName", pkg.companyName)
        put("jobLocation", pkg.jobLocation)
        put("verifiedExperienceStatement", pkg.verifiedExperienceStatement)
        put("tailoredResume", serializeResumeData(pkg.tailoredResume))
        put("tailoredResumePlainText", pkg.tailoredResumePlainText)
        put("coverLetter", pkg.coverLetter)
        put("coverLetterTone", pkg.coverLetterTone.name)
        put("starStatements", JSONArray().apply {
            pkg.starStatements.forEach { star ->
                put(JSONObject().apply {
                    put("id", star.id)
                    put("criterion", star.criterion)
                    put("situation", star.situation)
                    put("task", star.task)
                    put("action", star.action)
                    put("result", star.result)
                })
            }
        })
        put("personalStatementHeader", pkg.personalStatementHeader)
        put("atsAudit", serializeAtsAudit(pkg.atsAudit))
        put("interviewQaPrep", toJsonStringArray(pkg.interviewQaPrep))
        put("generatedAt", pkg.generatedAt)
    }

    private fun deserializeTailoredPackage(obj: JSONObject): TailoredPackage {
        val starsArr = obj.optJSONArray("starStatements")
        val stars = buildList {
            if (starsArr != null) {
                for (i in 0 until starsArr.length()) {
                    val item = starsArr.optJSONObject(i) ?: continue
                    add(
                        StarCriterion(
                            id = item.optString("id", "star_$i"),
                            criterion = item.optString("criterion", ""),
                            situation = item.optString("situation", ""),
                            task = item.optString("task", ""),
                            action = item.optString("action", ""),
                            result = item.optString("result", "")
                        )
                    )
                }
            }
        }
        val tone = runCatching {
            CoverLetterTone.valueOf(obj.optString("coverLetterTone", CoverLetterTone.PROFESSIONAL.name))
        }.getOrDefault(CoverLetterTone.PROFESSIONAL)

        return TailoredPackage(
            jobTitle = obj.optString("jobTitle", ""),
            companyName = obj.optString("companyName", ""),
            jobLocation = obj.optString("jobLocation", ""),
            verifiedExperienceStatement = obj.optString("verifiedExperienceStatement", ""),
            tailoredResume = obj.optJSONObject("tailoredResume")?.let(::deserializeResumeData) ?: ResumeData(),
            tailoredResumePlainText = obj.optString("tailoredResumePlainText", ""),
            coverLetter = obj.optString("coverLetter", ""),
            coverLetterTone = tone,
            starStatements = stars,
            personalStatementHeader = obj.optString("personalStatementHeader", ""),
            atsAudit = obj.optJSONObject("atsAudit")?.let(::deserializeAtsAudit) ?: AtsAuditReport(),
            interviewQaPrep = fromJsonStringArray(obj.optJSONArray("interviewQaPrep")),
            generatedAt = obj.optString("generatedAt", "")
        )
    }

    private fun serializeTrackedList(items: List<TrackedApplication>): JSONArray = JSONArray().apply {
        items.forEach { app ->
            put(JSONObject().apply {
                put("id", app.id)
                put("jobTitle", app.jobTitle)
                put("companyName", app.companyName)
                put("location", app.location)
                put("workMode", app.workMode)
                put("salaryRange", app.salaryRange)
                put("atsScore", app.atsScore)
                put("status", app.status.name)
                put("notes", app.notes)
                put("appliedDate", app.appliedDate)
                put("jobDescription", app.jobDescription)
                put("jobUrl", app.jobUrl)
                app.tailoredPackage?.let { put("tailoredPackage", serializeTailoredPackage(it)) }
            })
        }
    }

    private fun deserializeTrackedList(arr: JSONArray): List<TrackedApplication> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                TrackedApplication(
                    id = obj.optString("id", "app_$i"),
                    jobTitle = obj.optString("jobTitle", ""),
                    companyName = obj.optString("companyName", ""),
                    location = obj.optString("location", ""),
                    workMode = obj.optString("workMode", "Hybrid"),
                    salaryRange = obj.optString("salaryRange", ""),
                    atsScore = obj.optInt("atsScore", 0),
                    status = ApplicationStatus.fromLabel(obj.optString("status", ApplicationStatus.SAVED.name)),
                    notes = obj.optString("notes", ""),
                    appliedDate = obj.optString("appliedDate", ""),
                    jobDescription = obj.optString("jobDescription", ""),
                    jobUrl = obj.optString("jobUrl", ""),
                    tailoredPackage = obj.optJSONObject("tailoredPackage")?.let(::deserializeTailoredPackage)
                )
            )
        }
    }

    private fun serializeNotifications(list: List<ZapNotification>): JSONArray = JSONArray().apply {
        list.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("message", n.message)
                put("category", n.category.name)
                put("timestampLabel", n.timestampLabel)
                put("isRead", n.isRead)
            })
        }
    }

    private fun deserializeNotifications(arr: JSONArray): List<ZapNotification> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val category = runCatching {
                ZapNotificationCategory.valueOf(obj.optString("category", ZapNotificationCategory.PROFILE.name))
            }.getOrDefault(ZapNotificationCategory.PROFILE)
            add(
                ZapNotification(
                    id = obj.optString("id", "notif_$i"),
                    title = obj.optString("title", ""),
                    message = obj.optString("message", ""),
                    category = category,
                    timestampLabel = obj.optString("timestampLabel", ""),
                    isRead = obj.optBoolean("isRead", false)
                )
            )
        }
    }

    private fun toJsonStringArray(list: List<String>): JSONArray = JSONArray().apply {
        list.forEach { put(it) }
    }

    private fun fromJsonStringArray(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val value = arr.optString(i, "").trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }
}
