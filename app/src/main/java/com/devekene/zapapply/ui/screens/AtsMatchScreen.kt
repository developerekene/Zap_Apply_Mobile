package com.devekene.zapapply.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber500
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald100
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AtsMatchScreen(
    audit: AtsAuditReport,
    onAddSkillToMaster: (String) -> Unit,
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
                    modifier = Modifier.testTag("ats_back_to_more")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to More",
                        tint = Indigo600,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back to More", color = Indigo600, fontWeight = FontWeight.SemiBold)
                }
            }

            ZapCard {
                Text(
                    text = "ATS Keyword Optimizer",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900
                )
                Text(
                    text = "Live diagnostic comparing your Master Profile & Tailored CV against target job criteria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                ScoreProgressRow("Overall ATS Match Score", audit.overallScore, Emerald600)
                Spacer(modifier = Modifier.height(10.dp))
                ScoreProgressRow("Formatting Integrity", audit.formattingIntegrityScore, Indigo600)
                Spacer(modifier = Modifier.height(10.dp))
                ScoreProgressRow("Impact Verbs & Metrics", audit.impactVerbsScore, Amber500)

                Spacer(modifier = Modifier.height(12.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Keyword Density", style = MaterialTheme.typography.labelLarge, color = Slate900)
                        Text(
                            text = "${String.format(Locale.US, "%.1f", audit.keywordDensityPercent)}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Emerald700
                        )
                    }
                }
            }

            ZapCard {
                Text("Matched Keywords (${audit.matchedKeywords.size})", style = MaterialTheme.typography.titleMedium, color = Slate900)
                Spacer(modifier = Modifier.height(8.dp))
                if (audit.matchedKeywords.isEmpty()) {
                    Text("No matched keywords detected yet. Upload a CV or run Tailor Studio.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        audit.matchedKeywords.forEach { kw ->
                            Surface(shape = RoundedCornerShape(8.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
                                Text(kw, style = MaterialTheme.typography.labelMedium, color = Emerald700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Missing Critical Terms (Tap to Add)", style = MaterialTheme.typography.titleMedium, color = Slate900)
                Spacer(modifier = Modifier.height(8.dp))
                if (audit.missingKeywords.isEmpty()) {
                    Text("All target keywords are covered in your Master Profile!", style = MaterialTheme.typography.bodySmall, color = Emerald700)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        audit.missingKeywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Amber50,
                                border = BorderStroke(1.dp, Amber500),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onAddSkillToMaster(kw) }
                                    .testTag("add_missing_skill_$kw")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add $kw to Master Technical Skills", tint = Amber700, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(kw, style = MaterialTheme.typography.labelMedium, color = Amber700)
                                }
                            }
                        }
                    }
                }
            }

            ZapCard {
                Text("ATS Compliance Checklist", style = MaterialTheme.typography.titleMedium, color = Slate900)
                Spacer(modifier = Modifier.height(10.dp))
                audit.complianceChecklist.forEach { check ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (check.passed) Emerald600 else Amber500,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(check.title, style = MaterialTheme.typography.titleSmall, color = Slate900)
                            Text(check.detail, style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                }
            }

            ZapCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Indigo600)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Actionable Recommendations", style = MaterialTheme.typography.titleMedium, color = Slate900)
                }
                Spacer(modifier = Modifier.height(8.dp))
                audit.recommendations.forEach { rec ->
                    Text("• $rec", style = MaterialTheme.typography.bodySmall, color = Slate600, modifier = Modifier.padding(vertical = 2.dp))
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }
}

@Composable
private fun ScoreProgressRow(label: String, score: Int, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = Slate900)
            Text("$score%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = Slate200,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}
