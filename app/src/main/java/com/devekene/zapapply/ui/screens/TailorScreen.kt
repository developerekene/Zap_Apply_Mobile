package com.devekene.zapapply.ui.screens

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
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.CvTemplateStyle
import com.devekene.zapapply.domain.model.ResumeDensity
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.util.NativeDocxExporter
import com.devekene.zapapply.domain.util.NativePdfExporter
import com.devekene.zapapply.domain.util.ZapNotificationCategory
import com.devekene.zapapply.ui.components.AppFooter
import com.devekene.zapapply.ui.components.ZapCard
import com.devekene.zapapply.ui.state.AppDestination
import com.devekene.zapapply.ui.state.TailorOutputTab
import com.devekene.zapapply.ui.state.TailorUiState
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

@Composable
fun TailorScreen(
    tailorState: TailorUiState,
    verifiedExperience: VerifiedExperience,
    onJobDetailsInputChanged: (String) -> Unit,
    onDismissSharedNotice: () -> Unit,
    onRunTailor: () -> Unit,
    onSelectOutputTab: (TailorOutputTab) -> Unit,
    onToggleDensity: (ResumeDensity) -> Unit,
    onSelectTemplate: (CvTemplateStyle) -> Unit,
    onChangeCoverLetterText: (String) -> Unit,
    onRegenerateTone: (CoverLetterTone) -> Unit,
    onSaveToTracker: () -> Unit,
    onAskCoachAboutJob: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onNotifyAction: (String, String, ZapNotificationCategory) -> Unit = { _, _, _ -> },
    onSelectDestination: (AppDestination) -> Unit,
    onOpenMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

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
            tailorState.sharedImportNotice?.let { notice ->
                ZapCard(containerColor = Indigo50, borderColor = Indigo600) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Indigo700, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissSharedNotice) { Text("Dismiss") }
                    }
                }
            }

            ZapCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1-Click Tailor Studio",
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

                Text(
                    text = "Paste job details — or Share directly from LinkedIn, Indeed, Glassdoor & Chrome into Zap Apply — for Gemini tailoring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(top = 6.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = tailorState.jobDetailsInput,
                    onValueChange = onJobDetailsInputChanged,
                    label = { Text("All Job Information & Instructions *") },
                    placeholder = {
                        Text("Paste job title, company, location, full job description, key skills, and any specific focus instructions...")
                    },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth().testTag("tailor_single_job_input")
                )

                tailorState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Rose50,
                        border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(10.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onRunTailor,
                    enabled = !tailorState.isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("tailor_generate_button")
                ) {
                    if (tailorState.isGenerating) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Gemini Tailoring Application...")
                    } else {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tailor CV, Cover Letter & STAR")
                    }
                }

                if (tailorState.jobDetailsInput.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onAskCoachAboutJob(
                                "Analyze how well my Master Profile fits this role and tell me the top gaps or angles to emphasize:\n\n${tailorState.jobDetailsInput.take(1500)}"
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("tailor_ask_coach_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Indigo600, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ask Gemini Coach About This Role")
                    }
                }
            }

            if (tailorState.isGenerating || tailorState.currentStage != null) {
                ZapCard(containerColor = Indigo50, borderColor = Indigo600) {
                    Text("Live 5-Stage Gemini Tailoring Pipeline", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Indigo700)
                    Spacer(modifier = Modifier.height(10.dp))
                    TailorStage.entries.forEach { stage ->
                        val isDone = tailorState.completedStages.contains(stage)
                        val isActive = tailorState.currentStage == stage
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            when {
                                isDone -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                                isActive -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Indigo600)
                                else -> Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = Slate600, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${stage.stepIndex}. ${stage.label}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (isActive) Indigo700 else Slate900
                            )
                        }
                    }
                }
            }

            tailorState.tailoredPackage?.let { pkg ->
                ZapCard {
                    ScrollableTabRow(selectedTabIndex = tailorState.selectedOutputTab.ordinal, containerColor = PureWhite, edgePadding = 0.dp) {
                        TailorOutputTab.entries.forEach { subTab ->
                            Tab(
                                selected = tailorState.selectedOutputTab == subTab,
                                onClick = { onSelectOutputTab(subTab) },
                                modifier = Modifier.testTag("tailor_subtab_${subTab.name.lowercase()}"),
                                text = { Text(subTab.label, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (tailorState.selectedOutputTab) {
                        TailorOutputTab.TAILORED_CV -> TailoredCvTab(
                            pkg = pkg,
                            density = tailorState.resumeDensity,
                            templateStyle = tailorState.selectedTemplate,
                            onToggleDensity = onToggleDensity,
                            onSelectTemplate = onSelectTemplate,
                            onCopy = {
                                clipboard.setText(AnnotatedString(pkg.tailoredResumePlainText))
                                onNotifyAction("Tailored CV Copied", "Copied tailored CV for ${pkg.jobTitle} to clipboard.", ZapNotificationCategory.TAILOR)
                            },
                            onExportPdf = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        NativePdfExporter.exportTailoredResumePdf(
                                            context = context,
                                            resume = pkg.tailoredResume,
                                            jobTitle = pkg.jobTitle,
                                            density = tailorState.resumeDensity,
                                            templateStyle = tailorState.selectedTemplate
                                        )
                                    }
                                    result.fold(
                                        onSuccess = { uri ->
                                            onNotifyAction("CV Downloaded as PDF", "Saved ${tailorState.selectedTemplate.label} A4 PDF resume for ${pkg.jobTitle}.", ZapNotificationCategory.DOWNLOAD)
                                            NativePdfExporter.launchPdfViewerOrShare(context, uri)
                                        },
                                        onFailure = { err -> onShowMessage(err.localizedMessage ?: "PDF export failed.") }
                                    )
                                }
                            },
                            onExportDocx = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        NativeDocxExporter.exportTailoredResumeDocx(
                                            context = context,
                                            resume = pkg.tailoredResume,
                                            jobTitle = pkg.jobTitle,
                                            templateStyle = tailorState.selectedTemplate
                                        )
                                    }
                                    result.fold(
                                        onSuccess = { uri ->
                                            onNotifyAction("CV Exported as DOCX", "Saved Word DOCX resume (${tailorState.selectedTemplate.label}) for ${pkg.jobTitle}.", ZapNotificationCategory.DOWNLOAD)
                                            NativeDocxExporter.launchDocxShare(context, uri)
                                        },
                                        onFailure = { err -> onShowMessage(err.localizedMessage ?: "DOCX export failed.") }
                                    )
                                }
                            }
                        )

                        TailorOutputTab.COVER_LETTER -> CoverLetterTab(
                            text = tailorState.editableCoverLetter,
                            selectedTone = tailorState.coverLetterTone,
                            onTextChange = onChangeCoverLetterText,
                            onSelectTone = onRegenerateTone,
                            onCopy = {
                                clipboard.setText(AnnotatedString(tailorState.editableCoverLetter))
                                onNotifyAction("Cover Letter Copied", "Copied tailored cover letter for ${pkg.jobTitle}.", ZapNotificationCategory.TAILOR)
                            },
                            onExportPdf = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        NativePdfExporter.exportTextDocumentPdf(
                                            context = context,
                                            title = "Cover Letter — ${pkg.jobTitle}",
                                            headerBlock = pkg.tailoredResume.contact.formattedHeaderBlock(),
                                            bodyText = tailorState.editableCoverLetter,
                                            fileNamePrefix = "ZapApply_CoverLetter",
                                            templateStyle = tailorState.selectedTemplate
                                        )
                                    }
                                    result.fold(
                                        onSuccess = { uri ->
                                            onNotifyAction("Cover Letter PDF Ready", "Saved cover letter PDF for ${pkg.jobTitle}.", ZapNotificationCategory.DOWNLOAD)
                                            NativePdfExporter.launchPdfViewerOrShare(context, uri)
                                        },
                                        onFailure = { err -> onShowMessage(err.localizedMessage ?: "PDF export failed.") }
                                    )
                                }
                            },
                            onExportDocx = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        NativeDocxExporter.exportCoverLetterDocx(
                                            context = context,
                                            title = "Cover Letter — ${pkg.jobTitle}",
                                            bodyText = tailorState.editableCoverLetter
                                        )
                                    }
                                    result.fold(
                                        onSuccess = { uri ->
                                            onNotifyAction("Cover Letter DOCX Ready", "Saved Word DOCX cover letter for ${pkg.jobTitle}.", ZapNotificationCategory.DOWNLOAD)
                                            NativeDocxExporter.launchDocxShare(context, uri)
                                        },
                                        onFailure = { err -> onShowMessage(err.localizedMessage ?: "DOCX export failed.") }
                                    )
                                }
                            }
                        )

                        TailorOutputTab.STAR_STATEMENT -> StarStatementTab(
                            pkg = pkg,
                            onCopy = {
                                val combined = buildString {
                                    appendLine(pkg.personalStatementHeader)
                                    appendLine()
                                    pkg.starStatements.forEach { star ->
                                        appendLine(star.toPlainText())
                                        appendLine()
                                    }
                                }
                                clipboard.setText(AnnotatedString(combined.trim()))
                                onNotifyAction("STAR Statement Copied", "Copied STAR statements for ${pkg.jobTitle}.", ZapNotificationCategory.TAILOR)
                            },
                            onExportPdf = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        NativePdfExporter.exportStarStatementPdf(
                                            context = context,
                                            headerBlock = pkg.personalStatementHeader,
                                            jobTitle = pkg.jobTitle,
                                            criteria = pkg.starStatements
                                        )
                                    }
                                    result.fold(
                                        onSuccess = { uri ->
                                            onNotifyAction("STAR Statement PDF Ready", "Saved A4 PDF STAR statement for ${pkg.jobTitle}.", ZapNotificationCategory.DOWNLOAD)
                                            NativePdfExporter.launchPdfViewerOrShare(context, uri)
                                        },
                                        onFailure = { err -> onShowMessage(err.localizedMessage ?: "PDF export failed.") }
                                    )
                                }
                            }
                        )

                        TailorOutputTab.ATS_AUDIT -> EmbeddedAtsAuditTab(
                            pkg = pkg,
                            onSaveToTracker = onSaveToTracker
                        )
                    }
                }
            }

            AppFooter(onSelectDestination = onSelectDestination, onOpenMembership = onOpenMembership)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TailoredCvTab(
    pkg: TailoredPackage,
    density: ResumeDensity,
    templateStyle: CvTemplateStyle,
    onToggleDensity: (ResumeDensity) -> Unit,
    onSelectTemplate: (CvTemplateStyle) -> Unit,
    onCopy: () -> Unit,
    onExportPdf: () -> Unit,
    onExportDocx: () -> Unit
) {
    val previewFont = if (templateStyle == CvTemplateStyle.EXECUTIVE) FontFamily.Serif else FontFamily.SansSerif
    val previewAccent = when (templateStyle) {
        CvTemplateStyle.EXECUTIVE -> Slate900
        CvTemplateStyle.MODERN_TECH -> Indigo700
        CvTemplateStyle.MINIMALIST -> Emerald700
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("CV Template Style", style = MaterialTheme.typography.labelMedium, color = Slate600)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CvTemplateStyle.entries.forEach { style ->
                FilterChip(
                    selected = templateStyle == style,
                    onClick = { onSelectTemplate(style) },
                    label = { Text(style.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700),
                    modifier = Modifier.testTag("template_${style.id}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ResumeDensity.entries.forEach { d ->
                    FilterChip(
                        selected = density == d,
                        onClick = { onToggleDensity(d) },
                        label = { Text(d.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700)
                    )
                }
            }
            Text("Verified: ${pkg.verifiedExperienceStatement}", style = MaterialTheme.typography.labelSmall, color = Emerald700)
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (templateStyle == CvTemplateStyle.MINIMALIST) PureWhite else Slate50,
            border = BorderStroke(if (templateStyle == CvTemplateStyle.EXECUTIVE) 1.5.dp else 1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            val spacing = if (density == ResumeDensity.COMPACT) 4.dp else 8.dp
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(spacing)) {
                Text(
                    text = pkg.tailoredResume.contact.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFamily = previewFont),
                    color = Slate900
                )
                Text(
                    text = pkg.tailoredResume.contact.formattedHeaderBlock(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont),
                    color = Slate600
                )
                HorizontalDivider(color = previewAccent.copy(alpha = 0.35f))
                Text("SUMMARY", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = previewFont), color = previewAccent)
                Text(pkg.tailoredResume.summary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont), color = Slate900)
                Text("EXPERIENCE (ALL ROLES RETAINED)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = previewFont), color = previewAccent)
                pkg.tailoredResume.experience.forEach { exp ->
                    Text("${exp.role} | ${exp.company}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = previewFont), color = Slate900)
                    Text("${exp.startDate} – ${if (exp.current) "Present" else exp.endDate}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                    exp.achievements.forEach { b ->
                        Text("• $b", style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFont), color = Slate900)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("copy_tailored_cv")
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy")
            }
            OutlinedButton(
                onClick = onExportDocx,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_cv_docx")
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("DOCX")
            }
            Button(
                onClick = onExportPdf,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_cv_pdf")
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverLetterTab(
    text: String,
    selectedTone: CoverLetterTone,
    onTextChange: (String) -> Unit,
    onSelectTone: (CoverLetterTone) -> Unit,
    onCopy: () -> Unit,
    onExportPdf: () -> Unit,
    onExportDocx: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Regenerate Tone with Gemini", style = MaterialTheme.typography.labelMedium, color = Slate600)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CoverLetterTone.entries.forEach { tone ->
                FilterChip(
                    selected = tone == selectedTone,
                    onClick = { onSelectTone(tone) },
                    label = { Text(tone.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700)
                )
            }
        }

        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            minLines = 10,
            maxLines = 18,
            modifier = Modifier.fillMaxWidth().testTag("editable_cover_letter")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCopy, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy")
            }
            OutlinedButton(onClick = onExportDocx, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("DOCX")
            }
            Button(
                onClick = onExportPdf,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF")
            }
        }
    }
}

@Composable
private fun StarStatementTab(pkg: TailoredPackage, onCopy: () -> Unit, onExportPdf: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
            Text(pkg.personalStatementHeader, style = MaterialTheme.typography.bodySmall, color = Slate600, modifier = Modifier.fillMaxWidth().padding(12.dp))
        }

        pkg.starStatements.forEach { star ->
            Surface(shape = RoundedCornerShape(12.dp), color = PureWhite, border = BorderStroke(1.dp, Slate200), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(star.criterion, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Indigo700)
                    Text("Situation: ${star.situation}", style = MaterialTheme.typography.bodySmall, color = Slate900)
                    Text("Task: ${star.task}", style = MaterialTheme.typography.bodySmall, color = Slate900)
                    Text("Action: ${star.action}", style = MaterialTheme.typography.bodySmall, color = Slate900)
                    Text("Result: ${star.result}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Emerald700)
                }
            }
        }

        if (pkg.interviewQaPrep.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(12.dp), color = Indigo50, border = BorderStroke(1.dp, Slate200)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gemini Interview Q&A Prep", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Indigo700)
                    pkg.interviewQaPrep.forEach { qa ->
                        Text(qa, style = MaterialTheme.typography.bodySmall, color = Slate900)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCopy, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy STAR")
            }
            Button(
                onClick = onExportPdf,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF Export")
            }
        }
    }
}

@Composable
private fun EmbeddedAtsAuditTab(pkg: TailoredPackage, onSaveToTracker: () -> Unit) {
    val audit = pkg.atsAudit
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("ATS Match Score", style = MaterialTheme.typography.labelMedium, color = Slate600)
                Text("${audit.overallScore}%", style = MaterialTheme.typography.headlineMedium, color = Emerald600)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Formatting: ${audit.formattingIntegrityScore}%", style = MaterialTheme.typography.bodySmall, color = Slate900)
                Text("Impact Verbs: ${audit.impactVerbsScore}%", style = MaterialTheme.typography.bodySmall, color = Slate900)
            }
        }

        audit.complianceChecklist.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (item.passed) Emerald600 else Slate600, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = Slate900)
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
            }
        }

        Button(
            onClick = onSaveToTracker,
            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_to_tracker_button")
        ) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save to Tracker & Document Vault")
        }
    }
}
