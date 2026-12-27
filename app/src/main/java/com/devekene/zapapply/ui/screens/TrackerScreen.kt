package com.devekene.zapapply.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.OutreachType
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ApplicationVaultDialog
import com.devekene.zapapply.ui.components.OutreachGeneratorDialog
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.TrackerUiState
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.Purple50
import com.devekene.zapapply.ui.theme.Purple700
import com.devekene.zapapply.ui.theme.Rose50
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackerScreen(
    trackerState: TrackerUiState,
    onSearchChanged: (String) -> Unit,
    onStatusFilterSelected: (ApplicationStatus?) -> Unit,
    onStatusUpdated: (String, ApplicationStatus) -> Unit,
    onNotesUpdated: (String, String) -> Unit,
    onScheduleFollowUp: (String, Int?) -> Unit,
    onDeleteApplication: (String) -> Unit,
    onReopenInTailor: (TrackedApplication) -> Unit,
    onOpenOutreach: (TrackedApplication) -> Unit,
    onGenerateOutreach: (OutreachType, String, String) -> Unit,
    onDismissOutreach: () -> Unit,
    onOpenVault: (TrackedApplication) -> Unit,
    onDismissVault: () -> Unit,
    onOpenInterviewPrep: (TrackedApplication) -> Unit,
    onShowMessage: (String) -> Unit,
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
                    modifier = Modifier.testTag("tracker_back_to_more")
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
                Text("Application Pipeline & Vault", style = MaterialTheme.typography.headlineSmall, color = Slate900)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMiniCard("Total", trackerState.totalCount.toString(), Indigo600, Modifier.weight(1f))
                    KpiMiniCard("Avg ATS", "${trackerState.avgAtsScore}%", Emerald600, Modifier.weight(1f))
                    KpiMiniCard("Applied", trackerState.appliedCount.toString(), Slate900, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMiniCard("Interviews", trackerState.interviewCount.toString(), Purple700, Modifier.weight(1f))
                    KpiMiniCard("Offers", trackerState.offerCount.toString(), Emerald700, Modifier.weight(1f))
                    KpiMiniCard("Rejected", trackerState.archivedCount.toString(), Rose600, Modifier.weight(1f))
                }
            }

            ZapCard {
                OutlinedTextField(
                    value = trackerState.searchQuery,
                    onValueChange = onSearchChanged,
                    label = { Text("Search by role, company, or location") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tracker_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = trackerState.statusFilter == null,
                        onClick = { onStatusFilterSelected(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700)
                    )
                    ApplicationStatus.entries.forEach { status ->
                        FilterChip(
                            selected = trackerState.statusFilter == status,
                            onClick = { onStatusFilterSelected(status) },
                            label = { Text(status.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700)
                        )
                    }
                }
            }

            if (trackerState.filteredApplications.isEmpty()) {
                ZapCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = Indigo600, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No tracked applications yet", style = MaterialTheme.typography.titleMedium, color = Slate900)
                        Text(
                            text = "Generate a tailored package in Tailor Studio or bookmark a role in Jobs to monitor your pipeline, follow-ups, and document vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                trackerState.filteredApplications.forEach { app ->
                    TrackedApplicationCard(
                        app = app,
                        onStatusUpdated = { newStatus -> onStatusUpdated(app.id, newStatus) },
                        onNotesUpdated = { newNotes -> onNotesUpdated(app.id, newNotes) },
                        onScheduleFollowUp = { days -> onScheduleFollowUp(app.id, days) },
                        onDelete = { onDeleteApplication(app.id) },
                        onReopenInTailor = { onReopenInTailor(app) },
                        onOpenOutreach = { onOpenOutreach(app) },
                        onOpenVault = { onOpenVault(app) },
                        onOpenInterviewPrep = { onOpenInterviewPrep(app) }
                    )
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }

    trackerState.outreachState.targetApp?.let { targetApp ->
        OutreachGeneratorDialog(
            app = targetApp,
            isLoading = trackerState.outreachState.isLoading,
            result = trackerState.outreachState.result,
            errorMessage = trackerState.outreachState.errorMessage,
            onGenerate = onGenerateOutreach,
            onCopied = onShowMessage,
            onDismiss = onDismissOutreach
        )
    }

    trackerState.vaultPreviewApp?.let { vaultApp ->
        ApplicationVaultDialog(
            app = vaultApp,
            onCopied = onShowMessage,
            onDismiss = onDismissVault
        )
    }
}

@Composable
private fun KpiMiniCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = valueColor)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate600)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackedApplicationCard(
    app: TrackedApplication,
    onStatusUpdated: (ApplicationStatus) -> Unit,
    onNotesUpdated: (String) -> Unit,
    onScheduleFollowUp: (Int?) -> Unit,
    onDelete: () -> Unit,
    onReopenInTailor: () -> Unit,
    onOpenOutreach: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenInterviewPrep: () -> Unit
) {
    var expanded by remember(app.id) { mutableStateOf(false) }
    var notesDraft by remember(app.id, app.notes) { mutableStateOf(app.notes) }

    val (statusBg, statusFg) = when (app.status) {
        ApplicationStatus.SAVED -> Indigo50 to Indigo700
        ApplicationStatus.APPLIED -> Amber50 to Amber700
        ApplicationStatus.INTERVIEW_SCHEDULED -> Purple50 to Purple700
        ApplicationStatus.OFFER_RECEIVED -> Emerald50 to Emerald700
        ApplicationStatus.REJECTED -> Rose50 to Rose600
    }

    ZapCard(modifier = Modifier.testTag("tracker_card_${app.id}")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(app.jobTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                Text("${app.companyName} • ${app.location}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                        Text(app.status.label, style = MaterialTheme.typography.labelSmall, color = statusFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = Emerald50) {
                        Text("ATS ${app.atsScore}%", style = MaterialTheme.typography.labelSmall, color = Emerald700, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    }
                    if (app.hasVaultDocuments) {
                        Surface(shape = RoundedCornerShape(6.dp), color = Indigo50) {
                            Text("Vaulted", style = MaterialTheme.typography.labelSmall, color = Indigo700, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                        }
                    }
                    if (app.followUpDate.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(6.dp), color = Amber50) {
                            Text("Follow-up ${app.followUpDate}", style = MaterialTheme.typography.labelSmall, color = Amber700, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                        }
                    }
                    Text(app.appliedDate, style = MaterialTheme.typography.labelSmall, color = Slate600, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse details" else "Expand details",
                tint = Slate600
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = Slate200)
                Text("Update Pipeline Status", style = MaterialTheme.typography.labelMedium, color = Slate600)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApplicationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = app.status == st,
                            onClick = { onStatusUpdated(st) },
                            label = { Text(st.label) }
                        )
                    }
                }

                // Upgrade #7: Follow-Up Reminder Quick Scheduler
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Alarm, contentDescription = null, tint = Indigo600, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (app.followUpDate.isNotBlank()) "Follow-Up Reminder: ${app.followUpDate}" else "Schedule Follow-Up Reminder",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate900
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AssistChip(
                            onClick = { onScheduleFollowUp(3) },
                            label = { Text("+3 days") },
                            modifier = Modifier.testTag("followup_3d_${app.id}")
                        )
                        AssistChip(
                            onClick = { onScheduleFollowUp(5) },
                            label = { Text("+5 days") },
                            modifier = Modifier.testTag("followup_5d_${app.id}")
                        )
                        AssistChip(
                            onClick = { onScheduleFollowUp(7) },
                            label = { Text("+7 days") },
                            modifier = Modifier.testTag("followup_7d_${app.id}")
                        )
                        if (app.followUpDate.isNotBlank()) {
                            AssistChip(
                                onClick = { onScheduleFollowUp(null) },
                                label = { Text("Clear", color = Rose600) },
                                modifier = Modifier.testTag("followup_clear_${app.id}")
                            )
                        }
                    }
                }

                // Upgrades #6, #7, #8: Interview Prep, Gemini Outreach & Document Vault Actions
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (app.hasVaultDocuments) {
                        OutlinedButton(
                            onClick = onOpenVault,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("open_vault_${app.id}")
                        ) {
                            Icon(Icons.Outlined.FolderCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Document Vault")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenOutreach,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("open_outreach_${app.id}")
                    ) {
                        Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gemini Outreach")
                    }
                    if (app.status == ApplicationStatus.INTERVIEW_SCHEDULED) {
                        Button(
                            onClick = onOpenInterviewPrep,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("open_interview_prep_${app.id}")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Prep Interview")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenInterviewPrep,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("open_interview_prep_${app.id}")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Interview Prep")
                        }
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("Application Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onNotesUpdated(notesDraft) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Save Notes")
                    }
                    Button(
                        onClick = onReopenInTailor,
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open Studio")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete application", tint = Rose600)
                    }
                }
            }
        }
    }
}
