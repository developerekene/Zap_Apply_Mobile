package com.devekene.zapapply.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.RecruitmentAgency
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SavedJobAlert
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.components.openExternalUrl
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.JobsSubTab
import com.devekene.zapapply.ui.state.JobsUiState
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
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobsScreen(
    jobsState: JobsUiState,
    resumeData: ResumeData,
    verifiedExperience: VerifiedExperience,
    onQueryChanged: (role: String?, location: String?) -> Unit,
    onSearch: () -> Unit,
    onSelectSubTab: (JobsSubTab) -> Unit,
    onSelectWorkMode: (WorkMode) -> Unit,
    onTailorWithZap: (DirectJobRole) -> Unit,
    onBookmarkJob: (DirectJobRole) -> Unit,
    onCreateJobAlert: () -> Unit,
    onToggleJobAlert: (String) -> Unit,
    onDeleteJobAlert: (String) -> Unit,
    onApplyJobAlert: (SavedJobAlert) -> Unit,
    onShowMessage: (String) -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val encRole = URLEncoder.encode(jobsState.roleQuery.ifBlank { "Software Engineer" }, "UTF-8")
    val encLoc = URLEncoder.encode(jobsState.locationQuery.ifBlank { "London, UK" }, "UTF-8")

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Direct Careers & Agencies",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Slate900
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = Emerald600, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(verifiedExperience.formattedLabel, style = MaterialTheme.typography.labelSmall, color = Emerald700)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jobsState.roleQuery,
                        onValueChange = { onQueryChanged(it, null) },
                        label = { Text("Role Title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("jobs_role_input")
                    )
                    OutlinedTextField(
                        value = jobsState.locationQuery,
                        onValueChange = { onQueryChanged(null, it) },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("jobs_location_input")
                    )
                }

                jobsState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Rose50,
                        border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(10.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSearch,
                    enabled = !jobsState.isSearching,
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("jobs_search_button")
                ) {
                    if (jobsState.isSearching) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching Direct Roles & Agencies...")
                    } else {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find Matching Roles & Headhunters")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCreateJobAlert,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Indigo600.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("jobs_save_alert_button")
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = Indigo600, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Smart Job Alert (${jobsState.workModeFilter.label})", color = Indigo700)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Quick Web Portals", style = MaterialTheme.typography.labelMedium, color = Slate600)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PortalButton("Company Careers") {
                        openExternalUrl(context, "https://www.google.com/search?q=$encRole+careers+$encLoc")
                    }
                    PortalButton("Headhunters") {
                        openExternalUrl(context, "https://www.google.com/search?q=$encRole+recruitment+agency+$encLoc")
                    }
                    PortalButton("LinkedIn") {
                        openExternalUrl(context, "https://www.linkedin.com/jobs/search/?keywords=$encRole&location=$encLoc")
                    }
                    PortalButton("Indeed") {
                        openExternalUrl(context, "https://uk.indeed.com/jobs?q=$encRole&l=$encLoc")
                    }
                    PortalButton("Google Jobs") {
                        openExternalUrl(context, "https://www.google.com/search?q=$encRole+jobs+in+$encLoc")
                    }
                    PortalButton("Reed (UK)") {
                        openExternalUrl(context, "https://www.reed.co.uk/jobs?keywords=$encRole&location=$encLoc")
                    }
                }
            }

            // Upgrade #5: Saved Job Alerts Panel (synced with Firestore)
            if (jobsState.savedAlerts.isNotEmpty()) {
                ZapCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = Indigo600, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Saved Job Alerts (${jobsState.savedAlerts.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate900)
                        }
                        Text("≥75% match alerts", style = MaterialTheme.typography.labelSmall, color = Emerald700)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        jobsState.savedAlerts.forEach { alert ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = alert.roleQuery.ifBlank { "All Roles" },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = Slate900
                                        )
                                        Text(
                                            text = "${alert.locationQuery.ifBlank { "Any Location" }} • ${alert.workMode.label} • ≥${alert.minMatchScore}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate600
                                        )
                                    }
                                    TextButton(
                                        onClick = { onApplyJobAlert(alert) },
                                        modifier = Modifier.testTag("run_alert_${alert.id}")
                                    ) {
                                        Text("Run", color = Indigo600)
                                    }
                                    Switch(
                                        checked = alert.enabled,
                                        onCheckedChange = { onToggleJobAlert(alert.id) },
                                        modifier = Modifier.testTag("toggle_alert_${alert.id}")
                                    )
                                    IconButton(
                                        onClick = { onDeleteJobAlert(alert.id) },
                                        modifier = Modifier.testTag("delete_alert_${alert.id}")
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete job alert", tint = Rose600)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Sub-Tabs
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, Slate200)
            ) {
                TabRow(selectedTabIndex = jobsState.selectedSubTab.ordinal, containerColor = PureWhite) {
                    JobsSubTab.entries.forEach { tab ->
                        Tab(
                            selected = jobsState.selectedSubTab == tab,
                            onClick = { onSelectSubTab(tab) },
                            modifier = Modifier.testTag("jobs_subtab_${tab.name.lowercase()}"),
                            text = { Text(tab.label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            if (jobsState.selectedSubTab == JobsSubTab.DIRECT_ROLES) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkMode.entries.forEach { mode ->
                        FilterChip(
                            selected = jobsState.workModeFilter == mode,
                            onClick = { onSelectWorkMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Indigo50,
                                selectedLabelColor = Indigo700
                            ),
                            modifier = Modifier.testTag("work_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                val filteredJobs = jobsState.jobs.filter { job ->
                    jobsState.workModeFilter == WorkMode.ALL || job.workMode == jobsState.workModeFilter
                }

                if (filteredJobs.isEmpty() && !jobsState.isSearching) {
                    ZapCard {
                        Text(
                            text = "Tap \"Find Matching Roles & Headhunters\" above to discover matched direct employer openings and specialist recruiters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                }

                filteredJobs.forEach { job ->
                    DirectJobCard(
                        job = job,
                        isBookmarked = jobsState.bookmarkedJobIds.contains(job.id),
                        onBookmark = { onBookmarkJob(job) },
                        onApplyWebsite = { openExternalUrl(context, job.companyCareersUrl) },
                        onOpenPortal = { url -> openExternalUrl(context, url) },
                        onTailorWithZap = { onTailorWithZap(job) }
                    )
                }
            } else {
                if (jobsState.agencies.isEmpty() && !jobsState.isSearching) {
                    ZapCard {
                        Text(
                            text = "Search by role and location above to generate tailored specialist recruitment agency recommendations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                }
                jobsState.agencies.forEach { agency ->
                    RecruitmentAgencyCard(
                        agency = agency,
                        resumeData = resumeData,
                        verifiedExperience = verifiedExperience,
                        onOpenWebsite = { openExternalUrl(context, agency.websiteUrl) },
                        onCopyEmail = {
                            clipboard.setText(AnnotatedString(agency.email))
                            onShowMessage("Recruiter email copied: ${agency.email}")
                        }
                    )
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }
}

@Composable
private fun PortalButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.height(48.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Slate900)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp), tint = Indigo600)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectJobCard(
    job: DirectJobRole,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onApplyWebsite: () -> Unit,
    onOpenPortal: (String) -> Unit,
    onTailorWithZap: () -> Unit
) {
    ZapCard(modifier = Modifier.testTag("job_card_${job.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Indigo50) {
                        Text(
                            text = "Direct Company",
                            style = MaterialTheme.typography.labelSmall,
                            color = Indigo700,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                        Text(
                            text = job.workMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(job.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                Text("${job.company} • ${job.location}", style = MaterialTheme.typography.bodySmall, color = Slate600)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
                    Text(
                        text = "${job.matchScore}% Match",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Emerald700,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.testTag("bookmark_job_${job.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Bookmarked in tracker" else "Bookmark job to tracker",
                        tint = if (isBookmarked) Indigo600 else Slate600
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Exp: ${job.experienceRequired}  •  ${job.salaryRange}",
            style = MaterialTheme.typography.labelMedium,
            color = Slate900
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(job.description, style = MaterialTheme.typography.bodySmall, color = Slate600)

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            job.matchedSkills.forEach { skill ->
                Surface(shape = RoundedCornerShape(6.dp), color = Emerald50) {
                    Text(skill, style = MaterialTheme.typography.labelSmall, color = Emerald700, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onApplyWebsite,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Company Site", maxLines = 1)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Button(
                onClick = onTailorWithZap,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("tailor_with_zap_${job.id}")
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tailor with Zap")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PortalButton("LinkedIn") { onOpenPortal(job.linkedInUrl) }
            PortalButton("Indeed") { onOpenPortal(job.indeedUrl) }
            PortalButton("Reed") { onOpenPortal(job.reedUrl) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecruitmentAgencyCard(
    agency: RecruitmentAgency,
    resumeData: ResumeData,
    verifiedExperience: VerifiedExperience,
    onOpenWebsite: () -> Unit,
    onCopyEmail: () -> Unit
) {
    val context = LocalContext.current

    ZapCard(modifier = Modifier.testTag("agency_card_${agency.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Business, contentDescription = null, tint = Indigo600)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(agency.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Slate600, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${agency.location} • ${agency.specialization}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            agency.typicalRoles.forEach { role ->
                Surface(shape = RoundedCornerShape(6.dp), color = Indigo50) {
                    Text(role, style = MaterialTheme.typography.labelSmall, color = Indigo700, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Surface(shape = RoundedCornerShape(10.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
            Text(
                text = "Outreach Tip: ${agency.outreachTip}",
                style = MaterialTheme.typography.bodySmall,
                color = Slate900,
                modifier = Modifier.fillMaxWidth().padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(agency.email, style = MaterialTheme.typography.labelSmall, color = Slate600)
            IconButton(onClick = onCopyEmail) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy agency email", tint = Indigo600)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val skillsList = resumeData.skills.technical.take(5).joinToString(", ").ifBlank { "Kotlin, System Design, REST APIs" }
                    val subject = Uri.encode("Candidate Introduction — ${verifiedExperience.formattedLabel} Experience")
                    val body = Uri.encode(
                        "Hello ${agency.name} Team,\n\nI am reaching out regarding ${agency.typicalRoles.firstOrNull() ?: "specialist"} opportunities in ${agency.location}. I bring ${verifiedExperience.formattedLabel} of verified experience across $skillsList.\n\nBest regards,\n${resumeData.contact.fullName.ifBlank { "Candidate" }}"
                    )
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${agency.email}?subject=$subject&body=$body"))
                    runCatching { context.startActivity(intent) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Email Intro")
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${agency.phone}"))
                    runCatching { context.startActivity(intent) }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Outlined.Call, contentDescription = "Call agency", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(
                onClick = onOpenWebsite,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Portal")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
    }
}
