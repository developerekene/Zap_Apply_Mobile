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
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.R
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.ui.components.AiDemoNoticeBanner
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AuthMode
import com.devekene.zapapply.ui.state.MainTab
import com.devekene.zapapply.ui.state.MasterProfileUiState
import com.devekene.zapapply.ui.theme.Amber100
import com.devekene.zapapply.ui.theme.Amber50
import com.devekene.zapapply.ui.theme.Amber700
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
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    isAuthenticated: Boolean,
    isDemoAiMode: Boolean,
    profileState: MasterProfileUiState,
    onOpenAuth: (AuthMode) -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onImportRawText: (String) -> Unit,
    onLoadSampleCv: () -> Unit,
    onRemoveCvAttachment: () -> Unit,
    onClearProfile: () -> Unit,
    onUpdateContact: (ContactInfo) -> Unit,
    onUpdateSummary: (String) -> Unit,
    onExploreMatchingRoles: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPasteModal by remember { mutableStateOf(false) }
    var showEditContactModal by remember { mutableStateOf(false) }
    var showEditSummaryModal by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUri(uri)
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
            if (isDemoAiMode) {
                AiDemoNoticeBanner()
            }

            // Header Card with Hero Visual
            ZapCard {
                Text(
                    text = "Master Candidate Profile & CV Vault",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900
                )
                Text(
                    text = "Upload your PDF, DOCX, TXT, or resume image. Every tailored CV preserves your exact verified timeline.",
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

                // Strict CV Upload Gating Banner when logged out
                if (!isAuthenticated) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Amber50,
                        border = BorderStroke(1.dp, Amber100),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cv_upload_lock_banner")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Login required",
                                    tint = Amber700,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Login Required to Upload CV",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Amber700
                                )
                            }
                            Text(
                                text = "Create a free account or log in to securely upload CVs, paste resume text, and store your Master Profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate900,
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenAuth(AuthMode.LOGIN) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lock_banner_login_button")
                                ) {
                                    Text("Log In")
                                }
                                OutlinedButton(
                                    onClick = { onOpenAuth(AuthMode.SIGNUP) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lock_banner_signup_button")
                                ) {
                                    Text("Sign Up Free")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Upload & Paste Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            if (!isAuthenticated) {
                                onOpenAuth(AuthMode.LOGIN)
                            } else {
                                filePickerLauncher.launch(supportedMimeTypes)
                            }
                        },
                        enabled = !profileState.isParsing,
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_cv_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload CV")
                    }

                    OutlinedButton(
                        onClick = {
                            if (!isAuthenticated) {
                                onOpenAuth(AuthMode.LOGIN)
                            } else {
                                showPasteModal = true
                            }
                        },
                        enabled = !profileState.isParsing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("paste_cv_button")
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
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("load_sample_cv_button")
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
                        Text("Extracting structured ResumeData...", style = MaterialTheme.typography.bodySmall, color = Indigo600)
                    }
                }

                profileState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose600,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Attached CV Metadata Card
            profileState.attachment?.let { meta ->
                ZapCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = Indigo600)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(meta.fileName, style = MaterialTheme.typography.titleSmall, color = Slate900)
                                Text(
                                    text = "Uploaded ${meta.uploadDate} • ${meta.fileSize}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate600
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (!isAuthenticated) onOpenAuth(AuthMode.LOGIN)
                                else filePickerLauncher.launch(supportedMimeTypes)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Replace CV")
                        }
                        OutlinedButton(
                            onClick = onRemoveCvAttachment,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Remove CV")
                        }
                    }
                }
            }

            // Verified Experience Badge + Explore Matching Roles CTA
            if (profileState.resumeData.experience.isNotEmpty()) {
                ZapCard(
                    containerColor = Emerald50,
                    borderColor = Emerald100
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "Verified experience",
                            tint = Emerald600,
                            modifier = Modifier.size(22.dp)
                        )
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("explore_matching_roles_cta")
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Explore Matching Roles & Apply")
                    }
                }
            }

            // Structured Master Profile Sections
            if (profileState.hasProfileData) {
                val resume = profileState.resumeData

                // Contact Block
                ZapCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Contact Details", style = MaterialTheme.typography.titleMedium, color = Slate900)
                        IconButton(onClick = { showEditContactModal = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit contact details", tint = Indigo600)
                        }
                    }
                    Text(resume.contact.formattedHeaderBlock(), style = MaterialTheme.typography.bodyMedium, color = Slate600)
                }

                // Summary & Strengths
                ZapCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Executive Summary", style = MaterialTheme.typography.titleMedium, color = Slate900)
                        IconButton(onClick = { showEditSummaryModal = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit summary", tint = Indigo600)
                        }
                    }
                    Text(resume.summary, style = MaterialTheme.typography.bodyMedium, color = Slate900)
                    if (resume.strengths.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        resume.strengths.forEach { s ->
                            Text("• $s", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                }

                // Experience Timeline
                ZapCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WorkHistory, contentDescription = null, tint = Indigo600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Experience (${resume.experience.size} Roles)", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    resume.experience.forEachIndexed { idx, exp ->
                        if (idx > 0) HorizontalDivider(color = Slate200, modifier = Modifier.padding(vertical = 10.dp))
                        Text(
                            text = "${exp.role} — ${exp.company}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Slate900
                        )
                        Text(
                            text = "${exp.startDate} – ${if (exp.current) "Present" else exp.endDate} • ${exp.location}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Indigo600,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        exp.achievements.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                }

                // Skills Matrix
                ZapCard {
                    Text("Skills & Certifications", style = MaterialTheme.typography.titleMedium, color = Slate900)
                    Spacer(modifier = Modifier.height(8.dp))
                    SkillGroupRow("Technical", resume.skills.technical)
                    SkillGroupRow("Tools & Frameworks", resume.skills.toolsAndFrameworks)
                    SkillGroupRow("Soft Skills", resume.skills.soft)
                    SkillGroupRow("Certifications", resume.skills.certifications)
                }

                // Education & Projects
                if (resume.education.isNotEmpty() || resume.projects.isNotEmpty()) {
                    ZapCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.School, contentDescription = null, tint = Indigo600)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Education & Projects", style = MaterialTheme.typography.titleMedium, color = Slate900)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        resume.education.forEach { edu ->
                            Text(
                                text = "${edu.degree} in ${edu.fieldOfStudy} — ${edu.institution}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Slate900
                            )
                            Text(
                                text = "${edu.startDate} – ${edu.endDate} ${if (edu.grade.isNotBlank()) "• ${edu.grade}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        resume.projects.forEach { proj ->
                            Text(proj.name, style = MaterialTheme.typography.titleSmall, color = Slate900)
                            Text(proj.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                OutlinedButton(
                    onClick = onClearProfile,
                    border = BorderStroke(1.dp, Rose600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_profile_button")
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Rose600)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear Master Profile", color = Rose600)
                }
            }

            AppFooter(onSelectTab = onSelectTab, onOpenMembership = onOpenMembership)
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillGroupRow(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelMedium, color = Slate600, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { skill ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Indigo50,
                border = BorderStroke(1.dp, Slate200)
            ) {
                Text(
                    text = skill,
                    style = MaterialTheme.typography.labelMedium,
                    color = Indigo700,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun PasteResumeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paste_resume_text_field")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                modifier = Modifier.testTag("confirm_paste_cv")
            ) {
                Text("Parse with AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditContactDialog(
    contact: ContactInfo,
    onDismiss: () -> Unit,
    onSave: (ContactInfo) -> Unit
) {
    var fullName by remember { mutableStateOf(contact.fullName) }
    var email by remember { mutableStateOf(contact.email) }
    var phone by remember { mutableStateOf(contact.phone) }
    var location by remember { mutableStateOf(contact.location) }
    var linkedin by remember { mutableStateOf(contact.linkedin) }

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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        contact.copy(
                            fullName = fullName,
                            email = email,
                            phone = phone,
                            location = location,
                            linkedin = linkedin
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditSummaryDialog(
    summary: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(summary) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Summary") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
