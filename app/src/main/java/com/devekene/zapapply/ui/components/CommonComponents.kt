package com.devekene.zapapply.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.R
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.ui.state.MainTab
import com.devekene.zapapply.ui.theme.Amber100
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Indigo100
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Purple100
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple600
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate700
import com.devekene.zapapply.ui.theme.Slate900

@Composable
fun ZapCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureWhite,
    borderColor: Color = Slate200,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun AiDemoNoticeBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_demo_notice_banner"),
        shape = RoundedCornerShape(12.dp),
        color = Indigo50,
        border = BorderStroke(1.dp, Indigo100)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = "AI Demo Mode notice",
                tint = Indigo600,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.ai_demo_notice),
                style = MaterialTheme.typography.bodySmall,
                color = Indigo700
            )
        }
    }
}

@Composable
fun MembershipTierPill(
    tier: MembershipTier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, border, fg) = when (tier) {
        MembershipTier.SILVER -> Triple(Slate50, Slate200, Slate700)
        MembershipTier.GOLD -> Triple(Amber50, Amber100, Amber700)
        MembershipTier.PLATINUM -> Triple(Purple50, Purple100, Purple700)
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("membership_tier_pill"),
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = "Membership tier",
                tint = if (tier == MembershipTier.PLATINUM) Purple600 else fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = tier.badgeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppFooter(
    onSelectTab: (MainTab) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val devUrl = stringResource(R.string.footer_developer_url)

    ZapCard(
        modifier = modifier.testTag("app_footer"),
        containerColor = PureWhite
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Indigo600, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Zap Apply logo",
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Zap Apply (Zap.AI)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Slate900
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Fast Links",
            style = MaterialTheme.typography.labelLarge,
            color = Slate900
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FooterChip("Tailor Studio", "footer_link_tailor") { onSelectTab(MainTab.TAILOR) }
            FooterChip("Direct Careers & Agencies", "footer_link_jobs") { onSelectTab(MainTab.JOBS) }
            FooterChip("Master Profile Vault", "footer_link_profile") { onSelectTab(MainTab.PROFILE) }
            FooterChip("ATS Keyword Optimizer", "footer_link_ats") { onSelectTab(MainTab.ATS_MATCH) }
            FooterChip("Application Tracker", "footer_link_tracker") { onSelectTab(MainTab.TRACKER) }
            FooterChip("Membership Plans", "footer_link_membership", onClick = onOpenMembership)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = Slate600,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.footer_built_with),
                style = MaterialTheme.typography.bodySmall,
                color = Slate600
            )
        }
        Spacer(modifier = Modifier.height(4.dp))

        val copyrightAnnotated = buildAnnotatedString {
            append(stringResource(R.string.footer_copyright_prefix))
            pushStringAnnotation(tag = "URL", annotation = devUrl)
            withStyle(
                SpanStyle(
                    color = Indigo600,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                )
            ) {
                append(stringResource(R.string.footer_developer_name))
            }
            pop()
        }

        Text(
            text = copyrightAnnotated,
            style = MaterialTheme.typography.bodySmall,
            color = Slate600,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { openExternalUrl(context, devUrl) }
                .padding(vertical = 4.dp)
                .testTag("footer_developer_link")
        )
    }
}

@Composable
private fun FooterChip(
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(8.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Slate700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Unable to open link: $url", Toast.LENGTH_SHORT).show()
    }
}
