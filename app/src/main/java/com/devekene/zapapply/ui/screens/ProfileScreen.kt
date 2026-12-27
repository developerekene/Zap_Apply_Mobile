package com.devekene.zapapply.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.R
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.util.DocumentTextExtractor
import com.devekene.zapapply.domain.util.ExtractedDocument
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.BulletCoachDialog
import com.devekene.zapapply.ui.components.EditEducationDialog
import com.devekene.zapapply.ui.components.EditExperienceDialog
import com.devekene.zapapply.ui.components.EditProjectDialog
import com.devekene.zapapply.ui.components.EditSkillsDialog
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.MasterProfileUiState
import com.devekene.zapapply.ui.theme.Emerald100
import com.devekene.zapapply.ui.theme.Emerald50
import com.devekene.zapapply.ui.theme.Emerald600
import com.devekene.zapapply.ui.theme.Emerald700
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileState: MasterProfileUiState,
    onImportDocument: (ExtractedDocument) -> Unit,
    onImportError: (String) -> Unit,
    onImportRawText: (String) -> Unit,
    onLoadSampleCv: () -> Unit,
    onRemoveCvAttachment: () -> Unit,
    onClearProfile: () -> Unit,
    onUpdateContact: (ContactInfo) -> Unit,
    onUpdateSummary: (String) -> Unit,
    onSaveExperience: (ExperienceItem) -> Unit,
    onDeleteExperience: (String) -> Unit,
    onMoveExperience: (Int, Int) -> Unit,
    onUpdateSkills: (SkillsProfile) -> Unit,
    onSaveEducation: (EducationItem) -> Unit,
    onDeleteEducation: (String) -> Unit,
    onSaveProject: (ProjectItem) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenBulletCoach: (expId: String, bulletIndex: Int) -> Unit,
    onRunBulletCoach: (metricContext: String) -> Unit,
    onApplyBulletRewrite: (String) -> Unit,
    onDismissBulletCoach: () -> Unit,
    onExploreMatchingRoles: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPasteModal by remember { mutableStateOf(false) }
    var showEditContactModal by remember { mutableStateOf(false) }
    var showEditSummaryModal by remember { mutableStateOf(false) }
    var showEditSkillsModal by remember { mutableStateOf(false) }
    var editingExperience by remember { mutableStateOf<Pair<Boolean, ExperienceItem?>>(false to null) }
    var editingEducation by remember { mutableStateOf<Pair<Boolean, EducationItem?>>(false to null) }
    var editingProject by remember { mutableStateOf<Pair<Boolean, ProjectItem?>>(false to null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    DocumentTextExtractor.extractFromUri(context, uri)
                }
                res.fold(
                    onSuccess = onImportDocument,
                    onFailure = { err -> onImportError(err.localizedMessage ?: "Could not read selected file.") }
                )
            }
        }
    }

    val supportedMimeTypes = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "text/plain",
        "image/png",
        "image/jpeg",
        "image/webp"
    )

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
                    text = "Master Candidate Profile & CV Vault",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900
                )
                Text(
                    text = "Upload PDF, DOCX, TXT, or CV images for Gemini parsing — or edit every role, bullet, skill, education & project directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 4.dp)
                )

                if (!profileState.hasProfileData) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_zap_hero),
                        contentDescription = "Zap Apply CV tailoring illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { filePickerLauncher.launch(supportedMimeTypes) },
                        enabled = !profileState.isParsing,
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("upload_cv_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload CV")
                    }
                    OutlinedButton(
                        onClick = { showPasteModal = true },
                        enabled = !profileState.isParsing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("paste_cv_button")
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste Text")
                    }
                }

                if (!profileState.hasProfileData) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onLoadSampleCv,
                        modifier = Modifier.align(Alignment.CenterHorizontally).testTag("load_sample_cv_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load Sample Candidate CV")
                    }
                }

                if (profileState.isParsing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Gemini is analyzing and structuring your resume...", style = MaterialTheme.typography.bodySmall, color = Indigo600)
                    }
                }

                profileState.errorMessage?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(top = 8.dp))
                }
            }

            profileState.attachment?.let { meta ->
                ZapCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = Indigo600)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meta.fileName, style = MaterialTheme.typography.titleSmall, color = Slate900)
                            Text("Uploaded ${meta.uploadDate} • ${meta.fileSize}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { filePickerLauncher.launch(supportedMimeTypes) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) { Text("Replace CV") }
                        OutlinedButton(
                            onClick = onRemoveCvAttachment,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) { Text("Remove CV") }
                    }
                }
            }

            if (profileState.resumeData.experience.isNotEmpty()) {
                ZapCard(containerColor = Emerald50, borderColor = Emerald100) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Verified, contentDescription = "Verified experience", tint = Emerald600, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Verified Experience: ${profileState.verifiedExperience.formattedLabel}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Emerald700,
                                modifier = Modifier.testTag("verified_experience_badge")
                            )
                            Text(
                                text = "Calculated deterministically by merging non-overlapping role timelines.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onExploreMatchingRoles,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("explore_matching_roles_cta")
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Explore Matching Roles & Apply")
                    }
                }
            }

            val resume = profileState.resumeData

            // Contact Details
            ZapCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Contact Details", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    IconButton(onClick = { showEditContactModal = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit contact details", tint = Indigo600)
                    }
                }
                Text(
                    text = if (resume.contact.fullName.isNotBlank() || resume.contact.email.isNotBlank()) {
                        resume.contact.formattedHeaderBlock()
                    } else {
                        "Tap edit to add your full name, email, phone, location, and LinkedIn."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600
                )
            }

            // Executive Summary
            ZapCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Executive Summary", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    IconButton(onClick = { showEditSummaryModal = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit summary", tint = Indigo600)
                    }
                }
                Text(
                    text = resume.summary.ifBlank { "Add a concise 2–3 sentence executive summary highlighting your impact." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (resume.summary.isNotBlank()) Slate900 else Slate600
                )
            }

            // Interactive Experience Section + Bullet Coach (#1 & #9)
            ZapCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WorkHistory, contentDescription = null, tint = Indigo600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Experience (${resume.experience.size})", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    }
                    TextButton(
                        onClick = { editingExperience = true to null },
                        modifier = Modifier.testTag("add_experience_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Role")
                    }
                }

                if (resume.experience.isEmpty()) {
                    Text("No roles added yet. Upload a CV or tap Add Role.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }

                resume.experience.forEachIndexed { idx, exp ->
                    if (idx > 0) HorizontalDivider(color = Slate200, modifier = Modifier.padding(vertical = 10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${exp.role} — ${exp.company}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate900)
                            Text(
                                text = "${exp.startDate} – ${if (exp.current) "Present" else exp.endDate}${if (exp.location.isNotBlank()) " • ${exp.location}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo600
                            )
                        }
                        Row {
                            if (idx > 0) {
                                IconButton(onClick = { onMoveExperience(idx, idx - 1) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move role up", tint = Slate600, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < resume.experience.lastIndex) {
                                IconButton(onClick = { onMoveExperience(idx, idx + 1) }) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move role down", tint = Slate600, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { editingExperience = true to exp }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit role", tint = Indigo600, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteExperience(exp.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete role", tint = Rose600, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    exp.achievements.forEachIndexed { bIdx, bullet ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = Slate600, modifier = Modifier.weight(1f).padding(top = 6.dp))
                            IconButton(
                                onClick = { onOpenBulletCoach(exp.id, bIdx) },
                                modifier = Modifier.testTag("strengthen_bullet_${exp.id}_$bIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Strengthen bullet with Gemini",
                                    tint = Indigo600,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Skills & Certifications CRUD
            ZapCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Skills & Certifications", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    IconButton(onClick = { showEditSkillsModal = true }, modifier = Modifier.testTag("edit_skills_button")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit skills", tint = Indigo600)
                    }
                }
                if (resume.skills.allSkills.isEmpty()) {
                    Text("Tap edit to add technical skills, tools, soft skills, and certifications.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    SkillGroupRow("Technical", resume.skills.technical)
                    SkillGroupRow("Tools & Frameworks", resume.skills.toolsAndFrameworks)
                    SkillGroupRow("Soft Skills", resume.skills.soft)
                    SkillGroupRow("Certifications", resume.skills.certifications)
                }
            }

            // Education & Projects CRUD
            ZapCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.School, contentDescription = null, tint = Indigo600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Education & Projects", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    }
                    Row {
                        TextButton(onClick = { editingEducation = true to null }) { Text("+ Edu") }
                        TextButton(onClick = { editingProject = true to null }) { Text("+ Proj") }
                    }
                }
                if (resume.education.isEmpty() && resume.projects.isEmpty()) {
                    Text("Add degrees, certifications, or standout portfolio projects.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                resume.education.forEach { edu ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${edu.degree} in ${edu.fieldOfStudy} — ${edu.institution}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Slate900)
                            Text("${edu.startDate} – ${edu.endDate} ${if (edu.grade.isNotBlank()) "• ${edu.grade}" else ""}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        Row {
                            IconButton(onClick = { editingEducation = true to edu }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit education", tint = Indigo600, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteEducation(edu.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete education", tint = Rose600, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                resume.projects.forEach { proj ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleSmall, color = Slate900)
                            Text(proj.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        Row {
                            IconButton(onClick = { editingProject = true to proj }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit project", tint = Indigo600, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = Rose600, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (profileState.hasProfileData) {
                OutlinedButton(
                    onClick = onClearProfile,
                    border = BorderStroke(1.dp, Rose600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_profile_button")
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Rose600)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear Master Profile", color = Rose600)
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }

    if (showPasteModal) {
        PasteResumeDialog(
            onDismiss = { showPasteModal = false },
            onConfirm = { text ->
                showPasteModal = false
                onImportRawText(text)
            }
        )
    }

    if (showEditContactModal) {
        EditContactDialog(
            contact = profileState.resumeData.contact,
            onDismiss = { showEditContactModal = false },
            onSave = { updated ->
                showEditContactModal = false
                onUpdateContact(updated)
            }
        )
    }

    if (showEditSummaryModal) {
        EditSummaryDialog(
            summary = profileState.resumeData.summary,
            onDismiss = { showEditSummaryModal = false },
            onSave = { updated ->
                showEditSummaryModal = false
                onUpdateSummary(updated)
            }
        )
    }

    if (showEditSkillsModal) {
        EditSkillsDialog(
            skills = profileState.resumeData.skills,
            onDismiss = { showEditSkillsModal = false },
            onSave = { updated ->
                showEditSkillsModal = false
                onUpdateSkills(updated)
            }
        )
    }

    if (editingExperience.first) {
        EditExperienceDialog(
            initial = editingExperience.second,
            onDismiss = { editingExperience = false to null },
            onSave = { item ->
                editingExperience = false to null
                onSaveExperience(item)
            }
        )
    }

    if (editingEducation.first) {
        EditEducationDialog(
            initial = editingEducation.second,
            onDismiss = { editingEducation = false to null },
            onSave = { item ->
                editingEducation = false to null
                onSaveEducation(item)
            }
        )
    }

    if (editingProject.first) {
        EditProjectDialog(
            initial = editingProject.second,
            onDismiss = { editingProject = false to null },
            onSave = { item ->
                editingProject = false to null
                onSaveProject(item)
            }
        )
    }

    if (profileState.bulletCoach.isOpen) {
        val bc = profileState.bulletCoach
        BulletCoachDialog(
            roleTitle = bc.roleTitle,
            company = bc.company,
            originalBullet = bc.originalBullet,
            isLoading = bc.isLoading,
            result = bc.result,
            errorMessage = bc.errorMessage,
            onGenerate = onRunBulletCoach,
            onApplyRewrite = onApplyBulletRewrite,
            onDismiss = onDismissBulletCoach
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillGroupRow(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelMedium, color = Slate600, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { skill ->
            Surface(shape = RoundedCornerShape(8.dp), color = Indigo50, border = BorderStroke(1.dp, Slate200)) {
                Text(skill, style = MaterialTheme.typography.labelMedium, color = Indigo700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
    }
}

@Composable
private fun PasteResumeDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Paste Resume Text") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Full CV / Resume content") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth().testTag("paste_resume_text_field")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                modifier = Modifier.testTag("confirm_paste_cv")
            ) { Text("Parse with Gemini") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditContactDialog(contact: ContactInfo, onDismiss: () -> Unit, onSave: (ContactInfo) -> Unit) {
    var fullName by remember { mutableStateOf(contact.fullName) }
    var email by remember { mutableStateOf(contact.email) }
    var phone by remember { mutableStateOf(contact.phone) }
    var location by remember { mutableStateOf(contact.location) }
    var linkedin by remember { mutableStateOf(contact.linkedin) }
    var github by remember { mutableStateOf(contact.github) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Contact Info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                OutlinedTextField(location, { location = it }, label = { Text("City / Location") }, singleLine = true)
                OutlinedTextField(linkedin, { linkedin = it }, label = { Text("LinkedIn") }, singleLine = true)
                OutlinedTextField(github, { github = it }, label = { Text("GitHub / Portfolio") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(contact.copy(fullName = fullName, email = email, phone = phone, location = location, linkedin = linkedin, github = github)) },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditSummaryDialog(summary: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(summary) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Summary") },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            Button(onClick = { onSave(text) }, colors = ButtonDefaults.buttonColors(containerColor = Indigo600)) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
