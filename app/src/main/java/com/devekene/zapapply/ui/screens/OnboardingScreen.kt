package com.devekene.zapapply.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.R
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple600
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.Slate100
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate300
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900
import kotlinx.coroutines.launch

data class OnboardingPageData(
    val stepLabel: String,
    val title: String,
    val description: String,
    val highlights: List<String>,
    val icon: ImageVector,
    val accentColor: Color,
    val containerTint: Color,
    val badgeColor: Color
)

private val zapOnboardingPages = listOf(
    OnboardingPageData(
        stepLabel = "01 / TAILOR STUDIO",
        title = "1-Click AI Resume Tailoring",
        description = "Paste everything about a job into one smart input form. Zap.AI crafts a role-specific CV, cover letter, and STAR statements without inventing fake roles.",
        highlights = listOf(
            "Single unified job paste form",
            "Preserves every verified role & date",
            "Instant A4 vector PDF export"
        ),
        icon = Icons.Rounded.AutoFixHigh,
        accentColor = Indigo600,
        containerTint = Indigo50,
        badgeColor = Indigo700
    ),
    OnboardingPageData(
        stepLabel = "02 / ATS MATCH",
        title = "Beat Automated ATS Filters",
        description = "Benchmark keyword density, formatting integrity, and action verb strength before submitting—and add missing verified skills straight into your Master CV.",
        highlights = listOf(
            "Live 0–100% ATS match breakdown",
            "Matched vs. missing keyword audit",
            "1-tap Master CV skill injection"
        ),
        icon = Icons.AutoMirrored.Outlined.FactCheck,
        accentColor = Emerald600,
        containerTint = Emerald50,
        badgeColor = Emerald700
    ),
    OnboardingPageData(
        stepLabel = "03 / JOBS & AGENCIES",
        title = "Direct Roles & Specialist Recruiters",
        description = "Search direct company career portals and specialist recruitment agencies tailored to your role title, location, and Remote, Hybrid, or On-Site preference.",
        highlights = listOf(
            "Direct company career links",
            "Verified specialist agency outreach",
            "1-click launch into Tailor Studio"
        ),
        icon = Icons.Rounded.Work,
        accentColor = Purple600,
        containerTint = Purple50,
        badgeColor = Purple700
    ),
    OnboardingPageData(
        stepLabel = "04 / TRACKER PIPELINE",
        title = "Cloud-Synced Career Pipeline",
        description = "Save every tailored CV package, track application statuses from Saved to Offer, and keep interview notes organized inside your Zap Apply workspace.",
        highlights = listOf(
            "Saved, Applied, Interview & Offer stages",
            "Reopen any tailored package anytime",
            "Real-time Firestore cloud sync"
        ),
        icon = Icons.Outlined.TrackChanges,
        accentColor = Amber700,
        containerTint = Amber50,
        badgeColor = Amber700
    )
)

@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { zapOnboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == zapOnboardingPages.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Slate100)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Brand + Skip
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Indigo600, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = stringResource(R.string.app_brand),
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_brand),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Slate900
                    )
                }

                TextButton(
                    onClick = onFinishOnboarding,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = Indigo600
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Scrollable Onboarding Items via HorizontalPager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("onboarding_pager")
            ) { pageIndex ->
                val page = zapOnboardingPages[pageIndex]
                OnboardingPageCard(
                    page = page,
                    pageNumber = pageIndex + 1,
                    totalPages = zapOnboardingPages.size
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Page indicator dots (4 items)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("onboarding_dots")
            ) {
                repeat(zapOnboardingPages.size) { index ->
                    val selected = index == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        label = "dot_width"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) Indigo600 else Slate300,
                        label = "dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Controls
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.onboarding_back))
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinishOnboarding()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(if (pagerState.currentPage > 0) 1.4f else 1f)
                        .height(52.dp)
                        .testTag(if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button")
                ) {
                    Text(
                        text = if (isLastPage) {
                            stringResource(R.string.onboarding_get_started)
                        } else {
                            stringResource(R.string.onboarding_next)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageCard(
    page: OnboardingPageData,
    pageNumber: Int,
    totalPages: Int
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp)
            .testTag("onboarding_page_$pageNumber"),
        shape = RoundedCornerShape(24.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Illustrated Header Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                page.containerTint,
                                PureWhite
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        modifier = Modifier.size(78.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = page.accentColor,
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = page.title,
                                tint = PureWhite,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, page.accentColor.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "${page.stepLabel} ($pageNumber/$totalPages)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = page.badgeColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Slate900,
                    textAlign = TextAlign.Start
                )

                Text(
                    text = page.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = page.containerTint.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        page.highlights.forEach { bullet ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = page.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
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
