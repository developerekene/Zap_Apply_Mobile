package com.devekene.zapapply.data.builtin

import android.content.Context
import android.graphics.Bitmap
import com.devekene.zapapply.data.ai.AiRepository
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.VerifiedExperience

/**
 * Built-in repository handling CV parsing, 1-Click Tailor Studio, cover letter generation,
 * ATS audits, STAR statements, and live internet job search without external backend services.
 */
class BuiltInCareerRepository(
    appContext: Context? = null,
    private val jobsFetcher: LiveInternetJobsFetcher = LiveInternetJobsFetcher(appContext)
) : AiRepository {

    override suspend fun parseResume(
        rawText: String,
        fileName: String?,
        mimeType: String?,
        imageBitmap: Bitmap?
    ): Result<ResumeData> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        runCatching {
            BuiltInCvParser.parse(
                rawText = rawText,
                fileName = fileName,
                hasImageOnly = imageBitmap != null && rawText.isBlank()
            )
        }
    }

    override suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage> {
        return BuiltInTailorEngine.tailorApplication(
            request = request,
            resume = resume,
            verifiedExperience = verifiedExperience,
            membershipTier = membershipTier,
            onStageProgress = onStageProgress
        )
    }

    override suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String> {
        return BuiltInTailorEngine.regenerateCoverLetter(
            request = request,
            resume = resume,
            verifiedExperience = verifiedExperience,
            tone = tone
        )
    }

    override suspend fun searchMatchingJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult> {
        return jobsFetcher.searchJobs(
            roleQuery = roleQuery,
            locationQuery = locationQuery,
            resume = resume,
            verifiedExperience = verifiedExperience
        )
    }
}
