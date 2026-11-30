package com.devekene.zapapply.data.ai

import android.graphics.Bitmap
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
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
}
