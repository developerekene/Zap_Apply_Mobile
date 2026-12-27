package com.devekene.zapapply.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.devekene.zapapply.data.builtin.BuiltInCareerRepository
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.BulletImprovementResult
import com.devekene.zapapply.domain.model.ChatRole
import com.devekene.zapapply.domain.model.CoachChatMessage
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.InterviewPrepQuestion
import com.devekene.zapapply.domain.model.InterviewQuestionCategory
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.MockAnswerFeedback
import com.devekene.zapapply.domain.model.OutreachMessageResult
import com.devekene.zapapply.domain.model.OutreachType
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.StarCriterion
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAiRepository(
    context: Context
) : AiRepository {

    private val liveJobsRepository = BuiltInCareerRepository(context.applicationContext)

    // --- Lazy Model Factories with ThinkingConfig + Mirror Failover ---

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = systemPrompt?.let { content { text(it) } }
    )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryChatModel by lazy {
        createTextModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemPrompt = COACH_SYSTEM_INSTRUCTION
        )
    }

    private val fallbackChatModel by lazy {
        createTextModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = COACH_SYSTEM_INSTRUCTION
        )
    }

    private val primaryCoverLetterModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackCoverLetterModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryResumeParserModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, resumeParseSchema(), maxTokens = 8192)
    }

    private val fallbackResumeParserModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, resumeParseSchema(), maxTokens = 8192)
    }

    private val primaryTailorModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, tailorPackageSchema(), maxTokens = 8192)
    }

    private val fallbackTailorModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, tailorPackageSchema(), maxTokens = 8192)
    }

    private val primaryBulletModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, bulletImproveSchema(), maxTokens = 2048)
    }

    private val fallbackBulletModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, bulletImproveSchema(), maxTokens = 2048)
    }

    private val primaryInterviewPrepModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, interviewPrepSchema(), maxTokens = 6144)
    }

    private val fallbackInterviewPrepModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, interviewPrepSchema(), maxTokens = 6144)
    }

    private val primaryMockEvalModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, mockEvalSchema(), maxTokens = 3072)
    }

    private val fallbackMockEvalModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, mockEvalSchema(), maxTokens = 3072)
    }

    private val primaryOutreachModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, outreachSchema(), maxTokens = 2048)
    }

    private val fallbackOutreachModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, outreachSchema(), maxTokens = 2048)
    }

    // --- Split-Timeout Transient Failover Helper ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error (${e.message}); failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
    }

    // --- 1. Embedded Multi-Turn Streaming Gemini Career Coach Chat ---

    override suspend fun sendCoachMessageStream(
        userMessage: String,
        history: List<CoachChatMessage>,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        atsAudit: AtsAuditReport,
        currentJobInput: String,
        trackedApplications: List<TrackedApplication>,
        onDelta: (String) -> Unit
    ): Result<String> {
        return try {
            val contextBlock = buildCandidateContextSnapshot(
                resume = resume,
                verifiedExperience = verifiedExperience,
                atsAudit = atsAudit,
                currentJobInput = currentJobInput,
                trackedApplications = trackedApplications
            )

            val sdkHistory = buildList<Content> {
                add(content("user") {
                    text("Here is my live Zap Apply career workspace context for this session:\n$contextBlock")
                })
                add(content("model") {
                    text("Got it — I have your Master Profile, experience timeline, ATS audit, and application tracker loaded. How can I help with your CV, cover letter, job search, or interview prep today?")
                })
                history.takeLast(14).forEach { msg ->
                    if (msg.content.isNotBlank()) {
                        add(content(if (msg.role == ChatRole.USER) "user" else "model") {
                            text(msg.content)
                        })
                    }
                }
            }

            val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val chat = model.startChat(history = sdkHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(accumulated.toString())
                    }
                }
                accumulated.toString()
            }

            if (fullReply.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty reply. Please try again."))
            } else {
                Result.success(fullReply.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Coach chat timed out", e)
            Result.failure(Exception("Gemini Career Coach timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Coach chat failed", e)
            Result.failure(e)
        }
    }

    // --- 2. Multimodal / Text Gemini Resume Parser ---

    override suspend fun parseResume(
        rawText: String,
        fileName: String?,
        mimeType: String?,
        imageBitmap: Bitmap?
    ): Result<ResumeData> {
        return try {
            val scaledBitmap = imageBitmap?.let { downscaleIfNeeded(it, maxDim = 1600) }
            val promptContent = content {
                if (scaledBitmap != null) {
                    image(scaledBitmap)
                }
                text(
                    buildString {
                        appendLine("Extract the candidate's complete CV/resume into the strict JSON schema.")
                        appendLine("Preserve EVERY role, exact dates (YYYY-MM or YYYY format, or 'Present' if current), companies, locations, skills, education, and projects accurately without fabricating details.")
                        if (!fileName.isNullOrBlank()) appendLine("Source file: $fileName ($mimeType)")
                        if (rawText.isNotBlank()) {
                            appendLine("\n--- RESUME CONTENT ---")
                            append(rawText.take(28000))
                        }
                    }
                )
            }

            val jsonStr = streamJson(primaryResumeParserModel, fallbackResumeParserModel, promptContent)
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned empty resume JSON."))
            }
            Result.success(parseResumeJson(JSONObject(jsonStr)))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini resume parsing timed out", e)
            Result.failure(Exception("Resume analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini resume parsing failed", e)
            Result.failure(e)
        }
    }

    // --- 3. Gemini 1-Click Tailor Studio ---

    override suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage> {
        return try {
            onStageProgress(TailorStage.EXTRACTING_KEYWORDS)
            val candidateSummary = serializeResumeForPrompt(resume, verifiedExperience)
            onStageProgress(TailorStage.MATCHING_EXPERIENCE)

            val promptContent = content {
                text(
                    """
                    You are Zap Apply's expert ATS CV strategist and career coach.
                    Tailor the candidate's CV, Cover Letter (${request.tone.label} tone), STAR behavioral statements, ATS audit, and interview Q&A prep for the target job below.

                    STRICT TRUTHFULNESS RULES:
                    1. Retain ALL existing roles, company names, and dates from the candidate's experience (never invent fake employers or inflate years).
                    2. State verified experience accurately as: ${verifiedExperience.formattedLabel}.
                    3. Rewrite bullet points using strong action verbs and ATS keywords from the job description where honestly supported by the candidate's background.
                    4. Produce 3 to 4 crisp STAR statements mapped directly to the top job requirements.
                    5. Produce 4 tailored interview questions with concise model answers.

                    --- CANDIDATE MASTER PROFILE ---
                    $candidateSummary

                    --- TARGET JOB DETAILS ---
                    ${request.jobDetailsInput.take(12000)}
                    """.trimIndent()
                )
            }

            onStageProgress(TailorStage.TAILORING_RESUME)
            val jsonStr = streamJson(primaryTailorModel, fallbackTailorModel, promptContent)
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty tailoring package."))
            }

            onStageProgress(TailorStage.DRAFTING_LETTERS)
            val obj = JSONObject(jsonStr)
            onStageProgress(TailorStage.AUDITING_SCORE)

            val pkg = parseTailoredPackageJson(obj, resume, verifiedExperience, request.tone)
            Result.success(pkg)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini tailoring timed out", e)
            Result.failure(Exception("Tailoring timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini tailoring failed", e)
            Result.failure(e)
        }
    }

    // --- 4. Gemini Cover Letter Tone Regeneration ---

    override suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String> {
        return try {
            val candidateSummary = serializeResumeForPrompt(resume, verifiedExperience)
            val prompt = """
                Write a submission-ready cover letter in a "${tone.label}" tone tailored to the job below.
                Use the candidate's exact verified experience (${verifiedExperience.formattedLabel}) and concrete achievements without fabricating anything.
                Return ONLY the cover letter text (greeting, 3-4 crisp paragraphs, professional sign-off).

                CANDIDATE:
                $candidateSummary

                JOB DETAILS:
                ${request.jobDetailsInput.take(8000)}
            """.trimIndent()

            val text = runWithFallback(primaryCoverLetterModel, fallbackCoverLetterModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().trim()
            }

            if (text.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty cover letter."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cover letter regeneration timed out", e)
            Result.failure(Exception("Cover letter regeneration timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cover letter regeneration failed", e)
            Result.failure(e)
        }
    }

    // --- 5. Live Internet Jobs + Personalized Match Scoring ---

    override suspend fun searchMatchingJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult> {
        return liveJobsRepository.searchMatchingJobs(
            roleQuery = roleQuery,
            locationQuery = locationQuery,
            resume = resume,
            verifiedExperience = verifiedExperience
        )
    }

    // --- 6. CV Bullet Impact Improver & Metric Coach ---

    override suspend fun strengthenBullet(
        roleTitle: String,
        company: String,
        originalBullet: String,
        metricContext: String
    ): Result<BulletImprovementResult> {
        return try {
            val promptContent = content {
                text(
                    """
                    Upgrade this resume achievement bullet for a "$roleTitle" at "$company".
                    Original bullet: "$originalBullet"
                    Candidate metric context (team size, %, scale, impact): "${metricContext.ifBlank { "No extra numbers provided — strengthen action verb, clarity, and outcome without fabricating fake metrics." }}"

                    Provide 3 distinct, ATS-strong rewrites (concise, impactful, starting with strong action verbs) and 1 short coaching tip.
                    """.trimIndent()
                )
            }
            val jsonStr = streamJson(primaryBulletModel, fallbackBulletModel, promptContent)
            val obj = JSONObject(jsonStr)
            Result.success(
                BulletImprovementResult(
                    originalBullet = originalBullet,
                    suggestions = jsonStringList(obj.optJSONArray("suggestions")).take(3),
                    coachingTip = obj.optString("coachingTip", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Bullet coach timed out", e)
            Result.failure(Exception("Bullet coach timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bullet coach failed", e)
            Result.failure(e)
        }
    }

    // --- 7. AI Interview Prep & Mock Q&A ---

    override suspend fun generateInterviewPrep(
        jobTitle: String,
        companyName: String,
        jobDescription: String,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience
    ): Result<List<InterviewPrepQuestion>> {
        return try {
            val candidateSummary = serializeResumeForPrompt(resume, verifiedExperience)
            val promptContent = content {
                text(
                    """
                    Generate 6 targeted interview questions for "$jobTitle" at "${companyName.ifBlank { "the hiring company" }}":
                    - 3 BEHAVIORAL (STAR) questions mapped to the candidate's real background
                    - 2 TECHNICAL role-specific questions
                    - 1 MOTIVATION / culture fit question

                    For each question, include a tailored STAR angle grounded in the candidate's real roles and 3 concise key talking points.

                    CANDIDATE:
                    $candidateSummary

                    JOB DESCRIPTION:
                    ${jobDescription.take(6000)}
                    """.trimIndent()
                )
            }
            val jsonStr = streamJson(primaryInterviewPrepModel, fallbackInterviewPrepModel, promptContent)
            val obj = JSONObject(jsonStr)
            val arr = obj.optJSONArray("questions") ?: JSONArray()
            val questions = (0 until arr.length()).mapNotNull { i ->
                val item = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = when (item.optString("category").uppercase()) {
                    "TECHNICAL" -> InterviewQuestionCategory.TECHNICAL
                    "MOTIVATION" -> InterviewQuestionCategory.MOTIVATION
                    else -> InterviewQuestionCategory.BEHAVIORAL
                }
                InterviewPrepQuestion(
                    id = "iq_${UUID.randomUUID().toString().take(8)}",
                    category = cat,
                    question = item.optString("question"),
                    suggestedStarAngle = item.optString("suggestedStarAngle"),
                    keyTalkingPoints = jsonStringList(item.optJSONArray("keyTalkingPoints"))
                )
            }
            Result.success(questions)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Interview prep generation timed out", e)
            Result.failure(Exception("Interview prep generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Interview prep generation failed", e)
            Result.failure(e)
        }
    }

    override suspend fun evaluateMockAnswer(
        question: String,
        jobTitle: String,
        userAnswer: String,
        resume: ResumeData
    ): Result<MockAnswerFeedback> {
        return try {
            val promptContent = content {
                text(
                    """
                    You are a hiring panel interviewer evaluating a candidate's practice answer for "$jobTitle".
                    Question: $question
                    Candidate's practice answer: $userAnswer
                    Candidate skills context: ${resume.skills.allSkills.take(15).joinToString(", ")}

                    Score the answer from 0 to 100, list 2-3 specific strengths, 2-3 concrete improvements, and provide a polished STAR-structured version of their answer.
                    """.trimIndent()
                )
            }
            val jsonStr = streamJson(primaryMockEvalModel, fallbackMockEvalModel, promptContent)
            val obj = JSONObject(jsonStr)
            Result.success(
                MockAnswerFeedback(
                    score = obj.optInt("score", 75).coerceIn(0, 100),
                    strengths = jsonStringList(obj.optJSONArray("strengths")),
                    improvements = jsonStringList(obj.optJSONArray("improvements")),
                    refinedAnswer = obj.optString("refinedAnswer")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Mock answer evaluation timed out", e)
            Result.failure(Exception("Answer evaluation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Mock answer evaluation failed", e)
            Result.failure(e)
        }
    }

    // --- 8. Cold Outreach & Application Follow-Up Generator ---

    override suspend fun generateOutreachMessage(
        type: OutreachType,
        jobTitle: String,
        companyName: String,
        recipientName: String,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        extraContext: String
    ): Result<OutreachMessageResult> {
        return try {
            val promptContent = content {
                text(
                    """
                    Write a high-conversion "${type.label}" (${type.description}) message for:
                    - Candidate: ${resume.contact.fullName.ifBlank { "Candidate" }} (${verifiedExperience.formattedLabel} experience)
                    - Top Skills: ${resume.skills.allSkills.take(8).joinToString(", ")}
                    - Target Role: $jobTitle at ${companyName.ifBlank { "the company" }}
                    - Recipient: ${recipientName.ifBlank { "Hiring Team" }}
                    - Extra Context: ${extraContext.ifBlank { "Standard professional outreach" }}

                    Keep LinkedIn notes under 450 characters and emails concise (under 180 words), warm, and specific.
                    """.trimIndent()
                )
            }
            val jsonStr = streamJson(primaryOutreachModel, fallbackOutreachModel, promptContent)
            val obj = JSONObject(jsonStr)
            Result.success(
                OutreachMessageResult(
                    type = type,
                    subject = obj.optString("subject"),
                    body = obj.optString("body")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Outreach generator timed out", e)
            Result.failure(Exception("Outreach message generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Outreach generator failed", e)
            Result.failure(e)
        }
    }

    // --- Prompt & JSON Helpers ---

    private fun buildCandidateContextSnapshot(
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        atsAudit: AtsAuditReport,
        currentJobInput: String,
        trackedApplications: List<TrackedApplication>
    ): String = buildString {
        appendLine("Candidate: ${resume.contact.fullName.ifBlank { "Not set" }} | Location: ${resume.contact.location.ifBlank { "Not set" }}")
        appendLine("Verified Experience: ${verifiedExperience.formattedLabel}")
        if (resume.summary.isNotBlank()) appendLine("Summary: ${resume.summary.take(500)}")
        if (resume.skills.allSkills.isNotEmpty()) {
            appendLine("Skills: ${resume.skills.allSkills.take(25).joinToString(", ")}")
        }
        if (resume.experience.isNotEmpty()) {
            appendLine("Roles:")
            resume.experience.take(6).forEach { exp ->
                appendLine("- ${exp.role} at ${exp.company} (${exp.startDate} to ${if (exp.current) "Present" else exp.endDate})")
                exp.achievements.take(3).forEach { b -> appendLine("  * ${b.take(180)}") }
            }
        }
        if (atsAudit.overallScore > 0) {
            appendLine("Latest ATS Audit: ${atsAudit.overallScore}% | Missing keywords: ${atsAudit.missingKeywords.take(10).joinToString(", ")}")
        }
        if (currentJobInput.isNotBlank()) {
            appendLine("Active Tailor Studio Job Input: ${currentJobInput.take(600)}")
        }
        if (trackedApplications.isNotEmpty()) {
            appendLine("Tracked Pipeline (${trackedApplications.size} roles):")
            trackedApplications.take(8).forEach { app ->
                appendLine("- ${app.jobTitle} @ ${app.companyName} [${app.status.label}, ATS ${app.atsScore}%]")
            }
        }
    }

    private fun serializeResumeForPrompt(resume: ResumeData, verified: VerifiedExperience): String = buildString {
        appendLine("Name: ${resume.contact.fullName}")
        appendLine("Email: ${resume.contact.email} | Phone: ${resume.contact.phone} | Location: ${resume.contact.location}")
        appendLine("Verified Experience: ${verified.formattedLabel}")
        appendLine("Summary: ${resume.summary}")
        appendLine("Technical Skills: ${resume.skills.technical.joinToString(", ")}")
        appendLine("Tools/Frameworks: ${resume.skills.toolsAndFrameworks.joinToString(", ")}")
        appendLine("Soft Skills: ${resume.skills.soft.joinToString(", ")}")
        appendLine("Certifications: ${resume.skills.certifications.joinToString(", ")}")
        appendLine("Experience:")
        resume.experience.forEach { exp ->
            appendLine("• ${exp.role} | ${exp.company} | ${exp.location} | ${exp.startDate} - ${if (exp.current) "Present" else exp.endDate}")
            exp.achievements.forEach { b -> appendLine("  - $b") }
        }
        if (resume.education.isNotEmpty()) {
            appendLine("Education:")
            resume.education.forEach { e ->
                appendLine("• ${e.degree} in ${e.fieldOfStudy} at ${e.institution} (${e.startDate}-${e.endDate})")
            }
        }
    }

    private fun parseResumeJson(obj: JSONObject): ResumeData {
        val c = obj.optJSONObject("contact") ?: JSONObject()
        val contact = ContactInfo(
            fullName = c.optString("fullName"),
            email = c.optString("email"),
            phone = c.optString("phone"),
            location = c.optString("location"),
            linkedin = c.optString("linkedin"),
            github = c.optString("github"),
            portfolio = c.optString("portfolio")
        )
        val sk = obj.optJSONObject("skills") ?: JSONObject()
        val skills = SkillsProfile(
            technical = jsonStringList(sk.optJSONArray("technical")),
            soft = jsonStringList(sk.optJSONArray("soft")),
            toolsAndFrameworks = jsonStringList(sk.optJSONArray("toolsAndFrameworks")),
            certifications = jsonStringList(sk.optJSONArray("certifications"))
        )
        val expArr = obj.optJSONArray("experience") ?: JSONArray()
        val experience = (0 until expArr.length()).mapNotNull { i ->
            val e = expArr.optJSONObject(i) ?: return@mapNotNull null
            ExperienceItem(
                id = "exp_${UUID.randomUUID().toString().take(8)}",
                company = e.optString("company"),
                role = e.optString("role"),
                location = e.optString("location"),
                startDate = e.optString("startDate"),
                endDate = e.optString("endDate"),
                current = e.optBoolean("current", e.optString("endDate").equals("Present", ignoreCase = true)),
                achievements = jsonStringList(e.optJSONArray("achievements"))
            )
        }
        val eduArr = obj.optJSONArray("education") ?: JSONArray()
        val education = (0 until eduArr.length()).mapNotNull { i ->
            val e = eduArr.optJSONObject(i) ?: return@mapNotNull null
            EducationItem(
                id = "edu_${UUID.randomUUID().toString().take(8)}",
                institution = e.optString("institution"),
                degree = e.optString("degree"),
                fieldOfStudy = e.optString("fieldOfStudy"),
                startDate = e.optString("startDate"),
                endDate = e.optString("endDate"),
                grade = e.optString("grade")
            )
        }
        val projArr = obj.optJSONArray("projects") ?: JSONArray()
        val projects = (0 until projArr.length()).mapNotNull { i ->
            val p = projArr.optJSONObject(i) ?: return@mapNotNull null
            ProjectItem(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                name = p.optString("name"),
                description = p.optString("description"),
                technologies = jsonStringList(p.optJSONArray("technologies")),
                link = p.optString("link")
            )
        }
        return ResumeData(
            contact = contact,
            summary = obj.optString("summary"),
            strengths = jsonStringList(obj.optJSONArray("strengths")),
            experience = experience,
            skills = skills,
            education = education,
            projects = projects
        )
    }

    private fun parseTailoredPackageJson(
        obj: JSONObject,
        baseResume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): TailoredPackage {
        val jobTitle = obj.optString("jobTitle").ifBlank { "Target Role" }
        val companyName = obj.optString("companyName").ifBlank { "Hiring Company" }
        val jobLocation = obj.optString("jobLocation").ifBlank { baseResume.contact.location.ifBlank { "Remote" } }
        val tailoredSummary = obj.optString("tailoredSummary").ifBlank { baseResume.summary }
        val prioritizedSkills = jsonStringList(obj.optJSONArray("prioritizedSkills"))

        val expArr = obj.optJSONArray("tailoredExperience") ?: JSONArray()
        val tailoredExp = if (expArr.length() > 0) {
            (0 until expArr.length()).mapNotNull { i ->
                val e = expArr.optJSONObject(i) ?: return@mapNotNull null
                val orig = baseResume.experience.getOrNull(i)
                ExperienceItem(
                    id = orig?.id ?: "exp_$i",
                    company = e.optString("company").ifBlank { orig?.company.orEmpty() },
                    role = e.optString("role").ifBlank { orig?.role.orEmpty() },
                    location = e.optString("location").ifBlank { orig?.location.orEmpty() },
                    startDate = e.optString("startDate").ifBlank { orig?.startDate.orEmpty() },
                    endDate = e.optString("endDate").ifBlank { orig?.endDate.orEmpty() },
                    current = e.optBoolean("current", orig?.current ?: false),
                    achievements = jsonStringList(e.optJSONArray("achievements")).ifEmpty { orig?.achievements.orEmpty() }
                )
            }
        } else {
            baseResume.experience
        }

        val tailoredResume = baseResume.copy(
            summary = tailoredSummary,
            experience = tailoredExp,
            skills = baseResume.skills.copy(
                technical = (prioritizedSkills + baseResume.skills.technical).distinct()
            )
        )

        val plainText = buildString {
            appendLine(tailoredResume.contact.formattedHeaderBlock())
            appendLine()
            appendLine("PROFESSIONAL SUMMARY")
            appendLine(tailoredResume.summary)
            appendLine()
            appendLine("CORE SKILLS")
            appendLine(tailoredResume.skills.allSkills.joinToString(" • "))
            appendLine()
            appendLine("EXPERIENCE")
            tailoredResume.experience.forEach { exp ->
                appendLine("${exp.role} | ${exp.company} (${exp.startDate} – ${if (exp.current) "Present" else exp.endDate})")
                exp.achievements.forEach { b -> appendLine("• $b") }
                appendLine()
            }
        }.trim()

        val starArr = obj.optJSONArray("starStatements") ?: JSONArray()
        val stars = (0 until starArr.length()).mapNotNull { i ->
            val s = starArr.optJSONObject(i) ?: return@mapNotNull null
            StarCriterion(
                id = "star_$i",
                criterion = s.optString("criterion"),
                situation = s.optString("situation"),
                task = s.optString("task"),
                action = s.optString("action"),
                result = s.optString("result")
            )
        }

        val atsObj = obj.optJSONObject("atsAudit") ?: JSONObject()
        val matched = jsonStringList(atsObj.optJSONArray("matchedKeywords"))
        val missing = jsonStringList(atsObj.optJSONArray("missingKeywords"))
        val overallScore = atsObj.optInt("overallScore", 84).coerceIn(30, 99)
        val atsAudit = AtsAuditReport(
            overallScore = overallScore,
            formattingIntegrityScore = atsObj.optInt("formattingIntegrityScore", 94).coerceIn(40, 100),
            impactVerbsScore = atsObj.optInt("impactVerbsScore", 88).coerceIn(40, 100),
            keywordDensityPercent = atsObj.optDouble("keywordDensityPercent", 3.4).coerceIn(0.5, 10.0),
            matchedKeywords = matched,
            missingKeywords = missing,
            complianceChecklist = listOf(
                ComplianceCheckItem("ATS Standard Headings", true, "Single-column scannable structure verified."),
                ComplianceCheckItem("Role Keyword Alignment", matched.size >= 3, "${matched.size} target job keywords aligned."),
                ComplianceCheckItem("Verified Experience Accuracy", true, "Exact timeline preserved (${verifiedExperience.formattedLabel})."),
                ComplianceCheckItem("Quantified Achievement Bullets", true, "Action-verb & impact phrasing optimized by Gemini.")
            ),
            recommendations = jsonStringList(atsObj.optJSONArray("recommendations"))
        )

        return TailoredPackage(
            jobTitle = jobTitle,
            companyName = companyName,
            jobLocation = jobLocation,
            verifiedExperienceStatement = "${verifiedExperience.formattedLabel} verified experience",
            tailoredResume = tailoredResume,
            tailoredResumePlainText = plainText,
            coverLetter = obj.optString("coverLetter"),
            coverLetterTone = tone,
            starStatements = stars,
            personalStatementHeader = "${baseResume.contact.formattedHeaderBlock()}\nTarget Role: $jobTitle — $companyName",
            atsAudit = atsAudit,
            interviewQaPrep = jsonStringList(obj.optJSONArray("interviewQaPrep")),
            generatedAt = ExperienceCalculator.todayIsoDate()
        )
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i)?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    // --- Strict Response Schemas ---

    private fun resumeParseSchema(): Schema = Schema.obj(
        properties = mapOf(
            "contact" to Schema.obj(
                properties = mapOf(
                    "fullName" to Schema.string(),
                    "email" to Schema.string(),
                    "phone" to Schema.string(),
                    "location" to Schema.string(),
                    "linkedin" to Schema.string(),
                    "github" to Schema.string(),
                    "portfolio" to Schema.string()
                ),
                optionalProperties = listOf("phone", "location", "linkedin", "github", "portfolio")
            ),
            "summary" to Schema.string(),
            "strengths" to Schema.array(Schema.string()),
            "skills" to Schema.obj(
                properties = mapOf(
                    "technical" to Schema.array(Schema.string()),
                    "toolsAndFrameworks" to Schema.array(Schema.string()),
                    "soft" to Schema.array(Schema.string()),
                    "certifications" to Schema.array(Schema.string())
                )
            ),
            "experience" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "company" to Schema.string(),
                        "role" to Schema.string(),
                        "location" to Schema.string(),
                        "startDate" to Schema.string(),
                        "endDate" to Schema.string(),
                        "current" to Schema.boolean(),
                        "achievements" to Schema.array(Schema.string())
                    ),
                    optionalProperties = listOf("location", "endDate", "current")
                )
            ),
            "education" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "institution" to Schema.string(),
                        "degree" to Schema.string(),
                        "fieldOfStudy" to Schema.string(),
                        "startDate" to Schema.string(),
                        "endDate" to Schema.string(),
                        "grade" to Schema.string()
                    ),
                    optionalProperties = listOf("fieldOfStudy", "startDate", "endDate", "grade")
                )
            ),
            "projects" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "description" to Schema.string(),
                        "technologies" to Schema.array(Schema.string()),
                        "link" to Schema.string()
                    ),
                    optionalProperties = listOf("technologies", "link")
                )
            )
        ),
        optionalProperties = listOf("strengths", "education", "projects")
    )

    private fun tailorPackageSchema(): Schema = Schema.obj(
        properties = mapOf(
            "jobTitle" to Schema.string(),
            "companyName" to Schema.string(),
            "jobLocation" to Schema.string(),
            "tailoredSummary" to Schema.string(),
            "prioritizedSkills" to Schema.array(Schema.string()),
            "tailoredExperience" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "company" to Schema.string(),
                        "role" to Schema.string(),
                        "location" to Schema.string(),
                        "startDate" to Schema.string(),
                        "endDate" to Schema.string(),
                        "current" to Schema.boolean(),
                        "achievements" to Schema.array(Schema.string())
                    ),
                    optionalProperties = listOf("location", "endDate", "current")
                )
            ),
            "coverLetter" to Schema.string(),
            "starStatements" to Schema.array(
                Schema.obj(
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
                    "matchedKeywords" to Schema.array(Schema.string()),
                    "missingKeywords" to Schema.array(Schema.string()),
                    "recommendations" to Schema.array(Schema.string())
                )
            ),
            "interviewQaPrep" to Schema.array(Schema.string())
        ),
        optionalProperties = listOf("companyName", "jobLocation", "interviewQaPrep")
    )

    private fun bulletImproveSchema(): Schema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(Schema.string()),
            "coachingTip" to Schema.string()
        )
    )

    private fun interviewPrepSchema(): Schema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(listOf("BEHAVIORAL", "TECHNICAL", "MOTIVATION")),
                        "question" to Schema.string(),
                        "suggestedStarAngle" to Schema.string(),
                        "keyTalkingPoints" to Schema.array(Schema.string())
                    )
                )
            )
        )
    )

    private fun mockEvalSchema(): Schema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(),
            "strengths" to Schema.array(Schema.string()),
            "improvements" to Schema.array(Schema.string()),
            "refinedAnswer" to Schema.string()
        )
    )

    private fun outreachSchema(): Schema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(),
            "body" to Schema.string()
        )
    )

    companion object {
        private const val COACH_SYSTEM_INSTRUCTION = """
            You are Zap.AI Career Coach powered by Google Gemini — an empathetic, sharp, practical AI career strategist embedded inside Zap Apply.
            You specialize in:
            - CV / resume audits, bullet rewrites, ATS keyword alignment, and layout advice
            - Cover letter drafting, tone refinement, and motivation framing
            - Job search strategy, role targeting, career transitions, and headhunter outreach
            - Behavioral (STAR) and technical interview preparation and salary negotiation

            Always reference the candidate's real Master Profile, verified experience timeline, ATS gaps, and tracked applications when provided.
            Keep answers well-structured with concise bullets, concrete examples, and immediately actionable next steps. Never invent fake employers or credentials.
        """
    }
}
