package com.devekene.zapapply.domain.model

enum class WorkMode(val label: String) {
    ALL("All"),
    REMOTE("Remote"),
    HYBRID("Hybrid"),
    ONSITE("On-site")
}

data class DirectJobRole(
    val id: String = "",
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val workMode: WorkMode = WorkMode.HYBRID,
    val matchScore: Int = 0,
    val experienceRequired: String = "",
    val salaryRange: String = "",
    val matchedSkills: List<String> = emptyList(),
    val description: String = "",
    val companyCareersUrl: String = "",
    val linkedInUrl: String = "",
    val indeedUrl: String = "",
    val reedUrl: String = "",
    val googleJobsUrl: String = ""
)

data class RecruitmentAgency(
    val id: String = "",
    val name: String = "",
    val specialization: String = "",
    val location: String = "",
    val typicalRoles: List<String> = emptyList(),
    val outreachTip: String = "",
    val email: String = "",
    val phone: String = "",
    val websiteUrl: String = ""
)

data class JobSearchResult(
    val jobs: List<DirectJobRole> = emptyList(),
    val recruitmentAgencies: List<RecruitmentAgency> = emptyList()
)
