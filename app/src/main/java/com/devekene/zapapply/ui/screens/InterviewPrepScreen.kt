package com.devekene.zapapply.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.InterviewPrepQuestion
import com.devekene.zapapply.domain.model.InterviewQuestionCategory
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.InterviewPrepUiState
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald100
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Rose50
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@Composable
fun InterviewPrepScreen(
    prepState: InterviewPrepUiState,
    onUpdateTargetRole: (String, String, String) -> Unit,
    onGenerateQuestions: () -> Unit,
    onUpdateDraftAnswer: (questionId: String, draft: String) -> Unit,
    onEvaluateAnswer: (questionId: String) -> Unit,
    onAskCoachAboutInterview: (String) -> Unit,
    onBackToMore: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onBackToMore,
                    modifier = Modifier.testTag("interview_prep_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Indigo600, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back", color = Indigo600, fontWeight = FontWeight.SemiBold)
                }
            }

            ZapCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Indigo600, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini Interview Prep & Mock Q&A", style = MaterialTheme.typography.headlineSmall, color = Slate900)
                }
                Text(
                    text = "Generate tailored behavioral (STAR) & technical questions from your target role and practice answers with live Gemini scoring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prepState.targetJobTitle,
                        onValueChange = { onUpdateTargetRole(it, prepState.targetCompany, prepState.targetJobDescription) },
                        label = { Text("Target Role") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("interview_role_input")
                    )
                    OutlinedTextField(
                        value = prepState.targetCompany,
                        onValueChange = { onUpdateTargetRole(prepState.targetJobTitle, it, prepState.targetJobDescription) },
                        label = { Text("Company") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = prepState.targetJobDescription,
                    onValueChange = { onUpdateTargetRole(prepState.targetJobTitle, prepState.targetCompany, it) },
                    label = { Text("Job Description / Interview Focus") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                prepState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = Rose50) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(10.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onGenerateQuestions,
                    enabled = !prepState.isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("interview_generate_button")
                ) {
                    if (prepState.isGenerating) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating Role-Specific Questions...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Gemini Mock Interview")
                    }
                }
            }

            if (prepState.questions.isNotEmpty()) {
                prepState.questions.forEachIndexed { idx, q ->
                    InterviewQuestionCard(
                        index = idx + 1,
                        question = q,
                        isEvaluating = prepState.evaluatingQuestionId == q.id,
                        onDraftChange = { onUpdateDraftAnswer(q.id, it) },
                        onEvaluate = { onEvaluateAnswer(q.id) },
                        onAskCoach = {
                            onAskCoachAboutInterview(
                                "Coach me on how to answer this ${q.category.label} interview question for ${prepState.targetJobTitle.ifBlank { "my target role" }}: \"${q.question}\""
                            )
                        }
                    )
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }
}

@Composable
private fun InterviewQuestionCard(
    index: Int,
    question: InterviewPrepQuestion,
    isEvaluating: Boolean,
    onDraftChange: (String) -> Unit,
    onEvaluate: () -> Unit,
    onAskCoach: () -> Unit
) {
    var expanded by remember(question.id) { mutableStateOf(index == 1) }
    val (badgeBg, badgeFg) = when (question.category) {
        InterviewQuestionCategory.BEHAVIORAL -> Purple50 to Purple700
        InterviewQuestionCategory.TECHNICAL -> Indigo50 to Indigo700
        InterviewQuestionCategory.MOTIVATION -> Amber50 to Amber700
    }

    ZapCard(modifier = Modifier.testTag("interview_question_card_$index")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = question.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    question.aiFeedbackScore?.let { score ->
                        Surface(shape = RoundedCornerShape(6.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
                            Text(
                                text = "Score: $score/100",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Emerald700,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Q$index. ${question.question}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Slate900
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = Slate600
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = Slate200)

                if (question.suggestedStarAngle.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Indigo50.copy(alpha = 0.6f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Recommended STAR Angle (From Your Profile)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Indigo700)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(question.suggestedStarAngle, style = MaterialTheme.typography.bodySmall, color = Slate900)
                        }
                    }
                }

                if (question.keyTalkingPoints.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Key Talking Points", style = MaterialTheme.typography.labelMedium, color = Slate600)
                        question.keyTalkingPoints.forEach { pt ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(pt, style = MaterialTheme.typography.bodySmall, color = Slate900)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = question.userDraftAnswer,
                    onValueChange = onDraftChange,
                    label = { Text("Practice Your Answer") },
                    placeholder = { Text("Type how you'd answer using Situation, Task, Action, Result...") },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onEvaluate,
                        enabled = question.userDraftAnswer.isNotBlank() && !isEvaluating,
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        if (isEvaluating) {
                            CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scoring...")
                        } else {
                            Text("Score with Gemini")
                        }
                    }
                    OutlinedButton(
                        onClick = onAskCoach,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Ask Coach")
                    }
                }

                if (question.aiFeedbackText.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Gemini Feedback", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Indigo700)
                            Text(question.aiFeedbackText, style = MaterialTheme.typography.bodySmall, color = Slate900)
                            if (question.aiImprovedAnswer.isNotBlank()) {
                                HorizontalDivider(color = Slate200)
                                Text("Polished Model Answer", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald700)
                                Text(question.aiImprovedAnswer, style = MaterialTheme.typography.bodySmall, color = Slate900)
                            }
                        }
                    }
                }
            }
        }
    }
}
