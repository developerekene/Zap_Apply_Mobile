package com.devekene.zapapply.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.BulletImprovementResult
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.ui.theme.Emerald50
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
import java.util.UUID

@Composable
fun EditExperienceDialog(
    initial: ExperienceItem?,
    onDismiss: () -> Unit,
    onSave: (ExperienceItem) -> Unit
) {
    var role by remember { mutableStateOf(initial?.role.orEmpty()) }
    var company by remember { mutableStateOf(initial?.company.orEmpty()) }
    var location by remember { mutableStateOf(initial?.location.orEmpty()) }
    var startDate by remember { mutableStateOf(initial?.startDate.orEmpty()) }
    var endDate by remember { mutableStateOf(initial?.endDate.orEmpty()) }
    var isCurrent by remember { mutableStateOf(initial?.current ?: false) }
    var bulletsText by remember { mutableStateOf(initial?.achievements?.joinToString("\n").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (initial == null) "Add Experience Role" else "Edit Experience Role") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(role, { role = it }, label = { Text("Job Title / Role *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(company, { company = it }, label = { Text("Company *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(location, { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        startDate,
                        { startDate = it },
                        label = { Text("Start (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (isCurrent) "Present" else endDate,
                        onValueChange = { endDate = it },
                        enabled = !isCurrent,
                        label = { Text("End (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isCurrent, onCheckedChange = { isCurrent = it })
                    Text("I currently work here", style = MaterialTheme.typography.bodySmall, color = Slate900)
                }
                OutlinedTextField(
                    value = bulletsText,
                    onValueChange = { bulletsText = it },
                    label = { Text("Key Achievements (one bullet per line)") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bullets = bulletsText.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotBlank() }
                    onSave(
                        ExperienceItem(
                            id = initial?.id?.ifBlank { null } ?: "exp_${UUID.randomUUID().toString().take(8)}",
                            role = role.trim(),
                            company = company.trim(),
                            location = location.trim(),
                            startDate = startDate.trim(),
                            endDate = if (isCurrent) "Present" else endDate.trim(),
                            current = isCurrent,
                            achievements = bullets
                        )
                    )
                },
                enabled = role.isNotBlank() && company.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                modifier = Modifier.testTag("save_experience_button")
            ) { Text("Save Role") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditEducationDialog(
    initial: EducationItem?,
    onDismiss: () -> Unit,
    onSave: (EducationItem) -> Unit
) {
    var institution by remember { mutableStateOf(initial?.institution.orEmpty()) }
    var degree by remember { mutableStateOf(initial?.degree.orEmpty()) }
    var field by remember { mutableStateOf(initial?.fieldOfStudy.orEmpty()) }
    var startDate by remember { mutableStateOf(initial?.startDate.orEmpty()) }
    var endDate by remember { mutableStateOf(initial?.endDate.orEmpty()) }
    var grade by remember { mutableStateOf(initial?.grade.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (initial == null) "Add Education" else "Edit Education") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(institution, { institution = it }, label = { Text("Institution *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(degree, { degree = it }, label = { Text("Degree *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(field, { field = it }, label = { Text("Field of Study") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(startDate, { startDate = it }, label = { Text("Start Year") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(endDate, { endDate = it }, label = { Text("End Year") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(grade, { grade = it }, label = { Text("Grade / Honors") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        EducationItem(
                            id = initial?.id?.ifBlank { null } ?: "edu_${UUID.randomUUID().toString().take(8)}",
                            institution = institution.trim(),
                            degree = degree.trim(),
                            fieldOfStudy = field.trim(),
                            startDate = startDate.trim(),
                            endDate = endDate.trim(),
                            grade = grade.trim()
                        )
                    )
                },
                enabled = institution.isNotBlank() && degree.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditProjectDialog(
    initial: ProjectItem?,
    onDismiss: () -> Unit,
    onSave: (ProjectItem) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var techCsv by remember { mutableStateOf(initial?.technologies?.joinToString(", ").orEmpty()) }
    var link by remember { mutableStateOf(initial?.link.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (initial == null) "Add Project" else "Edit Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Project Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description & Impact") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(techCsv, { techCsv = it }, label = { Text("Technologies (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(link, { link = it }, label = { Text("URL / GitHub Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ProjectItem(
                            id = initial?.id?.ifBlank { null } ?: "proj_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            description = description.trim(),
                            technologies = techCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            link = link.trim()
                        )
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditSkillsDialog(
    skills: SkillsProfile,
    onDismiss: () -> Unit,
    onSave: (SkillsProfile) -> Unit
) {
    var technical by remember { mutableStateOf(skills.technical.joinToString(", ")) }
    var tools by remember { mutableStateOf(skills.toolsAndFrameworks.joinToString(", ")) }
    var soft by remember { mutableStateOf(skills.soft.joinToString(", ")) }
    var certs by remember { mutableStateOf(skills.certifications.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Skills & Certifications") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Separate items with commas.", style = MaterialTheme.typography.labelSmall, color = Slate600)
                OutlinedTextField(technical, { technical = it }, label = { Text("Technical Skills") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tools, { tools = it }, label = { Text("Tools & Frameworks") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(soft, { soft = it }, label = { Text("Soft Skills") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(certs, { certs = it }, label = { Text("Certifications") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    fun parse(s: String) = s.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    onSave(
                        SkillsProfile(
                            technical = parse(technical),
                            toolsAndFrameworks = parse(tools),
                            soft = parse(soft),
                            certifications = parse(certs)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600)
            ) { Text("Save Skills") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Upgrade #9: Inline Gemini CV Bullet Impact Improver & Metric Coach
 */
@Composable
fun BulletCoachDialog(
    roleTitle: String,
    company: String,
    originalBullet: String,
    isLoading: Boolean,
    result: BulletImprovementResult?,
    errorMessage: String?,
    onGenerate: (metricContext: String) -> Unit,
    onApplyRewrite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var metricContext by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Indigo600, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gemini Bullet Impact Coach")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("$roleTitle • $company", style = MaterialTheme.typography.labelSmall, color = Indigo700)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(originalBullet, style = MaterialTheme.typography.bodySmall, color = Slate900)
                    }
                }

                OutlinedTextField(
                    value = metricContext,
                    onValueChange = { metricContext = it },
                    label = { Text("Add real metrics (optional)") },
                    placeholder = { Text("e.g., team of 6, cut load time 38%, 50k active users, £200k revenue...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("bullet_coach_metric_input")
                )

                Button(
                    onClick = { onGenerate(metricContext) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("bullet_coach_generate_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Strengthening with Gemini...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Quantified Rewrites")
                    }
                }

                errorMessage?.let { err ->
                    Surface(shape = RoundedCornerShape(8.dp), color = Rose50) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Rose600, modifier = Modifier.padding(8.dp))
                    }
                }

                result?.let { res ->
                    if (res.coachingTip.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Emerald50) {
                            Text(
                                text = "Coach Tip: ${res.coachingTip}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald700,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Text("Tap a rewrite to apply it to your CV:", style = MaterialTheme.typography.labelMedium, color = Slate600)
                    res.suggestions.forEach { rewrite ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Indigo50.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Indigo600.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyRewrite(rewrite) }
                        ) {
                            Text(
                                text = "• $rewrite",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Slate900,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
