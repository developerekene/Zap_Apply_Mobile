package com.devekene.zapapply.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.OutreachMessageResult
import com.devekene.zapapply.domain.model.OutreachType
import com.devekene.zapapply.domain.model.TrackedApplication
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

/**
 * Upgrade #7: Gemini Cold Outreach & Follow-Up Message Generator Dialog
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutreachGeneratorDialog(
    app: TrackedApplication,
    isLoading: Boolean,
    result: OutreachMessageResult?,
    errorMessage: String?,
    onGenerate: (type: OutreachType, recipientName: String, extraContext: String) -> Unit,
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedType by remember { mutableStateOf(OutreachType.APPLICATION_FOLLOW_UP) }
    var recipientName by remember { mutableStateOf("") }
    var extraContext by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Indigo600, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gemini Outreach & Follow-Up")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${app.jobTitle} • ${app.companyName}", style = MaterialTheme.typography.labelMedium, color = Indigo700)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutreachType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Indigo50, selectedLabelColor = Indigo700)
                        )
                    }
                }

                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text("Recruiter / Hiring Manager Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraContext,
                    onValueChange = { extraContext = it },
                    label = { Text("Context (e.g., met at tech screen, applied 5 days ago)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onGenerate(selectedType, recipientName, extraContext) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("outreach_generate_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Drafting with Gemini...")
                    } else {
                        Text("Generate ${selectedType.label}")
                    }
                }

                errorMessage?.let { err ->
                    Surface(shape = RoundedCornerShape(8.dp), color = Rose50) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(8.dp))
                    }
                }

                result?.let { res ->
                    Surface(shape = RoundedCornerShape(10.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (res.subject.isNotBlank()) {
                                Text("Subject: ${res.subject}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate900)
                            }
                            Text(res.body, style = MaterialTheme.typography.bodySmall, color = Slate900)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val text = if (res.subject.isNotBlank()) "Subject: ${res.subject}\n\n${res.body}" else res.body
                                clipboard.setText(AnnotatedString(text))
                                onCopied("Copied outreach draft to clipboard.")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_SENDTO,
                                    Uri.parse("mailto:?subject=${Uri.encode(res.subject)}&body=${Uri.encode(res.body)}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/**
 * Upgrade #8: Application Document Vault Viewer (Tailored CV, Cover Letter, STAR Snapshot synced in Firestore)
 */
@Composable
fun ApplicationVaultDialog(
    app: TrackedApplication,
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var tabIdx by remember { mutableIntStateOf(0) }
    val cvText = app.savedTailoredCvText.ifBlank { app.tailoredPackage?.tailoredResumePlainText.orEmpty() }
    val letterText = app.savedCoverLetterText.ifBlank { app.tailoredPackage?.coverLetter.orEmpty() }
    val starText = app.savedStarText.ifBlank {
        app.tailoredPackage?.starStatements?.joinToString("\n\n") { it.toPlainText() }.orEmpty()
    }
    val activeContent = when (tabIdx) {
        0 -> cvText.ifBlank { "No tailored CV snapshot saved for this role yet." }
        1 -> letterText.ifBlank { "No tailored cover letter saved for this role yet." }
        else -> starText.ifBlank { "No STAR statements saved for this role yet." }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FolderCopy, contentDescription = null, tint = Indigo600, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Document Vault", style = MaterialTheme.typography.titleMedium)
                    Text("${app.jobTitle} • ${app.companyName}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tabIdx, containerColor = PureWhite) {
                    Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text("CV", style = MaterialTheme.typography.labelMedium) })
                    Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text("Cover Letter", style = MaterialTheme.typography.labelMedium) })
                    Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text("STAR", style = MaterialTheme.typography.labelMedium) })
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(activeContent, style = MaterialTheme.typography.bodySmall, color = Slate900)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(activeContent))
                    onCopied("Copied vaulted document to clipboard.")
                },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Document")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
