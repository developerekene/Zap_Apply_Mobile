package com.devekene.zapapply.domain.model

data class ContactInfo(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val address: String = "",
    val postCode: String = "",
    val country: String = "",
    val linkedin: String = "",
    val github: String = "",
    val portfolio: String = ""
) {
    fun formattedHeaderBlock(): String {
        val line1 = fullName.ifBlank { "Candidate Name" }
        val locationParts = listOf(address, location, postCode, country).filter { it.isNotBlank() }.distinct()
        val contactParts = listOf(email, phone, linkedin, github, portfolio).filter { it.isNotBlank() }
        return buildString {
            appendLine(line1)
            if (locationParts.isNotEmpty()) appendLine(locationParts.joinToString(", "))
            if (contactParts.isNotEmpty()) append(contactParts.joinToString(" | "))
        }.trim()
    }
}

data class ExperienceItem(
    val id: String = "",
    val company: String = "",
    val role: String = "",
    val location: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val current: Boolean = false,
    val achievements: List<String> = emptyList()
)

data class SkillsProfile(
    val technical: List<String> = emptyList(),
    val soft: List<String> = emptyList(),
    val toolsAndFrameworks: List<String> = emptyList(),
    val certifications: List<String> = emptyList()
) {
    val allSkills: List<String>
        get() = (technical + toolsAndFrameworks + soft + certifications).distinct()
}

data class EducationItem(
    val id: String = "",
    val institution: String = "",
    val degree: String = "",
    val fieldOfStudy: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val grade: String = ""
)

data class ProjectItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val technologies: List<String> = emptyList(),
    val link: String = ""
)

data class CvAttachmentMeta(
    val fileName: String = "",
    val uploadDate: String = "",
    val fileSize: String = "",
    val mimeType: String = ""
)

data class ResumeData(
    val contact: ContactInfo = ContactInfo(),
    val summary: String = "",
    val strengths: List<String> = emptyList(),
    val experience: List<ExperienceItem> = emptyList(),
    val skills: SkillsProfile = SkillsProfile(),
    val education: List<EducationItem> = emptyList(),
    val projects: List<ProjectItem> = emptyList()
)

data class VerifiedExperience(
    val totalMonths: Int = 0,
    val yearsPart: Int = 0,
    val monthsPart: Int = 0,
    val formattedLabel: String = "0 months"
)
