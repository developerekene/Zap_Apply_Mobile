package com.devekene.zapapply.domain.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.devekene.zapapply.domain.model.CvTemplateStyle
import com.devekene.zapapply.domain.model.ResumeData
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates real, valid Office Open XML (.docx) Word documents natively without external libraries
 * or broad storage permissions, sharing via Android FileProvider.
 */
object NativeDocxExporter {

    private const val DOCX_MIME =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    fun exportTailoredResumeDocx(
        context: Context,
        resume: ResumeData,
        jobTitle: String,
        templateStyle: CvTemplateStyle = CvTemplateStyle.MODERN_TECH
    ): Result<Uri> {
        val accentHex = when (templateStyle) {
            CvTemplateStyle.EXECUTIVE -> "1E293B"
            CvTemplateStyle.MODERN_TECH -> "4F46E5"
            CvTemplateStyle.MINIMALIST -> "0F766E"
        }
        val bodyXml = buildString {
            append(paragraphXml(resume.contact.fullName.ifBlank { "Candidate Resume" }, bold = true, sizeHalfPt = 34, colorHex = "0F172A"))
            val contactLine = listOf(
                resume.contact.email,
                resume.contact.phone,
                resume.contact.location,
                resume.contact.linkedin,
                resume.contact.github
            ).filter { it.isNotBlank() }.joinToString(" | ")
            if (contactLine.isNotBlank()) {
                append(paragraphXml(contactLine, bold = false, sizeHalfPt = 19, colorHex = "475569"))
            }
            if (jobTitle.isNotBlank()) {
                append(paragraphXml("Target Role: $jobTitle", bold = true, sizeHalfPt = 21, colorHex = accentHex))
            }

            if (resume.summary.isNotBlank()) {
                append(paragraphXml("PROFESSIONAL SUMMARY", bold = true, sizeHalfPt = 22, colorHex = accentHex, spaceBefore = 180))
                append(paragraphXml(resume.summary, bold = false, sizeHalfPt = 20, colorHex = "1E293B"))
            }

            if (resume.skills.allSkills.isNotEmpty()) {
                append(paragraphXml("CORE SKILLS & TECHNOLOGIES", bold = true, sizeHalfPt = 22, colorHex = accentHex, spaceBefore = 180))
                append(paragraphXml(resume.skills.allSkills.joinToString(" • "), bold = false, sizeHalfPt = 20, colorHex = "1E293B"))
            }

            if (resume.experience.isNotEmpty()) {
                append(paragraphXml("PROFESSIONAL EXPERIENCE", bold = true, sizeHalfPt = 22, colorHex = accentHex, spaceBefore = 180))
                resume.experience.forEach { exp ->
                    val dates = "${exp.startDate} – ${if (exp.current) "Present" else exp.endDate}"
                    append(paragraphXml("${exp.role} — ${exp.company}", bold = true, sizeHalfPt = 21, colorHex = "0F172A", spaceBefore = 120))
                    append(paragraphXml("$dates${if (exp.location.isNotBlank()) " | ${exp.location}" else ""}", bold = false, sizeHalfPt = 18, colorHex = "475569"))
                    exp.achievements.forEach { b ->
                        append(paragraphXml("•  $b", bold = false, sizeHalfPt = 20, colorHex = "1E293B", spaceBefore = 40))
                    }
                }
            }

            if (resume.education.isNotEmpty()) {
                append(paragraphXml("EDUCATION", bold = true, sizeHalfPt = 22, colorHex = accentHex, spaceBefore = 180))
                resume.education.forEach { edu ->
                    append(paragraphXml("${edu.degree} in ${edu.fieldOfStudy} — ${edu.institution} (${edu.endDate})", bold = false, sizeHalfPt = 20, colorHex = "1E293B"))
                }
            }
        }
        return writeDocx(
            context = context,
            fileName = "ZapApply_${templateStyle.id}_${sanitize(jobTitle)}.docx",
            bodyXml = bodyXml
        )
    }

    fun exportCoverLetterDocx(
        context: Context,
        title: String,
        bodyText: String
    ): Result<Uri> {
        val bodyXml = buildString {
            append(paragraphXml(title, bold = true, sizeHalfPt = 26, colorHex = "4F46E5", spaceBefore = 60))
            bodyText.split("\n\n").forEach { para ->
                if (para.isNotBlank()) {
                    append(paragraphXml(para.trim(), bold = false, sizeHalfPt = 21, colorHex = "1E293B", spaceBefore = 120))
                }
            }
        }
        return writeDocx(
            context = context,
            fileName = "ZapApply_CoverLetter_${sanitize(title)}.docx",
            bodyXml = bodyXml
        )
    }

    fun launchDocxShare(context: Context, uri: Uri): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = DOCX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Tailored Word Document", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, DOCX_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share or Open Word DOCX").apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(viewIntent))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun writeDocx(context: Context, fileName: String, bodyXml: String): Result<Uri> {
        return try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val outFile = File(dir, fileName)
            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                addZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
                addZipEntry(zip, "_rels/.rels", RELS_XML)
                addZipEntry(
                    zip,
                    "word/document.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/></w:sectPr>
  </w:body>
</w:document>"""
                )
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun addZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun paragraphXml(
        text: String,
        bold: Boolean,
        sizeHalfPt: Int,
        colorHex: String,
        spaceBefore: Int = 60
    ): String {
        val escaped = escapeXml(text)
        val boldTag = if (bold) "<w:b/>" else ""
        return """<w:p><w:pPr><w:spacing w:before="$spaceBefore" w:after="60"/></w:pPr><w:r><w:rPr>$boldTag<w:color w:val="$colorHex"/><w:sz w:val="$sizeHalfPt"/><w:szCs w:val="$sizeHalfPt"/></w:rPr><w:t xml:space="preserve">$escaped</w:t></w:r></w:p>"""
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun sanitize(raw: String): String =
        raw.replace(Regex("""[^A-Za-z0-9_-]"""), "_").take(32).ifBlank { "Document" }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    private const val RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
}
