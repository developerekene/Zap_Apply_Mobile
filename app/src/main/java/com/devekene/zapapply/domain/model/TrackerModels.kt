package com.devekene.zapapply.domain.model

enum class ApplicationStatus(val label: String) {
    SAVED("Saved"),
    APPLIED("Applied"),
    INTERVIEW_SCHEDULED("Interview Scheduled"),
    OFFER_RECEIVED("Offer Received"),
    REJECTED("Rejected");

    companion object {
        fun fromLabel(value: String?): ApplicationStatus =
            entries.firstOrNull { it.name == value || it.label.equals(value, ignoreCase = true) } ?: SAVED
    }
}

data class TrackedApplication(
    val id: String = "",
    val jobTitle: String = "",
    val companyName: String = "",
    val location: String = "",
    val workMode: String = "Hybrid",
    val salaryRange: String = "",
    val atsScore: Int = 0,
    val status: ApplicationStatus = ApplicationStatus.SAVED,
    val notes: String = "",
    val appliedDate: String = "",
    val jobDescription: String = "",
    val jobUrl: String = "",
    val tailoredPackage: TailoredPackage? = null
)
