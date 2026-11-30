package com.devekene.zapapply.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.RecruitmentAgency
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.StarCriterion
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

private const val TAG = "GeminiAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class GeminiAiRepository : AiRepository {

    private val resumeParseSchema = Schema.obj(
        properties = mapOf(
            "contact" to Schema.obj(
                properties = mapOf(
                    "fullName" to Schema.string(),
                    "email" to Schema.string(),
                    "phone" to Schema.string(),
                    "location" to Schema.string(),
                    "address" to Schema.string(),
                    "postCode" to Schema.string(),
                    "country" to Schema.string(),
                    "linkedin" to Schema.string(),
                    "github" to Schema.string(),
                    "portfolio" to Schema.string()
                ),
                optionalProperties = listOf("address", "postCode", "country", "linkedin", "github", "portfolio")
            ),
            "summary" to Schema.string(),
            "strengths" to Schema.array(items = Schema.string()),
            "experience" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "company" to Schema.string(),
                        "role" to Schema.string(),
                        "location" to Schema.string(),
                        "startDate" to Schema.string(description = "YYYY-MM format if known"),
                        "endDate" to Schema.string(description = "YYYY-MM or Present"),
                        "current" to Schema.boolean(),
                        "achievements" to Schema.array(items = Schema.string())
                    )
                )
            ),
            "skills" to Schema.obj(
                properties = mapOf(
                    "technical" to Schema.array(items = Schema.string()),
                    "soft" to Schema.array(items = Schema.string()),
                    "toolsAndFrameworks" to Schema.array(items = Schema.string()),
                    "certifications" to Schema.array(items = Schema.string())
                )
            ),
            "education" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "institution" to Schema.string(),
                        "degree" to Schema.string(),
                        "fieldOfStudy" to Schema.string(),
                        "startDate" to Schema.string(),
                        "endDate" to Schema.string(),
                        "grade" to Schema.string()
                    )
                )
            ),
            "projects" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "description" to Schema.string(),
                        "technologies" to Schema.array(items = Schema.string()),
                        "link" to Schema.string()
                    ),
                    optionalProperties = listOf("link")
                )
            )
        )
    )

    private val tailorSchema = Schema.obj(
        properties = mapOf(
            "jobTitle" to Schema.string(),
            "companyName" to Schema.string(),
            "jobLocation" to Schema.string(),
            "tailoredSummary" to Schema.string(),
            "tailoredExperienceBullets" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "company" to Schema.string(),
                        "role" to Schema.string(),
                        "achievements" to Schema.array(items = Schema.string())
                    )
                )
            ),
            "coverLetter" to Schema.string(),
            "starStatements" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "criterion" to Schema.string(),
                        "situation" to Schema.string(),
                        "task" to Schema.string(),
                        "action" to Schema.string(),
                        "result" to Schema.string()
                    )
                )
            ),
            "atsAudit" to Schema.obj(
                properties = mapOf(
                    "overallScore" to Schema.integer(),
                    "formattingIntegrityScore" to Schema.integer(),
                    "impactVerbsScore" to Schema.integer(),
                    "keywordDensityPercent" to Schema.double(),
                    "matchedKeywords" to Schema.array(items = Schema.string()),
                    "missingKeywords" to Schema.array(items = Schema.string()),
                    "complianceChecklist" to Schema.array(
                        items = Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string(),
                                "passed" to Schema.boolean(),
                                "detail" to Schema.string()
                            )
                        )
                    ),
                    "recommendations" to Schema.array(items = Schema.string())
                )
            ),
            "interviewQaPrep" to Schema.array(items = Schema.string())
        )
    )

    private val jobsSchema = Schema.obj(
        properties = mapOf(
            "jobs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "company" to Schema.string(),
                        "location" to Schema.string(),
                        "workMode" to Schema.enumeration(values = listOf("REMOTE", "HYBRID", "ONSITE")),
                        "matchScore" to Schema.integer(),
                        "experienceRequired" to Schema.string(),
                        "salaryRange" to Schema.string(),
                        "matchedSkills" to Schema.array(items = Schema.string()),
                        "description" to Schema.string(),
                        "companyCareersUrl" to Schema.string()
                    )
                )
            ),
            "recruitmentAgencies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "specialization" to Schema.string(),
                        "location" to Schema.string(),
                        "typicalRoles" to Schema.array(items = Schema.string()),
                        "outreachTip" to Schema.string(),
                        "email" to Schema.string(),
                        "phone" to Schema.string(),
                        "websiteUrl" to Schema.string()
                    )
                )
            )
        )
    )

    private val resumeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = resumeParseSchema
            }
        )
    }

    private val tailorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tailorSchema
            }
        )
    }

    private val jobsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = jobsSchema
            }
        )
    }

    private val textStreamModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    override suspend fun parseResume(
        rawText: String,
        fileName: String?,
        mimeType: String?,
        imageBitmap: Bitmap?
    ): Result<ResumeData> {
        if (rawText.isBlank() && imageBitmap == null) {
            return Result.failure(IllegalArgumentException("No readable resume text or image found in the selected file."))
        }

        val instructions = """
            Extract a structured candidate resume JSON from the provided CV document.
            Preserve every employer, role title, startDate (use YYYY-MM where possible), endDate (YYYY-MM or "Present"), and current boolean faithfully without fabricating experience.
            File name: ${fileName.orEmpty()} (${mimeType.orEmpty()}).
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                if (imageBitmap != null) {
                    resumeModel.generateContent(
                        content {
                            image(imageBitmap)
                            text(instructions)
                            if (rawText.isNotBlank()) text(rawText.take(20_000))
                        }
                    )
                } else {
                    resumeModel.generateContent("$instructions\n\nRESUME TEXT:\n${rawText.take(25_000)}")
                }
            }
            val jsonText = response.text ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))
            Result.success(parseResumeJson(JSONObject(jsonText)))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Resume parsing timed out", e)
            Result.failure(Exception("CV parsing timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse resume with Firebase AI", e)
            Result.failure(e)
        }
    }

    override suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage> {
        val jobInput = request.jobDetailsInput.trim()
        if (jobInput.isBlank()) {
            return Result.failure(IllegalArgumentException("Please paste job details before running Tailor Studio."))
        }

        return try {
            onStageProgress(TailorStage.EXTRACTING_KEYWORDS)
            val expLabel = verifiedExperience.formattedLabel
            val resumeContextJson = resumeToPromptJson(resume, expLabel)
            val vipPrompt = if (membershipTier == MembershipTier.PLATINUM) {
                "Also generate 3 high-impact Platinum VIP interview Q&A prep items tailored to this role and the candidate's verified timeline."
            } else {
                "Set interviewQaPrep to an empty array []."
            }

            val prompt = """
                You are an expert ATS Resume Tailor, Executive Cover Letter Writer, and Career Coach.
                
                STRICT EXPERIENCE ACCURACY RULES (MANDATORY):
                1. The candidate's verified total experience is EXACTLY "$expLabel". You MUST state "$expLabel" accurately wherever total experience is mentioned; NEVER inflate or round up years.
                2. Retain ALL candidate experience roles and exact startDate/endDate dates. Provide tailored bullet achievements matching each existing role by company & role without inventing employers or fake dates.
                3. Extract jobTitle, companyName, and jobLocation from the pasted job details block below.
                4. Write a tailored coverLetter in tone: ${request.tone.label}.
                5. Generate 3 thorough STAR criteria statements (Situation, Task, Action, Result) grounded in the candidate's real roles.
                6. Provide an honest ATS Audit with overallScore (0-100), formattingIntegrityScore (0-100), impactVerbsScore (0-100), keywordDensityPercent, matchedKeywords, missingKeywords, complianceChecklist, and recommendations.
                7. $vipPrompt

                PASTED JOB DETAILS & INSTRUCTIONS:
                $jobInput

                MASTER CANDIDATE PROFILE:
                $resumeContextJson
            """.trimIndent()

            onStageProgress(TailorStage.MATCHING_EXPERIENCE)
            val response = withTimeout(AI_TIMEOUT_MS) {
                onStageProgress(TailorStage.TAILORING_RESUME)
                val res = tailorModel.generateContent(prompt)
                onStageProgress(TailorStage.DRAFTING_LETTERS)
                res
            }

            onStageProgress(TailorStage.AUDITING_SCORE)
            val jsonText = response.text ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))
            val json = JSONObject(jsonText)

            val jobTitle = json.optString("jobTitle").ifBlank { "Target Role" }
            val companyName = json.optString("companyName").trim()
            val jobLocation = json.optString("jobLocation").trim()
            val tailoredSummary = json.optString("tailoredSummary").ifBlank { resume.summary }

            val tailoredBulletsJson = json.optJSONArray("tailoredExperienceBullets") ?: JSONArray()
            val updatedExperiences = resume.experience.mapIndexed { idx, original ->
                val matchObj = (0 until tailoredBulletsJson.length())
                    .map { tailoredBulletsJson.optJSONObject(it) }
                    .firstOrNull { obj ->
                        obj != null && (
                            obj.optString("company").equals(original.company, ignoreCase = true) ||
                                obj.optString("role").equals(original.role, ignoreCase = true)
                            )
                    } ?: tailoredBulletsJson.optJSONObject(idx)

                val bullets = matchObj?.optJSONArray("achievements")?.toStringList().orEmpty()
                original.copy(
                    achievements = if (bullets.isNotEmpty()) bullets else original.achievements
                )
            }

            val tailoredResume = resume.copy(
                summary = tailoredSummary,
                experience = updatedExperiences
            )

            val starArray = json.optJSONArray("starStatements") ?: JSONArray()
            val starStatements = (0 until starArray.length()).mapNotNull { i ->
                val s = starArray.optJSONObject(i) ?: return@mapNotNull null
                StarCriterion(
                    id = "star_${i + 1}",
                    criterion = s.optString("criterion"),
                    situation = s.optString("situation"),
                    task = s.optString("task"),
                    action = s.optString("action"),
                    result = s.optString("result")
                )
            }

            val auditObj = json.optJSONObject("atsAudit") ?: JSONObject()
            val checklistArr = auditObj.optJSONArray("complianceChecklist") ?: JSONArray()
            val atsAudit = AtsAuditReport(
                overallScore = auditObj.optInt("overallScore", 78).coerceIn(0, 100),
                formattingIntegrityScore = auditObj.optInt("formattingIntegrityScore", 90).coerceIn(0, 100),
                impactVerbsScore = auditObj.optInt("impactVerbsScore", 82).coerceIn(0, 100),
                keywordDensityPercent = auditObj.optDouble("keywordDensityPercent", 3.2),
                matchedKeywords = auditObj.optJSONArray("matchedKeywords")?.toStringList().orEmpty(),
                missingKeywords = auditObj.optJSONArray("missingKeywords")?.toStringList().orEmpty(),
                complianceChecklist = (0 until checklistArr.length()).mapNotNull { i ->
                    val c = checklistArr.optJSONObject(i) ?: return@mapNotNull null
                    ComplianceCheckItem(
                        title = c.optString("title"),
                        passed = c.optBoolean("passed", true),
                        detail = c.optString("detail")
                    )
                },
                recommendations = auditObj.optJSONArray("recommendations")?.toStringList().orEmpty()
            )

            val interviewPrep = if (membershipTier == MembershipTier.PLATINUM) {
                json.optJSONArray("interviewQaPrep")?.toStringList().orEmpty()
            } else {
                emptyList()
            }

            val pkg = TailoredPackage(
                jobTitle = jobTitle,
                companyName = companyName,
                jobLocation = jobLocation,
                verifiedExperienceStatement = expLabel,
                tailoredResume = tailoredResume,
                tailoredResumePlainText = formatResumePlainText(tailoredResume, expLabel),
                coverLetter = json.optString("coverLetter"),
                coverLetterTone = request.tone,
                starStatements = starStatements,
                personalStatementHeader = resume.contact.formattedHeaderBlock(),
                atsAudit = atsAudit,
                interviewQaPrep = interviewPrep,
                generatedAt = ExperienceCalculator.todayIsoDate()
            )
            Result.success(pkg)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Tailoring timed out", e)
            Result.failure(Exception("Tailoring timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to tailor application", e)
            Result.failure(e)
        }
    }

    override suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String> {
        val prompt = """
            Write an executive cover letter for the job details below in tone: ${tone.label}.
            Include the candidate's contact header at the top:
            ${resume.contact.formattedHeaderBlock()}
            Date: ${ExperienceCalculator.todayIsoDate()}
            Candidate verified experience: ${verifiedExperience.formattedLabel} (state accurately without exaggeration).
            Candidate summary: ${resume.summary}
            Candidate skills: ${resume.skills.allSkills.joinToString(", ")}
            Job details: ${request.jobDetailsInput}
            Return only the plain-text cover letter ready to copy or export.
        """.trimIndent()

        return try {
            val sb = StringBuilder()
            withTimeout(AI_TIMEOUT_MS) {
                textStreamModel.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
            }
            val resultText = sb.toString().trim()
            if (resultText.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty cover letter."))
            } else {
                Result.success(resultText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cover letter regeneration timed out", e)
            Result.failure(Exception("Cover letter generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to regenerate cover letter", e)
            Result.failure(e)
        }
    }

    override suspend fun searchMatchingJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult> {
        val role = roleQuery.trim().ifBlank {
            resume?.experience?.firstOrNull()?.role ?: "Software Engineer"
        }
        val location = locationQuery.trim().ifBlank {
            resume?.contact?.location?.ifBlank { "London, UK" } ?: "London, UK"
        }
        val skillsSummary = resume?.skills?.allSkills?.take(12)?.joinToString(", ").orEmpty()

        val prompt = """
            Generate 4 realistic direct-employer job opportunities and 3 specialist recruitment agencies matching:
            Role: $role
            Location: $location
            Candidate Verified Experience: ${verifiedExperience.formattedLabel}
            Candidate Skills: $skillsSummary
            Provide real official company career page URLs where known (e.g., https://monzo.com/careers/, https://wise.jobs/, etc.) and realistic UK/global specialist recruitment agencies with outreach tips.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                jobsModel.generateContent(prompt)
            }
            val jsonText = response.text ?: return Result.failure(IllegalStateException("Gemini returned empty job results."))
            val json = JSONObject(jsonText)

            val encRole = URLEncoder.encode(role, "UTF-8")
            val encLoc = URLEncoder.encode(location, "UTF-8")

            val jobsArray = json.optJSONArray("jobs") ?: JSONArray()
            val jobs = (0 until jobsArray.length()).mapNotNull { i ->
                val j = jobsArray.optJSONObject(i) ?: return@mapNotNull null
                val title = j.optString("title").ifBlank { role }
                val mode = when (j.optString("workMode").uppercase(Locale.US)) {
                    "REMOTE" -> WorkMode.REMOTE
                    "ONSITE" -> WorkMode.ONSITE
                    else -> WorkMode.HYBRID
                }
                val itemEncTitle = URLEncoder.encode(title, "UTF-8")
                DirectJobRole(
                    id = "job_${i + 1}",
                    title = title,
                    company = j.optString("company"),
                    location = j.optString("location").ifBlank { location },
                    workMode = mode,
                    matchScore = j.optInt("matchScore", 82).coerceIn(40, 99),
                    experienceRequired = j.optString("experienceRequired"),
                    salaryRange = j.optString("salaryRange"),
                    matchedSkills = j.optJSONArray("matchedSkills")?.toStringList().orEmpty(),
                    description = j.optString("description"),
                    companyCareersUrl = j.optString("companyCareersUrl").ifBlank {
                        "https://www.google.com/search?q=$itemEncTitle+careers"
                    },
                    linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$itemEncTitle&location=$encLoc",
                    indeedUrl = "https://uk.indeed.com/jobs?q=$itemEncTitle&l=$encLoc",
                    reedUrl = "https://www.reed.co.uk/jobs?keywords=$itemEncTitle&location=$encLoc",
                    googleJobsUrl = "https://www.google.com/search?q=$itemEncTitle+jobs+in+$encLoc"
                )
            }

            val agenciesArray = json.optJSONArray("recruitmentAgencies") ?: JSONArray()
            val agencies = (0 until agenciesArray.length()).mapNotNull { i ->
                val a = agenciesArray.optJSONObject(i) ?: return@mapNotNull null
                RecruitmentAgency(
                    id = "ag_${i + 1}",
                    name = a.optString("name"),
                    specialization = a.optString("specialization"),
                    location = a.optString("location").ifBlank { location },
                    typicalRoles = a.optJSONArray("typicalRoles")?.toStringList().orEmpty(),
                    outreachTip = a.optString("outreachTip"),
                    email = a.optString("email"),
                    phone = a.optString("phone"),
                    websiteUrl = a.optString("websiteUrl").ifBlank {
                        "https://www.google.com/search?q=$encRole+recruitment+agency+$encLoc"
                    }
                )
            }

            Result.success(JobSearchResult(jobs = jobs, recruitmentAgencies = agencies))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Job search timed out", e)
            Result.failure(Exception("Job search timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to search jobs with Firebase AI", e)
            Result.failure(e)
        }
    }

    private fun parseResumeJson(json: JSONObject): ResumeData {
        val c = json.optJSONObject("contact") ?: JSONObject()
        val contact = ContactInfo(
            fullName = c.optString("fullName"),
            email = c.optString("email"),
            phone = c.optString("phone"),
            location = c.optString("location"),
            address = c.optString("address"),
            postCode = c.optString("postCode"),
            country = c.optString("country"),
            linkedin = c.optString("linkedin"),
            github = c.optString("github"),
            portfolio = c.optString("portfolio")
        )

        val expArray = json.optJSONArray("experience") ?: JSONArray()
        val experiences = (0 until expArray.length()).mapNotNull { i ->
            val e = expArray.optJSONObject(i) ?: return@mapNotNull null
            ExperienceItem(
                id = "exp_${UUID.randomUUID().toString().take(6)}",
                company = e.optString("company"),
                role = e.optString("role"),
                location = e.optString("location"),
                startDate = e.optString("startDate"),
                endDate = e.optString("endDate"),
                current = e.optBoolean("current", false),
                achievements = e.optJSONArray("achievements")?.toStringList().orEmpty()
            )
        }

        val skillsObj = json.optJSONObject("skills") ?: JSONObject()
        val skills = SkillsProfile(
            technical = skillsObj.optJSONArray("technical")?.toStringList().orEmpty(),
            soft = skillsObj.optJSONArray("soft")?.toStringList().orEmpty(),
            toolsAndFrameworks = skillsObj.optJSONArray("toolsAndFrameworks")?.toStringList().orEmpty(),
            certifications = skillsObj.optJSONArray("certifications")?.toStringList().orEmpty()
        )

        val eduArray = json.optJSONArray("education") ?: JSONArray()
        val education = (0 until eduArray.length()).mapNotNull { i ->
            val ed = eduArray.optJSONObject(i) ?: return@mapNotNull null
            EducationItem(
                id = "edu_${i + 1}",
                institution = ed.optString("institution"),
                degree = ed.optString("degree"),
                fieldOfStudy = ed.optString("fieldOfStudy"),
                startDate = ed.optString("startDate"),
                endDate = ed.optString("endDate"),
                grade = ed.optString("grade")
            )
        }

        val projArray = json.optJSONArray("projects") ?: JSONArray()
        val projects = (0 until projArray.length()).mapNotNull { i ->
            val p = projArray.optJSONObject(i) ?: return@mapNotNull null
            ProjectItem(
                id = "proj_${i + 1}",
                name = p.optString("name"),
                description = p.optString("description"),
                technologies = p.optJSONArray("technologies")?.toStringList().orEmpty(),
                link = p.optString("link")
            )
        }

        return ResumeData(
            contact = contact,
            summary = json.optString("summary"),
            strengths = json.optJSONArray("strengths")?.toStringList().orEmpty(),
            experience = experiences,
            skills = skills,
            education = education,
            projects = projects
        )
    }

    private fun resumeToPromptJson(resume: ResumeData, verifiedExpLabel: String): String {
        val root = JSONObject()
        root.put("verifiedTotalExperience", verifiedExpLabel)
        root.put("fullName", resume.contact.fullName)
        root.put("location", resume.contact.location)
        root.put("summary", resume.summary)
        root.put("skills", JSONArray(resume.skills.allSkills))
        val expArr = JSONArray()
        resume.experience.forEach { exp ->
            expArr.put(
                JSONObject().apply {
                    put("company", exp.company)
                    put("role", exp.role)
                    put("location", exp.location)
                    put("startDate", exp.startDate)
                    put("endDate", if (exp.current) "Present" else exp.endDate)
                    put("achievements", JSONArray(exp.achievements))
                }
            )
        }
        root.put("experience", expArr)
        return root.toString()
    }

    private fun formatResumePlainText(resume: ResumeData, expLabel: String): String = buildString {
        appendLine(resume.contact.formattedHeaderBlock())
        appendLine()
        appendLine("PROFESSIONAL SUMMARY ($expLabel Verified Experience)")
        appendLine(resume.summary)
        appendLine()
        appendLine("CORE SKILLS")
        appendLine(resume.skills.allSkills.joinToString(" • "))
        appendLine()
        appendLine("EXPERIENCE")
        resume.experience.forEach { exp ->
            appendLine("${exp.role} | ${exp.company} (${exp.startDate} – ${if (exp.current) "Present" else exp.endDate})")
            exp.achievements.forEach { appendLine("• $it") }
            appendLine()
        }
        if (resume.education.isNotEmpty()) {
            appendLine("EDUCATION")
            resume.education.forEach { edu ->
                appendLine("${edu.degree} ${edu.fieldOfStudy} — ${edu.institution} (${edu.endDate})")
            }
        }
    }.trim()

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
}
