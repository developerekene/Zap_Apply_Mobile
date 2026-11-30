package com.devekene.zapapply.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.ui.theme.Amber100
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber500
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Purple100
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple600
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.Slate100
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@Composable
fun MembershipDialog(
    currentTier: MembershipTier,
    pendingCheckoutTier: MembershipTier?,
    onSelectCheckoutTier: (MembershipTier?) -> Unit,
    onConfirmPlan: (MembershipTier) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate100),
            color = Slate100
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // High-contrast Header with Close (X)
                Surface(color = PureWhite) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = Indigo600,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Zap Apply Membership Plans",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Slate900
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("membership_header_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close membership window",
                                    tint = Slate900
                                )
                            }
                        }
                        HorizontalDivider(color = Slate200)
                    }
                }

                // Scrollable Plans Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Accelerate your job search with unlimited ATS-verified CV tailoring, recruiter outreach, and STAR interview prep.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate600
                    )

                    if (pendingCheckoutTier != null) {
                        CheckoutConfirmationDrawer(
                            tier = pendingCheckoutTier,
                            onCancel = { onSelectCheckoutTier(null) },
                            onConfirm = { onConfirmPlan(pendingCheckoutTier) }
                        )
                    }

                    TierPlanCard(
                        tier = MembershipTier.SILVER,
                        badge = "FREE FOREVER",
                        features = listOf(
                            "2 Tailored CVs / month",
                            "Master Profile Vault & Verified Experience Calculator",
                            "Direct Company Search (top roles)",
                            "Recruitment Agency Directory",
                            "Standard A4 Vector PDF downloads"
                        ),
                        accentColor = Slate600,
                        badgeBg = Slate50,
                        borderColor = Slate200,
                        isCurrent = currentTier == MembershipTier.SILVER,
                        onSelect = { onSelectCheckoutTier(MembershipTier.SILVER) }
                    )

                    TierPlanCard(
                        tier = MembershipTier.GOLD,
                        badge = "MOST POPULAR",
                        features = listOf(
                            "Unlimited 1-Click Tailored CVs, Cover Letters & STAR Statements",
                            "Automated Direct Company Role Matching",
                            "1-Click Recruiter Outreach Emails",
                            "Full ATS Keyword Audit & Missing Term Sync",
                            "Application Pipeline Tracker"
                        ),
                        accentColor = Amber700,
                        badgeBg = Amber50,
                        borderColor = Amber500,
                        isCurrent = currentTier == MembershipTier.GOLD,
                        onSelect = { onSelectCheckoutTier(MembershipTier.GOLD) }
                    )

                    TierPlanCard(
                        tier = MembershipTier.PLATINUM,
                        badge = "VIP ELITE",
                        features = listOf(
                            "Everything in Gold Member",
                            "Priority AI Tailoring Engine",
                            "Executive / C-Suite Tone Tuning",
                            "Automated Recruiter Outreach Message Generator",
                            "Automated Interview Q&A + STAR Prep"
                        ),
                        accentColor = Purple700,
                        badgeBg = Purple50,
                        borderColor = Purple600,
                        isCurrent = currentTier == MembershipTier.PLATINUM,
                        onSelect = { onSelectCheckoutTier(MembershipTier.PLATINUM) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Sticky Bottom Close Window Bar
                Surface(color = PureWhite, shadowElevation = 6.dp) {
                    Column {
                        HorizontalDivider(color = Slate200)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Slate200),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("membership_sticky_close")
                            ) {
                                Text(
                                    text = "Close Window",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Slate900
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierPlanCard(
    tier: MembershipTier,
    badge: String,
    features: List<String>,
    accentColor: Color,
    badgeBg: Color,
    borderColor: Color,
    isCurrent: Boolean,
    onSelect: () -> Unit
) {
    ZapCard(borderColor = if (isCurrent) Indigo600 else borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tier.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate900
                )
            }
            Text(
                text = tier.priceDisplay,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Slate900
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        features.forEach { feat ->
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Emerald600,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = feat,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate900
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onSelect,
            enabled = !isCurrent,
            colors = ButtonDefaults.buttonColors(
                containerColor = when (tier) {
                    MembershipTier.SILVER -> Slate900
                    MembershipTier.GOLD -> Indigo600
                    MembershipTier.PLATINUM -> Purple600
                }
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("select_tier_${tier.id}")
        ) {
            Text(
                text = if (isCurrent) "Active Plan" else "Select ${tier.displayName}",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CheckoutConfirmationDrawer(
    tier: MembershipTier,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    ZapCard(
        containerColor = Indigo50,
        borderColor = Indigo600
    ) {
        Text(
            text = "Billing Summary & Instant Activation",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Slate900
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Selected Plan", style = MaterialTheme.typography.bodyMedium, color = Slate600)
            Text(tier.displayName, style = MaterialTheme.typography.titleSmall, color = Slate900)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Billing Total", style = MaterialTheme.typography.bodyMedium, color = Slate600)
            Text(tier.priceDisplay, style = MaterialTheme.typography.titleSmall, color = Indigo600)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("confirm_membership_checkout")
            ) {
                Text("Activate Now")
            }
        }
    }
}
