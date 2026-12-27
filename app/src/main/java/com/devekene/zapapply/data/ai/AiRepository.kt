package com.devekene.zapapply.data.ai

import android.graphics.Bitmap
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.BulletImprovementResult
import com.devekene.zapapply.domain.model.CoachChatMessage
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.InterviewPrepQuestion
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.MockAnswerFeedback
import com.devekene.zapapply.domain.model.OutreachMessageResult
import com.devekene.zapapply.domain.model.OutreachType
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.model.VerifiedExperience

interface AiRepository {
    suspend fun parseResume(
        rawText: String,
        fileName: String?,
        mimeType: String?,
        imageBitmap: Bitmap? = null
    ): Result<ResumeData>

    suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage>

    suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String>

    suspend fun searchMatchingJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult>

    suspend fun sendCoachMessageStream(
        userMessage: String,
        history: List<CoachChatMessage>,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        atsAudit: AtsAuditReport,
        currentJobInput: String,
        trackedApplications: List<TrackedApplication>,
        onDelta: (String) -> Unit
    ): Result<String>

    suspend fun strengthenBullet(
        roleTitle: String,
        company: String,
        originalBullet: String,
        metricContext: String
    ): Result<BulletImprovementResult>

    suspend fun generateInterviewPrep(
        jobTitle: String,
        companyName: String,
        jobDescription: String,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience
    ): Result<List<InterviewPrepQuestion>>

    suspend fun evaluateMockAnswer(
        question: String,
        jobTitle: String,
        userAnswer: String,
        resume: ResumeData
    ): Result<MockAnswerFeedback>

    suspend fun generateOutreachMessage(
        type: OutreachType,
        jobTitle: String,
        companyName: String,
        recipientName: String,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        extraContext: String
    ): Result<OutreachMessageResult>
}
