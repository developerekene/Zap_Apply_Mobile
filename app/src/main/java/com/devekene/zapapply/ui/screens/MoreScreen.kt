package com.devekene.zapapply.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald100
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@Composable
fun MoreScreen(
    userSlice: UserSliceState,
    atsScore: Int,
    trackedCount: Int,
    onOpenAiCoach: () -> Unit,
    onOpenInterviewPrep: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAtsMatch: () -> Unit,
    onOpenTracker: () -> Unit,
    onOpenAccountDetails: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenOnboarding: () -> Unit = {},
    onSelectDestination: (AppDestination) -> Unit,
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
            ZapCard {
                Text(
                    text = "AI Career Tools & Pipeline",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900
                )
                Text(
                    text = "Chat with Gemini Career Coach, rehearse interviews, audit ATS compliance, and track your job-hunt analytics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                MoreDestinationButton(
                    title = "Gemini Career Coach",
                    subtitle = "Interactive AI chat for CV fixes, cover letters, jobs & negotiation",
                    badgeText = "Live AI",
                    badgeBg = Indigo50,
                    badgeBorder = Slate200,
                    badgeFg = Indigo700,
                    icon = Icons.Rounded.AutoAwesome,
                    testTag = "more_ai_coach_button",
                    onClick = onOpenAiCoach
                )

                Spacer(modifier = Modifier.height(10.dp))

                MoreDestinationButton(
                    title = "Interview Prep & Mock Q&A",
                    subtitle = "Role-specific STAR & technical questions with Gemini scoring",
                    badgeText = "Mock AI",
                    badgeBg = Purple50,
                    badgeBorder = Slate200,
                    badgeFg = Purple700,
                    icon = Icons.Rounded.RecordVoiceOver,
                    testTag = "more_interview_prep_button",
                    onClick = onOpenInterviewPrep
                )

                Spacer(modifier = Modifier.height(10.dp))

                MoreDestinationButton(
                    title = "Analytics & Insights",
                    subtitle = "Pipeline funnel, ATS correlation & recurring skill gap tracker",
                    badgeText = "Insights",
                    badgeBg = Amber50,
                    badgeBorder = Slate200,
                    badgeFg = Amber700,
                    icon = Icons.Outlined.Analytics,
                    testTag = "more_analytics_button",
                    onClick = onOpenAnalytics
                )

                Spacer(modifier = Modifier.height(10.dp))

                MoreDestinationButton(
                    title = "ATS Match",
                    subtitle = "Keyword optimizer, compliance audit & missing skills injector",
                    badgeText = "$atsScore% Score",
                    badgeBg = Emerald50,
                    badgeBorder = Emerald100,
                    badgeFg = Emerald700,
                    icon = Icons.AutoMirrored.Outlined.FactCheck,
                    testTag = "more_ats_match_button",
                    onClick = onOpenAtsMatch
                )

                Spacer(modifier = Modifier.height(10.dp))

                MoreDestinationButton(
                    title = "Tracker & Document Vault",
                    subtitle = "Saved roles, follow-up reminders, Gemini outreach & CV vault",
                    badgeText = "$trackedCount Saved",
                    badgeBg = Indigo50,
                    badgeBorder = Slate200,
                    badgeFg = Indigo700,
                    icon = Icons.Outlined.TrackChanges,
                    testTag = "more_tracker_button",
                    onClick = onOpenTracker
                )
            }

            ZapCard {
                Text(
                    text = "Account & Membership",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenAccountDetails,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("more_account_button")
                    ) {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Account")
                    }
                    Button(
                        onClick = onOpenMembership,
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("more_membership_button")
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(userSlice.membershipTier.displayName)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenOnboarding,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("more_app_tour_button")
                ) {
                    Text("Replay 4-Step App Tour", color = Indigo600)
                }
            }

            AppFooter(
                onSelectDestination = onSelectDestination,
                onOpenMembership = onOpenMembership
            )
        }
    }
}

@Composable
private fun MoreDestinationButton(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeBg: Color,
    badgeBorder: Color,
    badgeFg: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Indigo600,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Slate900
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeBorder)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Open $title",
                tint = Slate600,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
