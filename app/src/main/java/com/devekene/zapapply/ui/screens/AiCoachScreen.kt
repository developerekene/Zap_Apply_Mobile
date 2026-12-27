package com.devekene.zapapply.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.ChatRole
import com.devekene.zapapply.domain.model.CoachChatMessage
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.ui.state.CoachUiState
import com.devekene.zapapply.ui.theme.Emerald100
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Rose50
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate100
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate500
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    coachState: CoachUiState,
    hasProfileData: Boolean,
    verifiedExperience: VerifiedExperience,
    atsScore: Int,
    trackedCount: Int,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    val quickPrompts = listOf(
        "Audit my CV and tell me the top 3 fixes to get more interviews",
        "Draft a compelling cover letter opening for my target role",
        "Which job titles and industries best fit my verified skills?",
        "Help me close the missing ATS keywords in my profile",
        "Prep me for a behavioral STAR interview question",
        "How should I answer salary expectations and negotiate an offer?"
    )

    LaunchedEffect(coachState.messages.size, coachState.messages.lastOrNull()?.content?.length) {
        if (coachState.messages.isNotEmpty()) {
            listState.animateScrollToItem(coachState.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Slate100),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Header with live Gemini context pill
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Indigo50.copy(alpha = 0.6f), PureWhite)))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Indigo600),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Gemini Career Coach",
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Zap.AI Career Coach",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Slate900
                            )
                            Text(
                                text = if (hasProfileData) {
                                    "Gemini Live • ${verifiedExperience.formattedLabel} • ATS $atsScore% • $trackedCount tracked"
                                } else {
                                    "Powered by Google Gemini • Ask anything about CVs, Cover Letters & Jobs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo700
                            )
                        }
                    }

                    if (coachState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("coach_clear_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear conversation",
                                tint = Slate600
                            )
                        }
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (coachState.messages.isEmpty()) {
                    item(key = "welcome_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, Slate200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Google Gemini Career Assistant Ready",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Slate900
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tell me what you're stuck on — whether it's tailoring your CV, explaining a career gap, writing a cover letter, finding matching jobs, or preparing for an interview. I automatically use your Master Profile and Tracker context.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate600
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Quick Prompts",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Indigo700
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickPrompts.forEach { prompt ->
                                        SuggestionChip(
                                            onClick = { onSendMessage(prompt) },
                                            label = {
                                                Text(
                                                    text = prompt,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Slate900
                                                )
                                            },
                                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Slate50),
                                            border = BorderStroke(1.dp, Slate200)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(coachState.messages, key = { it.id }) { message ->
                    CoachBubble(
                        message = message,
                        onCopy = {
                            clipboard.setText(AnnotatedString(message.content))
                            onShowMessage("Copied Gemini advice to clipboard.")
                        }
                    )
                }

                if (coachState.isSending && coachState.messages.lastOrNull()?.role == ChatRole.USER) {
                    item(key = "thinking_indicator") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Indigo600)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Gemini is analyzing your career profile...", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                    }
                }
            }

            // Transparent error surface
            coachState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Rose50,
                    border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose600,
                        modifier = Modifier
                            .padding(10.dp)
                            .testTag("coach_error_banner")
                    )
                }
            }

            // Composer bar
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ask Gemini about your CV, cover letter, or job hunt...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_chat_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val trimmed = inputText.trim()
                            if (trimmed.isNotBlank() && !coachState.isSending) {
                                inputText = ""
                                onSendMessage(trimmed)
                            }
                        },
                        enabled = inputText.isNotBlank() && !coachState.isSending,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Indigo600,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("coach_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message to Gemini"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachBubble(
    message: CoachChatMessage,
    onCopy: () -> Unit
) {
    val isUser = message.role == ChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) Indigo600 else PureWhite,
            border = if (isUser) null else BorderStroke(1.dp, Slate200),
            modifier = Modifier.widthIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Emerald50),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Emerald700,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (message.isStreaming) "Gemini Coach • typing..." else "Gemini Coach",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Indigo700
                            )
                        }
                        if (!message.isStreaming && message.content.isNotBlank()) {
                            IconButton(onClick = onCopy) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = Slate500,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) PureWhite else Slate900
                )
            }
        }
    }
}
