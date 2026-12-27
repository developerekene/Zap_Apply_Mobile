package com.devekene.zapapply.domain.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.devekene.zapapply.domain.model.CvTemplateStyle
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.ResumeDensity
import com.devekene.zapapply.domain.model.StarCriterion
import java.io.File
import java.io.FileOutputStream

object NativePdfExporter {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val MARGIN_X = 42f
    private const val MARGIN_TOP = 40f
    private const val MARGIN_BOTTOM = 40f

    fun exportTailoredResumePdf(
        context: Context,
        resume: ResumeData,
        jobTitle: String,
        density: ResumeDensity,
        templateStyle: CvTemplateStyle = CvTemplateStyle.MODERN_TECH
    ): Result<Uri> {
        val blocks = buildList {
            add(PdfBlock.Heading(resume.contact.fullName.ifBlank { "Candidate Resume" }))
            val contactLine = listOf(
                resume.contact.email,
                resume.contact.phone,
                resume.contact.location,
                resume.contact.linkedin,
                resume.contact.github
            ).filter { it.isNotBlank() }.joinToString("  |  ")
            if (contactLine.isNotBlank()) add(PdfBlock.Subtle(contactLine))
            if (jobTitle.isNotBlank()) add(PdfBlock.Accent("Target Role: $jobTitle"))
            add(PdfBlock.Divider)

            if (resume.summary.isNotBlank()) {
                add(PdfBlock.SectionTitle("PROFESSIONAL SUMMARY"))
                add(PdfBlock.Body(resume.summary))
            }

            if (resume.skills.allSkills.isNotEmpty()) {
                add(PdfBlock.SectionTitle("CORE SKILLS & TECHNOLOGIES"))
                add(PdfBlock.Body(resume.skills.allSkills.joinToString("  •  ")))
            }

            if (resume.experience.isNotEmpty()) {
                add(PdfBlock.SectionTitle("PROFESSIONAL EXPERIENCE"))
                resume.experience.forEach { exp ->
                    val dates = "${exp.startDate} – ${if (exp.current) "Present" else exp.endDate}"
                    val meta = listOf(dates, exp.location).filter { it.isNotBlank() }.joinToString(" | ")
                    add(PdfBlock.RoleHeader("${exp.role} — ${exp.company}", meta))
                    exp.achievements.forEach { bullet ->
                        add(PdfBlock.Bullet(bullet))
                    }
                }
            }

            if (resume.projects.isNotEmpty()) {
                add(PdfBlock.SectionTitle("SELECTED PROJECTS"))
                resume.projects.forEach { proj ->
                    val tech = if (proj.technologies.isNotEmpty()) " (${proj.technologies.joinToString(", ")})" else ""
                    add(PdfBlock.Body("${proj.name}$tech — ${proj.description}"))
                }
            }

            if (resume.education.isNotEmpty()) {
                add(PdfBlock.SectionTitle("EDUCATION"))
                resume.education.forEach { edu ->
                    val gradeStr = if (edu.grade.isNotBlank()) " • ${edu.grade}" else ""
                    add(PdfBlock.Body("${edu.degree} in ${edu.fieldOfStudy} — ${edu.institution} (${edu.endDate})$gradeStr"))
                }
            }
        }

        return renderPdf(
            context = context,
            fileName = "ZapApply_${templateStyle.id}_${sanitizeFileName(jobTitle)}.pdf",
            blocks = blocks,
            compact = density == ResumeDensity.COMPACT,
            templateStyle = templateStyle,
            maxPages = 2
        )
    }

    fun exportTextDocumentPdf(
        context: Context,
        title: String,
        headerBlock: String,
        bodyText: String,
        fileNamePrefix: String,
        templateStyle: CvTemplateStyle = CvTemplateStyle.MODERN_TECH
    ): Result<Uri> {
        val blocks = buildList {
            if (headerBlock.isNotBlank()) {
                headerBlock.lines().forEachIndexed { idx, line ->
                    if (idx == 0) add(PdfBlock.Heading(line)) else add(PdfBlock.Subtle(line))
                }
                add(PdfBlock.Divider)
            }
            add(PdfBlock.SectionTitle(title.uppercase()))
            bodyText.split("\n\n").forEach { paragraph ->
                if (paragraph.isNotBlank()) add(PdfBlock.Body(paragraph.trim()))
            }
        }
        return renderPdf(
            context = context,
            fileName = "${fileNamePrefix}_${sanitizeFileName(title)}.pdf",
            blocks = blocks,
            compact = false,
            templateStyle = templateStyle,
            maxPages = 2
        )
    }

    fun exportStarStatementPdf(
        context: Context,
        headerBlock: String,
        jobTitle: String,
        criteria: List<StarCriterion>
    ): Result<Uri> {
        val blocks = buildList {
            headerBlock.lines().forEachIndexed { idx, line ->
                if (idx == 0) add(PdfBlock.Heading(line)) else add(PdfBlock.Subtle(line))
            }
            add(PdfBlock.Divider)
            add(PdfBlock.SectionTitle("STAR PERSONAL STATEMENT — $jobTitle"))
            criteria.forEach { star ->
                add(PdfBlock.Accent(star.criterion))
                add(PdfBlock.Body("Situation: ${star.situation}"))
                add(PdfBlock.Body("Task: ${star.task}"))
                add(PdfBlock.Body("Action: ${star.action}"))
                add(PdfBlock.Body("Result: ${star.result}"))
            }
        }
        return renderPdf(
            context = context,
            fileName = "ZapApply_STAR_${sanitizeFileName(jobTitle)}.pdf",
            blocks = blocks,
            compact = false,
            templateStyle = CvTemplateStyle.MODERN_TECH,
            maxPages = 3
        )
    }

    private fun renderPdf(
        context: Context,
        fileName: String,
        blocks: List<PdfBlock>,
        compact: Boolean,
        templateStyle: CvTemplateStyle,
        maxPages: Int
    ): Result<Uri> {
        val document = PdfDocument()
        return try {
            val contentWidth = (A4_WIDTH - MARGIN_X * 2).toInt()
            val bodySize = if (compact) 9.5f else 10.5f
            val spacingMult = if (compact) 1.15f else 1.3f

            val baseFamily = when (templateStyle) {
                CvTemplateStyle.EXECUTIVE -> Typeface.SERIF
                CvTemplateStyle.MODERN_TECH -> Typeface.SANS_SERIF
                CvTemplateStyle.MINIMALIST -> Typeface.SANS_SERIF
            }
            val accentColor = when (templateStyle) {
                CvTemplateStyle.EXECUTIVE -> Color.parseColor("#1E293B")
                CvTemplateStyle.MODERN_TECH -> Color.parseColor("#4F46E5")
                CvTemplateStyle.MINIMALIST -> Color.parseColor("#0F766E")
            }
            val dividerColor = when (templateStyle) {
                CvTemplateStyle.EXECUTIVE -> Color.parseColor("#334155")
                CvTemplateStyle.MODERN_TECH -> Color.parseColor("#C7D2FE")
                CvTemplateStyle.MINIMALIST -> Color.parseColor("#E2E8F0")
            }

            val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = if (templateStyle == CvTemplateStyle.EXECUTIVE) 20f else 18f
                typeface = Typeface.create(baseFamily, Typeface.BOLD)
            }
            val subtlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9.5f
                typeface = Typeface.create(baseFamily, Typeface.NORMAL)
            }
            val accentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
                typeface = Typeface.create(baseFamily, Typeface.BOLD)
            }
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
                typeface = Typeface.create(baseFamily, Typeface.BOLD)
            }
            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = if (compact) 10f else 11f
                typeface = Typeface.create(baseFamily, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = bodySize
                typeface = Typeface.create(baseFamily, Typeface.NORMAL)
            }
            val dividerPaint = Paint().apply {
                color = dividerColor
                strokeWidth = if (templateStyle == CvTemplateStyle.EXECUTIVE) 1.5f else 1f
            }
            val topBarPaint = Paint().apply {
                color = accentColor
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            if (templateStyle == CvTemplateStyle.MODERN_TECH) {
                canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 10f, topBarPaint)
            }
            var y = MARGIN_TOP

            fun ensureSpace(neededHeight: Float): Boolean {
                if (y + neededHeight <= A4_HEIGHT - MARGIN_BOTTOM) return true
                if (pageNumber >= maxPages) return false
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN_TOP
                return true
            }

            fun drawWrappedText(text: String, paint: TextPaint, extraGap: Float) {
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, paint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, spacingMult)
                    .build()
                if (!ensureSpace(layout.height.toFloat())) return
                canvas.save()
                canvas.translate(MARGIN_X, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + extraGap
            }

            for (block in blocks) {
                when (block) {
                    is PdfBlock.Heading -> drawWrappedText(block.text, headingPaint, 4f)
                    is PdfBlock.Subtle -> drawWrappedText(block.text, subtlePaint, 4f)
                    is PdfBlock.Accent -> drawWrappedText(block.text, accentPaint, 6f)
                    is PdfBlock.Divider -> {
                        if (ensureSpace(10f)) {
                            y += 4f
                            canvas.drawLine(MARGIN_X, y, A4_WIDTH - MARGIN_X, y, dividerPaint)
                            y += 10f
                        }
                    }
                    is PdfBlock.SectionTitle -> {
                        y += if (compact) 4f else 8f
                        drawWrappedText(block.text, sectionPaint, 3f)
                    }
                    is PdfBlock.RoleHeader -> {
                        y += if (compact) 2f else 5f
                        drawWrappedText(block.title, rolePaint, 1f)
                        if (block.meta.isNotBlank()) drawWrappedText(block.meta, subtlePaint, 3f)
                    }
                    is PdfBlock.Body -> drawWrappedText(block.text, bodyPaint, if (compact) 4f else 6f)
                    is PdfBlock.Bullet -> drawWrappedText("•  ${block.text}", bodyPaint, if (compact) 2f else 3f)
                }
            }

            document.finishPage(page)

            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { document.writeTo(it) }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { document.close() }
        }
    }

    fun launchPdfViewerOrShare(context: Context, uri: Uri): Boolean {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Tailored PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Open or Share A4 Vector PDF").apply {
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

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("""[^A-Za-z0-9_-]"""), "_").take(32).ifBlank { "Document" }

    private sealed interface PdfBlock {
        data class Heading(val text: String) : PdfBlock
        data class Subtle(val text: String) : PdfBlock
        data class Accent(val text: String) : PdfBlock
        data object Divider : PdfBlock
        data class SectionTitle(val text: String) : PdfBlock
        data class RoleHeader(val title: String, val meta: String) : PdfBlock
        data class Body(val text: String) : PdfBlock
        data class Bullet(val text: String) : PdfBlock
    }
}
