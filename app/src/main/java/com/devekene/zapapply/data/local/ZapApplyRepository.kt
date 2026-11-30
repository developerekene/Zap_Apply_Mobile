package com.devekene.zapapply.data.local

import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.CvAttachmentMeta
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.TrackedApplication
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class StoredMasterProfile(
    val resumeData: ResumeData,
    val attachment: CvAttachmentMeta?,
    val rawCvText: String
)

class ZapApplyRepository(
    private val dao: ZapApplyDao,
    moshi: Moshi = ZapApplyDatabase.moshi
) {
    private val resumeAdapter = moshi.adapter(ResumeData::class.java)
    private val attachmentAdapter = moshi.adapter(CvAttachmentMeta::class.java)
    private val tailoredPackageAdapter = moshi.adapter(TailoredPackage::class.java)

    val masterProfileFlow: Flow<StoredMasterProfile?> = dao.observeMasterProfile().map { entity ->
        if (entity == null) return@map null
        val resume = runCatching { resumeAdapter.fromJson(entity.resumeJson) }.getOrNull() ?: ResumeData()
        val attachment = entity.attachmentJson?.let { json ->
            runCatching { attachmentAdapter.fromJson(json) }.getOrNull()
        }
        StoredMasterProfile(
            resumeData = resume,
            attachment = attachment,
            rawCvText = entity.rawCvText
        )
    }

    val trackedApplicationsFlow: Flow<List<TrackedApplication>> = dao.observeTrackedApplications().map { list ->
        list.map { entity ->
            val pkg = entity.tailoredPackageJson?.let { json ->
                runCatching { tailoredPackageAdapter.fromJson(json) }.getOrNull()
            }
            TrackedApplication(
                id = entity.id,
                jobTitle = entity.jobTitle,
                companyName = entity.companyName,
                location = entity.location,
                workMode = entity.workMode,
                salaryRange = entity.salaryRange,
                atsScore = entity.atsScore,
                status = ApplicationStatus.fromLabel(entity.status),
                notes = entity.notes,
                appliedDate = entity.appliedDate,
                jobDescription = entity.jobDescription,
                jobUrl = entity.jobUrl,
                tailoredPackage = pkg
            )
        }
    }

    suspend fun saveMasterProfile(
        resumeData: ResumeData,
        attachment: CvAttachmentMeta?,
        rawCvText: String
    ) {
        val entity = MasterProfileEntity(
            id = 1,
            resumeJson = resumeAdapter.toJson(resumeData),
            attachmentJson = attachment?.let { attachmentAdapter.toJson(it) },
            rawCvText = rawCvText,
            updatedAt = System.currentTimeMillis()
        )
        dao.saveMasterProfile(entity)
    }

    suspend fun clearMasterProfile() {
        dao.clearMasterProfile()
    }

    suspend fun upsertTrackedApplication(app: TrackedApplication) {
        val entity = TrackedApplicationEntity(
            id = app.id,
            jobTitle = app.jobTitle,
            companyName = app.companyName,
            location = app.location,
            workMode = app.workMode,
            salaryRange = app.salaryRange,
            atsScore = app.atsScore,
            status = app.status.name,
            notes = app.notes,
            appliedDate = app.appliedDate,
            jobDescription = app.jobDescription,
            jobUrl = app.jobUrl,
            tailoredPackageJson = app.tailoredPackage?.let { tailoredPackageAdapter.toJson(it) },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertTrackedApplication(entity)
    }

    suspend fun updateApplicationStatus(id: String, status: ApplicationStatus) {
        dao.updateApplicationStatus(id, status.name)
    }

    suspend fun updateApplicationNotes(id: String, notes: String) {
        dao.updateApplicationNotes(id, notes)
    }

    suspend fun deleteTrackedApplication(id: String) {
        dao.deleteTrackedApplication(id)
    }
}
