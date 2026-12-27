package com.devekene.zapapply.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.Purple600
import com.devekene.zapapply.ui.theme.Rose50
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    applications: List<TrackedApplication>,
    liveAtsAudit: AtsAuditReport,
    tailorsUsedThisMonth: Int,
    onAddMissingSkill: (String) -> Unit,
    onAskCoachStrategy: (String) -> Unit,
    onBackToMore: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = applications.size
    val saved = applications.count { it.status == ApplicationStatus.SAVED }
    val applied = applications.count { it.status == ApplicationStatus.APPLIED }
    val interviews = applications.count { it.status == ApplicationStatus.INTERVIEW_SCHEDULED }
    val offers = applications.count { it.status == ApplicationStatus.OFFER_RECEIVED }
    val rejected = applications.count { it.status == ApplicationStatus.REJECTED }

    val submittedCount = (applied + interviews + offers + rejected).coerceAtLeast(1)
    val positiveResponses = interviews + offers
    val interviewRatePercent = if (applied + interviews + offers + rejected == 0) 0 else (positiveResponses * 100) / submittedCount

    val avgAtsInterview = applications
        .filter { it.status == ApplicationStatus.INTERVIEW_SCHEDULED || it.status == ApplicationStatus.OFFER_RECEIVED }
        .map { it.atsScore }
        .takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0

    val avgAtsRejected = applications
        .filter { it.status == ApplicationStatus.REJECTED }
        .map { it.atsScore }
        .takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0

    val activeDaysCount = applications.map { it.appliedDate }.filter { it.isNotBlank() }.distinct().size

    val recurringMissing = buildMap<String, Int> {
        applications.forEach { app ->
            app.missingKeywordsSnapshot.forEach { kw ->
                put(kw, (get(kw) ?: 0) + 1)
            }
        }
        liveAtsAudit.missingKeywords.forEach { kw ->
            put(kw, (get(kw) ?: 0) + 1)
        }
    }.entries.sortedByDescending { it.value }.take(10)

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
                    modifier = Modifier.testTag("analytics_back_to_more")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to More", tint = Indigo600, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back to More", color = Indigo600, fontWeight = FontWeight.SemiBold)
                }
            }

            ZapCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Analytics, contentDescription = null, tint = Indigo600, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Job-Hunt Analytics & Insights", style = MaterialTheme.typography.headlineSmall, color = Slate900)
                }
                Text(
                    text = "Track response rates, ATS correlation across interviews vs rejections, and your top recurring skill gaps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InsightTile("Interview Rate", "$interviewRatePercent%", Indigo600, Modifier.weight(1f))
                    InsightTile("Tailors / Mo", tailorsUsedThisMonth.toString(), Emerald600, Modifier.weight(1f))
                    InsightTile("Active Days", activeDaysCount.toString(), Purple600, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InsightTile(
                        label = "Avg ATS (Interviews)",
                        value = if (avgAtsInterview > 0) "$avgAtsInterview%" else "—",
                        accent = Emerald700,
                        modifier = Modifier.weight(1f)
                    )
                    InsightTile(
                        label = "Avg ATS (Rejected)",
                        value = if (avgAtsRejected > 0) "$avgAtsRejected%" else "—",
                        accent = Rose600,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Funnel Bar Chart
            ZapCard {
                Text("Pipeline Conversion Funnel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                Spacer(modifier = Modifier.height(10.dp))

                val stages = listOf(
                    Triple("Saved", saved, Indigo600),
                    Triple("Applied", applied, Amber700),
                    Triple("Interviews", interviews, Purple600),
                    Triple("Offers", offers, Emerald600),
                    Triple("Rejected", rejected, Rose600)
                )
                val maxVal = stages.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

                stages.forEach { (label, count, color) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Slate900, modifier = Modifier.width(84.dp))
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                        ) {
                            drawRoundRect(
                                color = Color(0xFFE2E8F0),
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            if (count > 0) {
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset.Zero,
                                    size = Size(width = (size.width * frac).coerceAtLeast(18f), height = size.height),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.width(26.dp)
                        )
                    }
                }
            }

            // Recurring Missing Skills
            ZapCard {
                Text("Top Recurring Missing Skills", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                Text(
                    text = "Tap any skill gap you genuinely possess to inject it into your Master Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )
                if (recurringMissing.isEmpty()) {
                    Text(
                        text = "No recurring skill gaps detected yet. Tailor a job description to uncover target keywords.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recurringMissing.forEach { (skill, freq) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Rose50,
                                border = BorderStroke(1.dp, Rose600.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { onAddMissingSkill(skill) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add $skill", tint = Rose600, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("$skill (${freq}x)", style = MaterialTheme.typography.labelMedium, color = Rose600)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onAskCoachStrategy(
                            "Analyze my job-hunt metrics ($total tracked roles, $interviewRatePercent% interview conversion rate, avg interview ATS $avgAtsInterview%, recurring missing skills: ${recurringMissing.take(5).joinToString { it.key }}) and give me a concrete 7-day plan to increase interviews."
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("analytics_ask_coach_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ask Gemini Coach for 7-Day Strategy")
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }
}

@Composable
private fun InsightTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate600)
        }
    }
}
