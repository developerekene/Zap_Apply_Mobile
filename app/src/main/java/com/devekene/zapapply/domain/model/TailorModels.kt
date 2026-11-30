package com.devekene.zapapply.domain.model

enum class TailorStage(val stepIndex: Int, val label: String) {
    EXTRACTING_KEYWORDS(1, "Extracting Job Keywords & Criteria"),
    MATCHING_EXPERIENCE(2, "Matching Candidate Experience & Strengths"),
    TAILORING_RESUME(3, "Tailoring ATS-Compliant Resume Experience"),
    DRAFTING_LETTERS(4, "Drafting Cover Letter & STAR Statement"),
    AUDITING_SCORE(5, "Auditing ATS Match Score & Finalizing")
}

enum class CoverLetterTone(val label: String) {
    PROFESSIONAL("Executive Professional"),
    IMPACT("Quantified Impact"),
    CONCISE("Modern Concise")
}

enum class ResumeDensity(val label: String) {
    STANDARD("Standard"),
    COMPACT("Compact")
}

data class StarCriterion(
    val id: String = "",
    val criterion: String = "",
    val situation: String = "",
    val task: String = "",
    val action: String = "",
    val result: String = ""
) {
    fun toPlainText(): String = buildString {
        appendLine("Criterion: $criterion")
        appendLine("Situation: $situation")
        appendLine("Task: $task")
        appendLine("Action: $action")
        append("Result: $result")
    }
}

data class ComplianceCheckItem(
    val title: String = "",
    val passed: Boolean = true,
    val detail: String = ""
)

data class AtsAuditReport(
    val overallScore: Int = 0,
    val formattingIntegrityScore: Int = 0,
    val impactVerbsScore: Int = 0,
    val keywordDensityPercent: Double = 0.0,
    val matchedKeywords: List<String> = emptyList(),
    val missingKeywords: List<String> = emptyList(),
    val complianceChecklist: List<ComplianceCheckItem> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class TailoredPackage(
    val jobTitle: String = "",
    val companyName: String = "",
    val jobLocation: String = "",
    val verifiedExperienceStatement: String = "",
    val tailoredResume: ResumeData = ResumeData(),
    val tailoredResumePlainText: String = "",
    val coverLetter: String = "",
    val coverLetterTone: CoverLetterTone = CoverLetterTone.PROFESSIONAL,
    val starStatements: List<StarCriterion> = emptyList(),
    val personalStatementHeader: String = "",
    val atsAudit: AtsAuditReport = AtsAuditReport(),
    val interviewQaPrep: List<String> = emptyList(),
    val generatedAt: String = ""
)

data class TailorRequest(
    val jobTitle: String = "",
    val companyName: String = "",
    val jobLocation: String = "",
    val jobDescription: String = "",
    val customPrompt: String = "",
    val tone: CoverLetterTone = CoverLetterTone.PROFESSIONAL
)
