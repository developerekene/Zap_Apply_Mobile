package com.devekene.zapapply.data.builtin

import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.StarCriterion
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.util.ExperienceCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure Kotlin tailoring engine that analyzes job descriptions, computes ATS audits,
 * tailors resumes while strictly preserving verified employers/dates, drafts tone-specific
 * cover letters, generates grounded STAR statements, and prepares interview Q&A.
 */
object BuiltInTailorEngine {

    private data class ParsedJobDetails(
        val title: String,
        val company: String,
        val location: String,
        val keywords: List<String>,
        val criteriaLines: List<String>
    )

    private val impactVerbs = listOf(
        "Architected", "Engineered", "Delivered", "Spearheaded", "Optimized",
        "Led", "Built", "Designed", "Streamlined", "Scaled", "Implemented",
        "Accelerated", "Directed", "Transformed", "Executed", "Reduced",
        "Increased", "Launched", "Automated", "Managed", "Mentored", "Established",
        "Developed", "Improved", "Modernized", "Coordinated", "Orchestrated"
    )

    private val weakVerbUpgrades = mapOf(
        "worked on" to "Delivered",
        "helped with" to "Contributed to",
        "helped" to "Supported",
        "responsible for" to "Owned and delivered",
        "did" to "Executed",
        "made" to "Built",
        "used" to "Leveraged",
        "handled" to "Managed",
        "assisted in" to "Collaborated on",
        "assisted with" to "Collaborated on",
        "involved in" to "Drove",
        "tasked with" to "Executed"
    )

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "will", "have",
        "are", "our", "you", "who", "role", "team", "work", "working", "experience",
        "years", "skills", "ability", "strong", "using", "across", "within", "about",
        "looking", "join", "company", "position", "candidate", "ideal", "required",
        "preferred", "plus", "including", "such", "well", "into", "their", "they",
        "them", "more", "most", "high", "new", "all", "can", "also", "must", "should",
        "able", "good", "great", "excellent", "knowledge", "understanding", "ensure",
        "support", "help", "make", "take", "part", "full", "time", "hybrid", "remote",
        "onsite", "salary", "benefits", "apply", "location", "london", "uk", "usa",
        "job", "description", "responsibilities", "requirements", "qualifications",
        "what", "where", "when", "why", "how", "been", "being", "has", "had", "not",
        "but", "out", "over", "under", "through", "between", "based", "build", "building"
    )

    private val domainSkillCatalog = listOf(
        "Kotlin", "Java", "Jetpack Compose", "Android", "Android SDK", "Coroutines", "Flow",
        "Swift", "SwiftUI", "iOS", "Flutter", "Dart", "React Native", "React", "TypeScript",
        "JavaScript", "Next.js", "Vue.js", "Angular", "HTML5", "CSS3", "Tailwind CSS",
        "Node.js", "Express", "Python", "Django", "FastAPI", "Flask", "Go", "Golang", "Rust",
        "C#", ".NET", "Spring Boot", "Ruby on Rails", "PHP", "Laravel", "GraphQL", "REST APIs",
        "SQL", "PostgreSQL", "MySQL", "MongoDB", "Redis", "SQLite", "Room", "Elasticsearch",
        "AWS", "Azure", "GCP", "Google Cloud", "Docker", "Kubernetes", "Terraform", "CI/CD",
        "GitHub Actions", "Jenkins", "Git", "Linux", "Microservices", "Distributed Systems",
        "System Design", "Clean Architecture", "MVVM", "MVI", "Unit Testing", "TDD",
        "Machine Learning", "Deep Learning", "Data Science", "NLP", "PyTorch", "TensorFlow",
        "Pandas", "Spark", "Snowflake", "BigQuery", "Power BI", "Tableau", "Looker", "ETL",
        "Figma", "UI/UX Design", "Design Systems", "Prototyping", "Accessibility", "WCAG",
        "Product Management", "Product Strategy", "Roadmapping", "A/B Testing", "Analytics",
        "Agile", "Scrum", "Kanban", "Jira", "Confluence", "Stakeholder Management",
        "Project Management", "PRINCE2", "PMP", "Risk Management", "Budgeting", "Forecasting",
        "Financial Modeling", "Accounting", "Compliance", "Audit", "IFRS", "GAAP",
        "Salesforce", "HubSpot", "CRM", "B2B Sales", "Account Management", "Lead Generation",
        "Digital Marketing", "SEO", "SEM", "Content Strategy", "Performance Marketing",
        "Cybersecurity", "OWASP", "IAM", "SOC", "Penetration Testing", "DevSecOps",
        "QA Automation", "Selenium", "Cypress", "Playwright", "Appium", "Performance Testing",
        "Leadership", "Mentoring", "Cross-Functional Collaboration", "Strategic Planning",
        "Problem Solving", "Communication", "Data Analysis", "Process Optimization"
    )

    suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage> = withContext(Dispatchers.Default) {
        runCatching {
            val jdText = request.jobDetailsInput.trim()
            if (jdText.isBlank()) {
                throw IllegalArgumentException("Please paste a job description or role details first.")
            }

            onStageProgress(TailorStage.EXTRACTING_KEYWORDS)
            delay(85L)
            val parsedJob = parseJobDetails(jdText)

            onStageProgress(TailorStage.MATCHING_EXPERIENCE)
            delay(85L)
            val (matchedKeywords, missingKeywords) = computeKeywordOverlap(parsedJob.keywords, resume)

            onStageProgress(TailorStage.TAILORING_RESUME)
            delay(95L)
            val tailoredResume = buildTailoredResume(
                original = resume,
                job = parsedJob,
                verifiedExperience = verifiedExperience,
                matchedKeywords = matchedKeywords
            )
            val plainTextResume = formatPlainTextResume(tailoredResume, verifiedExperience)

            onStageProgress(TailorStage.DRAFTING_LETTERS)
            delay(95L)
            val coverLetter = draftCoverLetter(
                job = parsedJob,
                resume = tailoredResume,
                verifiedExperience = verifiedExperience,
                matchedKeywords = matchedKeywords,
                tone = request.tone
            )
            val starStatements = buildStarStatements(
                job = parsedJob,
                resume = tailoredResume,
                matchedKeywords = matchedKeywords
            )

            onStageProgress(TailorStage.AUDITING_SCORE)
            delay(80L)
            val audit = buildAtsAudit(
                tailoredResume = tailoredResume,
                matchedKeywords = matchedKeywords,
                missingKeywords = missingKeywords,
                verifiedExperience = verifiedExperience
            )
            val interviewQa = buildInterviewQaPrep(
                job = parsedJob,
                resume = tailoredResume,
                verifiedExperience = verifiedExperience,
                matchedKeywords = matchedKeywords,
                missingKeywords = missingKeywords,
                membershipTier = membershipTier
            )

            val candidateName = tailoredResume.contact.fullName.ifBlank { "Candidate" }
            val personalHeader = "$candidateName — ${parsedJob.title} Application (${parsedJob.company})"
            val verifiedStatement = buildVerifiedStatement(verifiedExperience, tailoredResume)

            TailoredPackage(
                jobTitle = parsedJob.title,
                companyName = parsedJob.company,
                jobLocation = parsedJob.location,
                verifiedExperienceStatement = verifiedStatement,
                tailoredResume = tailoredResume,
                tailoredResumePlainText = plainTextResume,
                coverLetter = coverLetter,
                coverLetterTone = request.tone,
                starStatements = starStatements,
                personalStatementHeader = personalHeader,
                atsAudit = audit,
                interviewQaPrep = interviewQa,
                generatedAt = ExperienceCalculator.todayIsoDate()
            )
        }
    }

    suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val jdText = request.jobDetailsInput.trim()
            if (jdText.isBlank()) {
                throw IllegalArgumentException("Job details are required to regenerate the cover letter.")
            }
            delay(140L)
            val parsedJob = parseJobDetails(jdText)
            val (matchedKeywords, _) = computeKeywordOverlap(parsedJob.keywords, resume)
            draftCoverLetter(
                job = parsedJob,
                resume = resume,
                verifiedExperience = verifiedExperience,
                matchedKeywords = matchedKeywords,
                tone = tone
            )
        }
    }

    private fun parseJobDetails(jdText: String): ParsedJobDetails {
        val lines = jdText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val title = extractJobTitle(jdText, lines)
        val company = extractCompanyName(jdText, lines)
        val location = extractJobLocation(jdText, lines)
        val keywords = extractKeywords(jdText)
        val criteria = extractCriteriaLines(lines, title, keywords)

        return ParsedJobDetails(
            title = title,
            company = company,
            location = location,
            keywords = keywords,
            criteriaLines = criteria
        )
    }

    private fun extractJobTitle(jdText: String, lines: List<String>): String {
        val explicitRegex = Regex(
            """(?im)^(?:job\s+title|role|position|title)\s*[:\-]\s*(.+)$"""
        )
        explicitRegex.find(jdText)?.groupValues?.get(1)?.trim()?.takeIf { it.length in 3..80 }?.let {
            return cleanTitleLine(it)
        }

        // First non-URL line often has "Senior Android Engineer at Monzo" or "Product Manager - Stripe"
        val firstCandidate = lines.firstOrNull { !it.startsWith("http", ignoreCase = true) }
        if (firstCandidate != null) {
            val splitAt = firstCandidate.split(Regex("""\s+(?:at|@|\||—|–|-)\s+""", RegexOption.IGNORE_CASE))
            if (splitAt.isNotEmpty() && splitAt[0].length in 3..70) {
                return cleanTitleLine(splitAt[0])
            }
            if (firstCandidate.length in 3..70) {
                return cleanTitleLine(firstCandidate)
            }
        }
        return "Target Specialist Role"
    }

    private fun cleanTitleLine(raw: String): String {
        return raw.replace(Regex("""^(?:hiring|seeking|looking for)\s+(?:a|an)?\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(72)
            .ifBlank { "Target Specialist Role" }
    }

    private fun extractCompanyName(jdText: String, lines: List<String>): String {
        val explicitRegex = Regex(
            """(?im)^(?:company|employer|organisation|organization|client)\s*[:\-]\s*(.+)$"""
        )
        explicitRegex.find(jdText)?.groupValues?.get(1)?.trim()?.takeIf { it.length in 2..65 }?.let {
            return it.substringBefore("|").substringBefore("—").trim()
        }

        val firstLine = lines.firstOrNull { !it.startsWith("http", ignoreCase = true) }.orEmpty()
        Regex("""(?i)\b(?:at|@)\s+([A-Z][A-Za-z0-9&.\- ]{1,45})""").find(firstLine)?.let { match ->
            val candidate = match.groupValues[1].substringBefore(",").substringBefore("(").substringBefore("|").trim()
            if (candidate.length in 2..45) return candidate
        }

        val secondLine = lines.getOrNull(1).orEmpty()
        if (secondLine.length in 2..45 && !secondLine.contains(":") && !secondLine.startsWith("http")) {
            val cleaned = secondLine.substringBefore("|").substringBefore("•").substringBefore("-").trim()
            if (cleaned.split(" ").size <= 5 && cleaned.firstOrNull()?.isUpperCase() == true) {
                return cleaned
            }
        }

        Regex("""(?i)\b(?:join|about)\s+([A-Z][A-Za-z0-9&.\-]{2,30}(?:\s+[A-Z][A-Za-z0-9&.\-]{1,20})?)""").find(jdText)?.let {
            val candidate = it.groupValues[1].trim()
            if (!candidate.equals("Our Team", true) && !candidate.equals("The Role", true)) {
                return candidate
            }
        }

        return "Hiring Organization"
    }

    private fun extractJobLocation(jdText: String, lines: List<String>): String {
        Regex("""(?im)^(?:location|based in|office)\s*[:\-]\s*(.+)$""").find(jdText)?.let {
            val loc = it.groupValues[1].trim()
            if (loc.length in 2..65) return loc
        }

        val knownPlaces = listOf(
            "London, UK", "Manchester, UK", "Bristol, UK", "Edinburgh, UK", "Birmingham, UK",
            "Remote (UK)", "Remote (Europe)", "Remote (US)", "Remote",
            "New York", "San Francisco", "Berlin", "Amsterdam", "Dublin", "Toronto", "Sydney"
        )
        for (place in knownPlaces) {
            if (jdText.contains(place, ignoreCase = true)) {
                return place
            }
        }
        val firstThree = lines.take(3).joinToString(" ")
        if (firstThree.contains("hybrid", ignoreCase = true)) return "Hybrid"
        if (firstThree.contains("remote", ignoreCase = true)) return "Remote"
        return "Hybrid / Flexible"
    }

    private fun extractKeywords(jdText: String): List<String> {
        val found = LinkedHashSet<String>()
        val lower = jdText.lowercase(Locale.US)

        for (skill in domainSkillCatalog) {
            val escaped = Regex.escape(skill.lowercase(Locale.US))
            val pattern = if (skill.any { !it.isLetterOrDigit() }) {
                Regex("""(?<![a-z0-9])$escaped(?![a-z0-9])""")
            } else {
                Regex("""\b$escaped\b""")
            }
            if (pattern.containsMatchIn(lower)) {
                found.add(skill)
            }
        }

        // Also capture frequent significant domain terms from the JD so non-tech roles work equally well
        val wordCounts = mutableMapOf<String, Int>()
        val tokens = Regex("""[A-Za-z][A-Za-z0-9+#/-]{2,24}""").findAll(jdText)
            .map { it.value.trim('/', '-', '.') }
            .filter { it.length >= 3 }
        for (token in tokens) {
            val lc = token.lowercase(Locale.US)
            if (lc in stopWords || lc.all { it.isDigit() }) continue
            val normalized = if (token.any { it.isUpperCase() } && token.length <= 6) {
                token
            } else {
                lc.replaceFirstChar { it.titlecase(Locale.US) }
            }
            wordCounts[normalized] = (wordCounts[normalized] ?: 0) + 1
        }

        val rankedFrequent = wordCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })
            .map { it.key }

        for (term in rankedFrequent) {
            if (found.size >= 16) break
            if (found.none { it.equals(term, ignoreCase = true) }) {
                found.add(term)
            }
        }

        if (found.isEmpty()) {
            found.addAll(listOf("Leadership", "Delivery", "Problem Solving", "Stakeholder Management", "Execution"))
        }
        return found.take(16)
    }

    private fun extractCriteriaLines(
        lines: List<String>,
        title: String,
        keywords: List<String>
    ): List<String> {
        val bullets = lines.filter { line ->
            (line.startsWith("-") || line.startsWith("•") || line.startsWith("*") || Regex("""^\d+[.)]\s+""").containsMatchIn(line)) &&
                line.length in 22..180
        }.map { line ->
            line.replace(Regex("""^[-•*\d.)]+\s*"""), "").trim()
        }.distinct()

        if (bullets.size >= 3) {
            return bullets.take(3)
        }

        val fallback = mutableListOf<String>()
        fallback.addAll(bullets)
        val topSkills = keywords.take(6)
        if (fallback.size < 3) {
            fallback.add("Core Delivery & Technical Execution (${topSkills.take(3).joinToString(", ").ifBlank { title }})")
        }
        if (fallback.size < 3) {
            fallback.add("Cross-Functional Collaboration & Stakeholder Alignment")
        }
        if (fallback.size < 3) {
            fallback.add("Measurable Impact, Reliability & Continuous Improvement")
        }
        return fallback.take(3)
    }

    private fun computeKeywordOverlap(
        jdKeywords: List<String>,
        resume: ResumeData
    ): Pair<List<String>, List<String>> {
        val resumeCorpus = buildString {
            appendLine(resume.summary)
            appendLine(resume.strengths.joinToString(" "))
            appendLine(resume.skills.allSkills.joinToString(" "))
            resume.experience.forEach { exp ->
                appendLine("${exp.role} ${exp.company} ${exp.achievements.joinToString(" ")}")
            }
            resume.projects.forEach { proj ->
                appendLine("${proj.name} ${proj.description} ${proj.technologies.joinToString(" ")}")
            }
            resume.education.forEach { edu ->
                appendLine("${edu.degree} ${edu.fieldOfStudy} ${edu.institution}")
            }
        }.lowercase(Locale.US)

        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()

        for (kw in jdKeywords) {
            val lc = kw.lowercase(Locale.US)
            val isMatch = resumeCorpus.contains(lc) ||
                resume.skills.allSkills.any { it.equals(kw, ignoreCase = true) || it.contains(kw, ignoreCase = true) }
            if (isMatch) {
                matched.add(kw)
            } else {
                missing.add(kw)
            }
        }
        return matched.distinct() to missing.distinct()
    }

    private fun buildTailoredResume(
        original: ResumeData,
        job: ParsedJobDetails,
        verifiedExperience: VerifiedExperience,
        matchedKeywords: List<String>
    ): ResumeData {
        val expLabel = if (verifiedExperience.totalMonths > 0) {
            verifiedExperience.formattedLabel
        } else {
            "proven hands-on"
        }

        val topSkills = (matchedKeywords + original.skills.allSkills).distinct().take(5)
        val primaryRole = original.experience.firstOrNull()?.role?.ifBlank { job.title } ?: job.title
        val tailoredSummary = buildString {
            append("Results-driven $primaryRole with $expLabel of verified professional experience ")
            append("aligned with ${job.title} at ${job.company}. ")
            if (topSkills.isNotEmpty()) {
                append("Proven track record delivering high-impact outcomes across ${topSkills.joinToString(", ")}. ")
            }
            if (original.summary.isNotBlank()) {
                val baseSentence = original.summary.trim().split(Regex("""(?<=[.!?])\s+"""))
                    .firstOrNull { it.length > 25 }
                    ?.trim()
                if (!baseSentence.isNullOrBlank() && !baseSentence.contains(job.company, ignoreCase = true)) {
                    append(baseSentence)
                }
            }
        }.trim()

        // Strictly preserve employers, titles, and dates while upgrading achievement phrasing
        val tailoredExperience = original.experience.map { exp ->
            val upgradedAchievements = exp.achievements.mapIndexed { idx, rawBullet ->
                upgradeAchievementBullet(rawBullet, matchedKeywords, idx)
            }.ifEmpty {
                listOf(
                    "Delivered key initiatives as ${exp.role} at ${exp.company}, maintaining high quality and stakeholder alignment."
                )
            }
            exp.copy(achievements = upgradedAchievements)
        }

        // Prioritize matched skills at the front of technical & tool lists without fabricating unowned skills
        val matchedSetLower = matchedKeywords.map { it.lowercase(Locale.US) }.toSet()
        val orderedTech = original.skills.technical.sortedByDescending { it.lowercase(Locale.US) in matchedSetLower }
        val orderedTools = original.skills.toolsAndFrameworks.sortedByDescending { it.lowercase(Locale.US) in matchedSetLower }
        val orderedSoft = original.skills.soft.sortedByDescending { it.lowercase(Locale.US) in matchedSetLower }

        val tailoredStrengths = buildList {
            if (matchedKeywords.isNotEmpty()) {
                add("Role Alignment: ${matchedKeywords.take(3).joinToString(" • ")}")
            }
            addAll(original.strengths)
        }.distinct().take(4)

        return original.copy(
            summary = tailoredSummary,
            strengths = tailoredStrengths,
            experience = tailoredExperience,
            skills = SkillsProfile(
                technical = orderedTech,
                soft = orderedSoft,
                toolsAndFrameworks = orderedTools,
                certifications = original.skills.certifications
            )
        )
    }

    private fun upgradeAchievementBullet(
        rawBullet: String,
        matchedKeywords: List<String>,
        index: Int
    ): String {
        var cleaned = rawBullet.trim().replace(Regex("""^[-•*]\s*"""), "")
        if (cleaned.isEmpty()) return cleaned

        val lower = cleaned.lowercase(Locale.US)
        for ((weak, strong) in weakVerbUpgrades) {
            if (lower.startsWith("$weak ")) {
                cleaned = strong + cleaned.substring(weak.length)
                break
            }
        }

        val startsWithImpactVerb = impactVerbs.any { cleaned.startsWith(it, ignoreCase = true) }
        if (!startsWithImpactVerb) {
            val firstWord = cleaned.substringBefore(" ")
            if (firstWord.endsWith("ing", ignoreCase = true) || firstWord.length <= 2) {
                val chosenVerb = impactVerbs[index % impactVerbs.size]
                cleaned = "$chosenVerb ${cleaned.replaceFirstChar { it.lowercase(Locale.US) }}"
            } else {
                cleaned = cleaned.replaceFirstChar { it.titlecase(Locale.US) }
            }
        }

        if (!cleaned.endsWith(".") && !cleaned.endsWith("!")) {
            cleaned += "."
        }
        return cleaned
    }

    private fun formatPlainTextResume(
        resume: ResumeData,
        verifiedExperience: VerifiedExperience
    ): String = buildString {
        appendLine(resume.contact.formattedHeaderBlock())
        appendLine()
        appendLine("PROFESSIONAL SUMMARY")
        appendLine(resume.summary)
        if (verifiedExperience.totalMonths > 0) {
            appendLine("Verified Experience: ${verifiedExperience.formattedLabel}")
        }
        appendLine()

        if (resume.skills.allSkills.isNotEmpty()) {
            appendLine("CORE SKILLS & COMPETENCIES")
            if (resume.skills.technical.isNotEmpty()) {
                appendLine("Technical: ${resume.skills.technical.joinToString(", ")}")
            }
            if (resume.skills.toolsAndFrameworks.isNotEmpty()) {
                appendLine("Tools & Platforms: ${resume.skills.toolsAndFrameworks.joinToString(", ")}")
            }
            if (resume.skills.soft.isNotEmpty()) {
                appendLine("Leadership & Core: ${resume.skills.soft.joinToString(", ")}")
            }
            if (resume.skills.certifications.isNotEmpty()) {
                appendLine("Certifications: ${resume.skills.certifications.joinToString(", ")}")
            }
            appendLine()
        }

        if (resume.experience.isNotEmpty()) {
            appendLine("PROFESSIONAL EXPERIENCE")
            resume.experience.forEach { exp ->
                val endLabel = if (exp.current) "Present" else exp.endDate.ifBlank { "Present" }
                val dates = listOf(exp.startDate, endLabel).filter { it.isNotBlank() }.joinToString(" - ")
                appendLine("${exp.role} | ${exp.company}${if (exp.location.isNotBlank()) " (${exp.location})" else ""}")
                if (dates.isNotBlank()) appendLine(dates)
                exp.achievements.forEach { bullet ->
                    appendLine("• $bullet")
                }
                appendLine()
            }
        }

        if (resume.education.isNotEmpty()) {
            appendLine("EDUCATION")
            resume.education.forEach { edu ->
                val title = listOf(edu.degree, edu.fieldOfStudy).filter { it.isNotBlank() }.joinToString(" in ")
                val dates = listOf(edu.startDate, edu.endDate).filter { it.isNotBlank() }.joinToString(" - ")
                appendLine("$title — ${edu.institution}${if (dates.isNotBlank()) " ($dates)" else ""}")
            }
            appendLine()
        }

        if (resume.projects.isNotEmpty()) {
            appendLine("SELECTED PROJECTS")
            resume.projects.forEach { proj ->
                appendLine("${proj.name}: ${proj.description}")
            }
        }
    }.trim()

    private fun draftCoverLetter(
        job: ParsedJobDetails,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        matchedKeywords: List<String>,
        tone: CoverLetterTone
    ): String {
        val candidateName = resume.contact.fullName.ifBlank { "Candidate" }
        val header = resume.contact.formattedHeaderBlock()
        val today = ExperienceCalculator.todayIsoDate()
        val expLabel = if (verifiedExperience.totalMonths > 0) {
            verifiedExperience.formattedLabel
        } else {
            "extensive hands-on"
        }
        val latestRole = resume.experience.firstOrNull()
        val topMatched = (matchedKeywords + resume.skills.allSkills).distinct().take(4)
        val skillsPhrase = if (topMatched.isNotEmpty()) {
            topMatched.joinToString(", ")
        } else {
            "delivery excellence, cross-functional execution, and problem solving"
        }
        val highlightAchievement = latestRole?.achievements?.firstOrNull()
            ?: resume.experience.flatMap { it.achievements }.firstOrNull()
            ?: "consistently delivered high-priority initiatives on schedule while raising quality benchmarks."

        return when (tone) {
            CoverLetterTone.PROFESSIONAL -> buildString {
                appendLine(header)
                appendLine()
                appendLine(today)
                appendLine("Hiring Team, ${job.company}")
                appendLine("Re: Application for ${job.title}")
                appendLine()
                appendLine("Dear Hiring Manager,")
                appendLine()
                appendLine(
                    "I am writing to express my strong interest in the ${job.title} opportunity at ${job.company}. " +
                        "With $expLabel of verified professional experience and deep expertise across $skillsPhrase, " +
                        "I am well positioned to contribute immediately to your team's objectives."
                )
                appendLine()
                if (latestRole != null) {
                    appendLine(
                        "Most recently as ${latestRole.role} at ${latestRole.company}, I focused on delivering reliable, " +
                            "high-impact outcomes. Notably, I ${highlightAchievement.replaceFirstChar { it.lowercase(Locale.US) }}"
                    )
                    appendLine()
                }
                appendLine(
                    "What excites me most about ${job.company} is the opportunity to bring structured execution, " +
                        "collaborative leadership, and continuous improvement to the ${job.title} role. " +
                        "I would welcome the opportunity to discuss how my verified background aligns with your priorities."
                )
                appendLine()
                appendLine("Thank you for your time and consideration.")
                appendLine()
                appendLine("Sincerely,")
                append(candidateName)
            }

            CoverLetterTone.IMPACT -> buildString {
                appendLine(header)
                appendLine()
                appendLine(today)
                appendLine("Hiring Team, ${job.company}")
                appendLine("Subject: ${job.title} — Driving Measurable Results at ${job.company}")
                appendLine()
                appendLine("Dear Hiring Team,")
                appendLine()
                appendLine(
                    "Over the past $expLabel, I have specialized in turning complex challenges into measurable performance gains. " +
                        "I am eager to bring that results-first mindset to ${job.company} as your next ${job.title}."
                )
                appendLine()
                appendLine("Key highlights directly aligned with your requirements:")
                val topBullets = resume.experience.flatMap { it.achievements }.take(3)
                if (topBullets.isNotEmpty()) {
                    topBullets.forEach { bullet ->
                        appendLine("• $bullet")
                    }
                } else {
                    appendLine("• Proven capability across $skillsPhrase with a strong track record of delivery.")
                }
                appendLine()
                appendLine(
                    "By combining hands-on depth in $skillsPhrase with disciplined stakeholder alignment, " +
                        "I can accelerate delivery from day one at ${job.company}. I look forward to exploring how my experience can help your team exceed its targets."
                )
                appendLine()
                appendLine("Best regards,")
                append(candidateName)
            }

            CoverLetterTone.CONCISE -> buildString {
                appendLine(header)
                appendLine()
                appendLine("Hiring Team, ${job.company} | Re: ${job.title}")
                appendLine()
                appendLine("Hello ${job.company} Hiring Team,")
                appendLine()
                appendLine(
                    "I am applying for the ${job.title} role. I bring $expLabel of verified experience " +
                        "and practical mastery of $skillsPhrase."
                )
                appendLine()
                appendLine(
                    "Recent highlight${if (latestRole != null) " (${latestRole.role} at ${latestRole.company})" else ""}: $highlightAchievement"
                )
                appendLine()
                appendLine(
                    "I appreciate your time and would be glad to share how I can add immediate value to ${job.company}."
                )
                appendLine()
                appendLine("Kind regards,")
                append(candidateName)
            }
        }
    }

    private fun buildStarStatements(
        job: ParsedJobDetails,
        resume: ResumeData,
        matchedKeywords: List<String>
    ): List<StarCriterion> {
        val criteria = job.criteriaLines.take(3)
        val experiences = resume.experience
        val topSkillPool = (matchedKeywords + resume.skills.allSkills).distinct()

        return criteria.mapIndexed { idx, criterion ->
            val exp: ExperienceItem? = experiences.getOrNull(idx % experiences.size.coerceAtLeast(1))
            val achievement = exp?.achievements?.getOrNull(idx % exp.achievements.size.coerceAtLeast(1))
                ?: exp?.achievements?.firstOrNull()
            val skillFocus = topSkillPool.drop(idx * 2).take(2).joinToString(" and ").ifBlank { "core technical and analytical skills" }

            val situation = if (exp != null) {
                "While serving as ${exp.role} at ${exp.company} (${exp.startDate.ifBlank { "recent tenure" }}–${if (exp.current) "Present" else exp.endDate.ifBlank { "completion" }}), our team faced high-stakes delivery demands directly related to $criterion."
            } else {
                "During a key delivery cycle requiring strong execution in $skillFocus, our team needed a structured approach to address $criterion."
            }

            val task = "My responsibility was to design and execute a dependable solution aligned with business KPIs, quality standards, and cross-functional deadlines."

            val action = if (!achievement.isNullOrBlank()) {
                "Applying $skillFocus, I took ownership end-to-end: $achievement I coordinated closely with stakeholders, documented trade-offs, and embedded repeatable quality checks."
            } else {
                "I broke the objective into measurable milestones, leveraged $skillFocus, collaborated closely across stakeholders, and validated outcomes through structured reviews."
            }

            val result = if (!achievement.isNullOrBlank() && Regex("""\d+%|\d+[kKmM+]|\d+x""").containsMatchIn(achievement)) {
                "Delivered measurable business impact ($achievement) while strengthening team velocity and readiness for roles like ${job.title} at ${job.company}."
            } else {
                "Delivered the initiative on schedule with measurable improvements in reliability, quality, and stakeholder confidence—directly preparing me for ${job.title} at ${job.company}."
            }

            StarCriterion(
                id = "star_${idx + 1}",
                criterion = criterion,
                situation = situation,
                task = task,
                action = action,
                result = result
            )
        }
    }

    private fun buildAtsAudit(
        tailoredResume: ResumeData,
        matchedKeywords: List<String>,
        missingKeywords: List<String>,
        verifiedExperience: VerifiedExperience
    ): AtsAuditReport {
        val totalKeywords = (matchedKeywords.size + missingKeywords.size).coerceAtLeast(1)
        val keywordRatio = matchedKeywords.size.toDouble() / totalKeywords.toDouble()
        val keywordDensityPercent = (keywordRatio * 100.0 * 10.0).roundToInt() / 10.0

        val hasContact = tailoredResume.contact.fullName.isNotBlank() && tailoredResume.contact.email.isNotBlank()
        val hasExperience = tailoredResume.experience.isNotEmpty()
        val hasSummary = tailoredResume.summary.length >= 60
        val hasSkills = tailoredResume.skills.allSkills.size >= 4
        val allBullets = tailoredResume.experience.flatMap { it.achievements }
        val quantifiedCount = allBullets.count { Regex("""\d+%|\d+\+|\$\d+|£\d+|\d+x|\d+[kKmM]""").containsMatchIn(it) }
        val actionVerbCount = allBullets.count { bullet ->
            impactVerbs.any { verb -> bullet.startsWith(verb, ignoreCase = true) }
        }

        val formattingScore = listOf(
            if (hasContact) 25 else 10,
            if (hasSummary) 25 else 10,
            if (hasExperience) 25 else 10,
            if (hasSkills) 25 else 10
        ).sum()

        val impactScore = if (allBullets.isEmpty()) {
            65
        } else {
            val verbPct = (actionVerbCount.toDouble() / allBullets.size) * 60.0
            val metricPct = (quantifiedCount.toDouble() / allBullets.size).coerceAtMost(0.7) / 0.7 * 40.0
            (verbPct + metricPct).roundToInt().coerceIn(58, 98)
        }

        val overallScore = (
            keywordDensityPercent * 0.50 +
                formattingScore * 0.25 +
                impactScore * 0.25
            ).roundToInt().coerceIn(48, 97)

        val checklist = listOf(
            ComplianceCheckItem(
                title = "Single-Column ATS Parsing Structure",
                passed = true,
                detail = "Clean text hierarchy with standard section headings and no table/graphic traps."
            ),
            ComplianceCheckItem(
                title = "Contact Header Completeness",
                passed = hasContact,
                detail = if (hasContact) "Full name and email address detected in standard header block."
                else "Add your full name and email address in Master Profile."
            ),
            ComplianceCheckItem(
                title = "Chronological Date Verification",
                passed = verifiedExperience.totalMonths > 0,
                detail = if (verifiedExperience.totalMonths > 0) "Verified total experience: ${verifiedExperience.formattedLabel} with intact employer dates."
                else "Add start/end dates to your work experience entries for automated timeline verification."
            ),
            ComplianceCheckItem(
                title = "Quantified Impact & Action Verbs",
                passed = quantifiedCount > 0 || impactScore >= 75,
                detail = "$actionVerbCount/${allBullets.size.coerceAtLeast(1)} bullets lead with strong action verbs; $quantifiedCount include metrics."
            ),
            ComplianceCheckItem(
                title = "Role Keyword Coverage",
                passed = keywordDensityPercent >= 55.0,
                detail = "Matched ${matchedKeywords.size} of $totalKeywords target job keywords (${keywordDensityPercent}%)."
            )
        )

        val recommendations = buildList {
            if (missingKeywords.isNotEmpty()) {
                add("Add verified experience with ${missingKeywords.take(3).joinToString(", ")} to your skills or bullet points if applicable.")
            }
            if (quantifiedCount < 2) {
                add("Include 1–2 additional quantified outcomes (%, revenue, latency, team size, or time saved) across your recent roles.")
            }
            if (!hasContact) {
                add("Complete your full name, email, and LinkedIn URL in your Master Profile header.")
            }
            if (isEmpty()) {
                add("Strong ATS alignment achieved—review your tailored cover letter and STAR examples before submitting.")
            }
        }

        return AtsAuditReport(
            overallScore = overallScore,
            formattingIntegrityScore = formattingScore,
            impactVerbsScore = impactScore,
            keywordDensityPercent = keywordDensityPercent,
            matchedKeywords = matchedKeywords,
            missingKeywords = missingKeywords,
            complianceChecklist = checklist,
            recommendations = recommendations
        )
    }

    private fun buildInterviewQaPrep(
        job: ParsedJobDetails,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        matchedKeywords: List<String>,
        missingKeywords: List<String>,
        membershipTier: MembershipTier
    ): List<String> {
        val topSkill = matchedKeywords.firstOrNull() ?: resume.skills.allSkills.firstOrNull() ?: job.title
        val recentRole = resume.experience.firstOrNull()
        val expLabel = verifiedExperience.formattedLabel.ifBlank { "your career" }

        val items = mutableListOf(
            "Q1: Walk me through how your $expLabel of experience prepares you for ${job.title} at ${job.company}.\n" +
                "Model Focus: Anchor your opening in your recent role${if (recentRole != null) " (${recentRole.role} at ${recentRole.company})" else ""}, connect 2 quantified wins directly to ${matchedKeywords.take(3).joinToString(", ").ifBlank { topSkill }}, and close with why ${job.company}'s mission resonates with you.",
            "Q2: Describe a complex challenge involving $topSkill and how you drove it to resolution.\n" +
                "Model Focus: Use STAR—quantify the initial bottleneck, detail the architectural or operational trade-offs you evaluated, explain how you aligned stakeholders, and finish with the concrete metric gained.",
            "Q3: How do you approach areas where you want to ramp up quickly${if (missingKeywords.isNotEmpty()) " (such as ${missingKeywords.first()})" else ""}?\n" +
                "Model Focus: Highlight transferable foundations from ${matchedKeywords.take(2).joinToString(" & ").ifBlank { "your core toolkit" }}, share a past example of fast upskilling, and outline a structured 30-60-90 day plan."
        )

        if (membershipTier == MembershipTier.PLATINUM) {
            items.add(
                "Q4 (VIP Deep-Dive): How do you balance delivery speed with long-term quality and reliability in ${job.title}?\n" +
                    "Model Focus: Reference automated quality gates, clear observability/KPIs, and transparent stakeholder trade-offs from your verified achievements."
            )
            items.add(
                "Q5 (VIP Strategic): What questions will you ask the ${job.company} hiring panel?\n" +
                    "Suggested Questions: (1) What defines a standout first 90 days in this ${job.title} role? (2) What is the team's highest-priority technical or strategic bottleneck this quarter?"
            )
        }
        return items
    }

    private fun buildVerifiedStatement(
        verifiedExperience: VerifiedExperience,
        resume: ResumeData
    ): String {
        val rolesCount = resume.experience.size
        return if (verifiedExperience.totalMonths > 0) {
            "Verified ${verifiedExperience.formattedLabel} across $rolesCount ${if (rolesCount == 1) "role" else "roles"} — employers & dates preserved."
        } else {
            "Master Profile tailored with verified skills and structure intact."
        }
    }
}
