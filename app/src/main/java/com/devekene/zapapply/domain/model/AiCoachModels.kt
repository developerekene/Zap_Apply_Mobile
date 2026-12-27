package com.devekene.zapapply.domain.model

import java.util.UUID

enum class ChatRole {
    USER,
    ASSISTANT
}

data class CoachChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val content: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false
)

data class BulletImprovementResult(
    val originalBullet: String = "",
    val suggestions: List<String> = emptyList(),
    val coachingTip: String = ""
)

enum class InterviewQuestionCategory(val label: String) {
    BEHAVIORAL("Behavioral (STAR)"),
    TECHNICAL("Technical / Role"),
    MOTIVATION("Culture & Fit")
}

data class InterviewPrepQuestion(
    val id: String = UUID.randomUUID().toString().take(8),
    val category: InterviewQuestionCategory = InterviewQuestionCategory.BEHAVIORAL,
    val question: String = "",
    val suggestedStarAngle: String = "",
    val keyTalkingPoints: List<String> = emptyList(),
    val userDraftAnswer: String = "",
    val aiFeedbackScore: Int? = null,
    val aiFeedbackText: String = "",
    val aiImprovedAnswer: String = ""
)

data class MockAnswerFeedback(
    val score: Int = 0,
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList(),
    val refinedAnswer: String = ""
)

enum class OutreachType(val label: String, val description: String) {
    LINKEDIN_RECRUITER("LinkedIn Cold Note", "Concise connection message for recruiters or hiring managers"),
    APPLICATION_FOLLOW_UP("Application Follow-Up", "Polite check-in email 5 days after submitting"),
    INTERVIEW_THANK_YOU("Post-Interview Thank You", "Warm follow-up reinforcing value within 24 hours")
}

data class OutreachMessageResult(
    val type: OutreachType = OutreachType.APPLICATION_FOLLOW_UP,
    val subject: String = "",
    val body: String = ""
)

data class SavedJobAlert(
    val id: String = "alert_${UUID.randomUUID().toString().take(8)}",
    val roleQuery: String = "",
    val locationQuery: String = "",
    val workMode: WorkMode = WorkMode.ALL,
    val minMatchScore: Int = 75,
    val enabled: Boolean = true,
    val createdDate: String = ""
)
