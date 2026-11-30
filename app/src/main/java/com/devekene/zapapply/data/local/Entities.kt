package com.devekene.zapapply.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "master_profile")
data class MasterProfileEntity(
    @PrimaryKey val id: Int = 1,
    val resumeJson: String,
    val attachmentJson: String?,
    val rawCvText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tracked_applications")
data class TrackedApplicationEntity(
    @PrimaryKey val id: String,
    val jobTitle: String,
    val companyName: String,
    val location: String,
    val workMode: String,
    val salaryRange: String,
    val atsScore: Int,
    val status: String,
    val notes: String,
    val appliedDate: String,
    val jobDescription: String,
    val jobUrl: String,
    val tailoredPackageJson: String?,
    val updatedAt: Long = System.currentTimeMillis()
)
