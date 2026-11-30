package com.devekene.zapapply.data.ai

import com.devekene.zapapply.domain.model.AtsAuditReport
import com.devekene.zapapply.domain.model.ComplianceCheckItem
import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.RecruitmentAgency
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import com.devekene.zapapply.domain.model.StarCriterion
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.model.TailoredPackage
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
import com.devekene.zapapply.domain.util.ExperienceCalculator
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Extracts real details from raw CV text where present and returns clearly labeled
 * sample AI tailoring, STAR statements, ATS audits, and job results.
 */
class PlaceholderAiRepository : AiRepository {

    override val isDemoMode: Boolean = true

    override suspend fun parseResume(
        rawText: String,
        fileName: String?,
        mimeType: String?
    ): Result<ResumeData> {
        delay(550)
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            // Binary/image upload without readable text in demo mode -> return clearly labeled sample CV
            return Result.success(
                sampleResumeData(
                    nameHint = fileName?.substringBeforeLast('.')?.replace('_', ' ')?.replace('-', ' ')
                        ?: "Alex Morgan (Sample Profile)"
                )
            )
        }

        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""").find(trimmed)?.value.orEmpty()
        val phone = Regex("""(\+?\d[\d\s()-]{7,18}\d)""").find(trimmed)?.value?.trim().orEmpty()
        val linkedin = Regex("""(https?://)?(www\.)?linkedin\.com/in/[A-Za-z0-9_-]+""").find(trimmed)?.value.orEmpty()
        val github = Regex("""(https?://)?(www\.)?github\.com/[A-Za-z0-9_-]+""").find(trimmed)?.value.orEmpty()

        val firstLineName = lines.firstOrNull { line ->
            !line.contains("@") && !line.contains("http") && line.length in 3..48
        } ?: "Alex Morgan"

        val knownSkillCatalog = listOf(
            "Kotlin", "Jetpack Compose", "Android", "TypeScript", "React", "Node.js", "Python",
            "SQL", "PostgreSQL", "AWS", "Docker", "Kubernetes", "GraphQL", "REST API",
            "Firebase", "CI/CD", "Git", "Agile", "Scrum", "Product Strategy", "System Design",
            "Java", "Swift", "Terraform", "Microservices", "Data Analysis", "Figma"
        )
        val detectedSkills = knownSkillCatalog.filter { skill ->
            trimmed.contains(skill, ignoreCase = true)
        }

        val detectedExperiences = extractExperiencesFromText(lines)
        val finalExperiences = detectedExperiences.ifEmpty { sampleResumeData(firstLineName).experience }

        val summaryLine = lines.firstOrNull { it.length > 75 && !it.contains("@") }
            ?: "Results-oriented specialist with hands-on delivery across modern software engineering, scalable architecture, and cross-functional stakeholder leadership."

        return Result.success(
            ResumeData(
                contact = ContactInfo(
                    fullName = firstLineName,
                    email = email.ifBlank { "candidate@example.com" },
                    phone = phone.ifBlank { "+44 7700 900123" },
                    location = detectLocation(trimmed).ifBlank { "London, UK" },
                    country = "United Kingdom",
                    linkedin = linkedin,
                    github = github
                ),
                summary = summaryLine,
                strengths = listOf(
                    "Cross-functional technical leadership & stakeholder alignment",
                    "High-reliability delivery with measurable business impact",
                    "ATS-ready execution across end-to-end product lifecycles"
                ),
                experience = finalExperiences,
                skills = SkillsProfile(
                    technical = detectedSkills.ifEmpty { listOf("Kotlin", "TypeScript", "REST API", "SQL", "System Design") },
                    soft = listOf("Stakeholder Management", "Technical Mentorship", "Agile Delivery"),
                    toolsAndFrameworks = listOf("Android Studio", "Git", "CI/CD", "Docker"),
                    certifications = listOf("AWS Certified Cloud Practitioner (Sample)")
                ),
                education = listOf(
                    EducationItem(
                        id = "edu_1",
                        institution = "University of Manchester",
                        degree = "BSc (Hons)",
                        fieldOfStudy = "Computer Science",
                        startDate = "2016-09",
                        endDate = "2019-06",
                        grade = "First Class"
                    )
                ),
                projects = listOf(
                    ProjectItem(
                        id = "proj_1",
                        name = "Automated Workflow Engine",
                        description = "Built modular automation pipelines reducing manual triage time by 42%.",
                        technologies = detectedSkills.take(4).ifEmpty { listOf("Kotlin", "SQL", "Docker") }
                    )
                )
            )
        )
    }

    override suspend fun tailorApplication(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        membershipTier: MembershipTier,
        onStageProgress: suspend (TailorStage) -> Unit
    ): Result<TailoredPackage> {
        onStageProgress(TailorStage.EXTRACTING_KEYWORDS)
        delay(360)
        val jdKeywords = extractKeywordsFromJobDescription(request.jobDescription, request.jobTitle)

        onStageProgress(TailorStage.MATCHING_EXPERIENCE)
        delay(360)
        val expLabel = verifiedExperience.formattedLabel
        val candidateSkills = resume.skills.allSkills
        val matched = jdKeywords.filter { kw ->
            candidateSkills.any { it.equals(kw, ignoreCase = true) } ||
                resume.summary.contains(kw, ignoreCase = true) ||
                resume.experience.any { exp ->
                    exp.role.contains(kw, ignoreCase = true) ||
                        exp.achievements.any { it.contains(kw, ignoreCase = true) }
                }
        }.distinct()
        val missing = jdKeywords.filterNot { m -> matched.any { it.equals(m, ignoreCase = true) } }.distinct()

        onStageProgress(TailorStage.TAILORING_RESUME)
        delay(420)
        // Strict accuracy: retain ALL roles and dates, state exact verified experience duration.
        val tailoredSummary = buildTailoredSummary(request, resume, expLabel, matched)
        val tailoredExperiences = resume.experience.mapIndexed { idx, exp ->
            val enrichedBullets = if (idx == 0 && matched.isNotEmpty()) {
                exp.achievements + "Applied ${matched.take(3).joinToString(", ")} practices aligned with ${request.jobTitle} requirements (Sample AI tailoring)."
            } else {
                exp.achievements
            }
            exp.copy(achievements = enrichedBullets)
        }
        val tailoredResume = resume.copy(
            summary = tailoredSummary,
            experience = tailoredExperiences
        )

        onStageProgress(TailorStage.DRAFTING_LETTERS)
        delay(420)
        val coverLetter = buildCoverLetter(request, resume, expLabel, matched, request.tone)
        val starStatements = buildStarStatements(request, resume, expLabel, matched)

        onStageProgress(TailorStage.AUDITING_SCORE)
        delay(340)
        val audit = buildAtsAudit(tailoredResume, request.jobDescription, matched, missing)

        val interviewPrep = if (membershipTier == MembershipTier.PLATINUM) {
            listOf(
                "Q: Walk me through how your $expLabel of experience prepares you for ${request.jobTitle}.\nA: Highlight your verified timeline across ${resume.experience.joinToString { it.company }} with quantified delivery metrics.",
                "Q: Describe a high-stakes technical trade-off.\nA: Use your STAR criterion on ${matched.firstOrNull() ?: "architecture & delivery"} showing measurable outcome."
            )
        } else {
            emptyList()
        }

        val plainTextResume = formatResumePlainText(tailoredResume, expLabel)

        return Result.success(
            TailoredPackage(
                jobTitle = request.jobTitle.ifBlank { "Target Role" },
                companyName = request.companyName.trim(),
                jobLocation = request.jobLocation.trim(),
                verifiedExperienceStatement = expLabel,
                tailoredResume = tailoredResume,
                tailoredResumePlainText = plainTextResume,
                coverLetter = coverLetter,
                coverLetterTone = request.tone,
                starStatements = starStatements,
                personalStatementHeader = resume.contact.formattedHeaderBlock(),
                atsAudit = audit,
                interviewQaPrep = interviewPrep,
                generatedAt = ExperienceCalculator.todayIsoDate()
            )
        )
    }

    override suspend fun regenerateCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        verifiedExperience: VerifiedExperience,
        tone: CoverLetterTone
    ): Result<String> {
        delay(350)
        val keywords = extractKeywordsFromJobDescription(request.jobDescription, request.jobTitle)
        return Result.success(buildCoverLetter(request, resume, verifiedExperience.formattedLabel, keywords, tone))
    }

    override suspend fun searchMatchingJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult> {
        delay(450)
        val role = roleQuery.trim().ifBlank {
            resume?.experience?.firstOrNull()?.role ?: "Senior Software Engineer"
        }
        val location = locationQuery.trim().ifBlank {
            resume?.contact?.location?.ifBlank { "London, UK" } ?: "London, UK"
        }
        val candidateSkills = resume?.skills?.allSkills?.take(5)
            ?.ifEmpty { listOf("Kotlin", "System Design", "REST API", "SQL") }
            ?: listOf("Kotlin", "System Design", "REST API", "SQL")

        val encRole = URLEncoder.encode(role, "UTF-8")
        val encLoc = URLEncoder.encode(location, "UTF-8")

        val jobs = listOf(
            DirectJobRole(
                id = "job_1",
                title = role,
                company = "Monzo Bank (Sample)",
                location = location,
                workMode = WorkMode.HYBRID,
                matchScore = 92,
                experienceRequired = "${verifiedExperience.yearsPart.coerceAtLeast(2)}+ years",
                salaryRange = "£75,000 – £95,000",
                matchedSkills = candidateSkills.take(4),
                description = "Join our core engineering group in $location to design resilient customer-facing systems, collaborate with product squads, and drive automated quality across ${candidateSkills.take(3).joinToString(", ")}.",
                companyCareersUrl = "https://monzo.com/careers/",
                linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$encRole&location=$encLoc",
                indeedUrl = "https://uk.indeed.com/jobs?q=$encRole&l=$encLoc",
                reedUrl = "https://www.reed.co.uk/jobs?keywords=$encRole&location=$encLoc",
                googleJobsUrl = "https://www.google.com/search?q=$encRole+jobs+in+$encLoc"
            ),
            DirectJobRole(
                id = "job_2",
                title = "Lead $role",
                company = "Wise (Sample)",
                location = location,
                workMode = WorkMode.REMOTE,
                matchScore = 88,
                experienceRequired = "${verifiedExperience.yearsPart.coerceAtLeast(3)}+ years",
                salaryRange = "£82,000 – £105,000",
                matchedSkills = candidateSkills.take(3),
                description = "Architect low-latency global payment workflows and mentor cross-functional engineers with strong ownership of reliability, testing, and measurable throughput.",
                companyCareersUrl = "https://wise.jobs/",
                linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$encRole&location=$encLoc",
                indeedUrl = "https://uk.indeed.com/jobs?q=$encRole&l=$encLoc",
                reedUrl = "https://www.reed.co.uk/jobs?keywords=$encRole&location=$encLoc",
                googleJobsUrl = "https://www.google.com/search?q=$encRole+jobs+in+$encLoc"
            ),
            DirectJobRole(
                id = "job_3",
                title = "$role — Platform",
                company = "Deliveroo (Sample)",
                location = location,
                workMode = WorkMode.ONSITE,
                matchScore = 84,
                experienceRequired = "${verifiedExperience.yearsPart.coerceAtLeast(2)}+ years",
                salaryRange = "£70,000 – £88,000",
                matchedSkills = candidateSkills.take(3),
                description = "Build high-scale logistics and mobile platform capabilities serving millions of daily orders with clean modular architecture and telemetry.",
                companyCareersUrl = "https://careers.deliveroo.co.uk/",
                linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$encRole&location=$encLoc",
                indeedUrl = "https://uk.indeed.com/jobs?q=$encRole&l=$encLoc",
                reedUrl = "https://www.reed.co.uk/jobs?keywords=$encRole&location=$encLoc",
                googleJobsUrl = "https://www.google.com/search?q=$encRole+jobs+in+$encLoc"
            ),
            DirectJobRole(
                id = "job_4",
                title = "Staff $role",
                company = "Octopus Energy Tech (Sample)",
                location = "Remote / $location",
                workMode = WorkMode.REMOTE,
                matchScore = 81,
                experienceRequired = "${(verifiedExperience.yearsPart + 1).coerceAtLeast(3)}+ years",
                salaryRange = "£85,000 – £110,000",
                matchedSkills = candidateSkills.take(4),
                description = "Lead clean-energy software initiatives powering smart grid orchestration, customer apps, and high-availability APIs.",
                companyCareersUrl = "https://octopus.energy/careers/",
                linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$encRole&location=$encLoc",
                indeedUrl = "https://uk.indeed.com/jobs?q=$encRole&l=$encLoc",
                reedUrl = "https://www.reed.co.uk/jobs?keywords=$encRole&location=$encLoc",
                googleJobsUrl = "https://www.google.com/search?q=$encRole+jobs+in+$encLoc"
            )
        )

        val agencies = listOf(
            RecruitmentAgency(
                id = "ag_1",
                name = "Hays Specialist Tech (Sample)",
                specialization = "Software Engineering, Mobile & Cloud Architecture",
                location = location,
                typicalRoles = listOf(role, "Tech Lead", "Platform Engineer"),
                outreachTip = "Lead with your verified ${verifiedExperience.formattedLabel} timeline and highlight 2 quantified delivery metrics in the first paragraph.",
                email = "tech.careers@example-agency.co.uk",
                phone = "+44 20 7946 0192",
                websiteUrl = "https://www.hays.co.uk/jobs/technology-jobs"
            ),
            RecruitmentAgency(
                id = "ag_2",
                name = "Robert Walters Digital (Sample)",
                specialization = "FinTech, Product Engineering & Executive Placements",
                location = location,
                typicalRoles = listOf("Senior $role", "Engineering Manager", "Principal Developer"),
                outreachTip = "Mention target compensation band, notice period, and attach your ATS-tailored A4 PDF resume.",
                email = "digital.talent@example-walters.co.uk",
                phone = "+44 20 7946 0844",
                websiteUrl = "https://www.robertwalters.co.uk/technology.html"
            ),
            RecruitmentAgency(
                id = "ag_3",
                name = "La Fosse Associates (Sample)",
                specialization = "High-Growth Scaleups, Data & Mobile Teams",
                location = "UK & Remote",
                typicalRoles = listOf(role, "Staff Engineer", "Solutions Architect"),
                outreachTip = "Ask specifically for retained direct-to-CTO roles in ${location.substringBefore(',')}.",
                email = "scaleup.desk@example-lafosse.co.uk",
                phone = "+44 20 7946 0321",
                websiteUrl = "https://www.lafosse.com/"
            )
        )

        return Result.success(JobSearchResult(jobs = jobs, recruitmentAgencies = agencies))
    }

    private fun buildTailoredSummary(
        request: TailorRequest,
        resume: ResumeData,
        expLabel: String,
        matchedKeywords: List<String>
    ): String {
        val roleTarget = request.jobTitle.ifBlank { "this role" }
        val companyClause = if (request.companyName.isNotBlank()) " at ${request.companyName.trim()}" else ""
        val keySkills = matchedKeywords.take(4).ifEmpty { resume.skills.technical.take(4) }.joinToString(", ")
        val customNote = if (request.customPrompt.isNotBlank()) " Focused on: ${request.customPrompt.trim()}." else ""
        return "Verified $expLabel of professional experience delivering high-impact outcomes aligned with $roleTarget$companyClause. Core strengths across $keySkills, combining clean execution with measurable business results.$customNote"
    }

    private fun buildCoverLetter(
        request: TailorRequest,
        resume: ResumeData,
        expLabel: String,
        keywords: List<String>,
        tone: CoverLetterTone
    ): String {
        val header = resume.contact.formattedHeaderBlock()
        val hasCompany = request.companyName.isNotBlank()
        val greeting = if (hasCompany) "Dear ${request.companyName.trim()} Hiring Team," else "Dear Hiring Manager,"
        val roleTitle = request.jobTitle.ifBlank { "the advertised position" }
        val companyPhrase = if (hasCompany) " at ${request.companyName.trim()}" else ""
        val topSkills = keywords.take(4).ifEmpty { resume.skills.technical.take(4) }.joinToString(", ")

        val toneLead = when (tone) {
            CoverLetterTone.PROFESSIONAL ->
                "I am writing to express my strong interest in the $roleTitle opportunity$companyPhrase. Across my verified $expLabel of professional experience, I have consistently delivered dependable, high-quality outcomes across $topSkills."
            CoverLetterTone.IMPACT ->
                "With $expLabel of verified, measurable delivery across $topSkills, I am excited to bring immediate momentum to the $roleTitle position$companyPhrase."
            CoverLetterTone.CONCISE ->
                "I bring $expLabel of hands-on experience in $topSkills and am eager to contribute directly as your next $roleTitle$companyPhrase."
        }

        val recentRole = resume.experience.firstOrNull()
        val bodyParagraph = if (recentRole != null) {
            "Most recently as ${recentRole.role} at ${recentRole.company} (${recentRole.startDate} – ${if (recentRole.current) "Present" else recentRole.endDate}), I partnered with cross-functional teams to ship scalable solutions, strengthen engineering quality, and accelerate delivery timelines."
        } else {
            "Throughout my career, I have combined structured problem-solving with collaborative execution to deliver user-focused results on schedule."
        }

        val closing = "Thank you for your time and consideration. I would welcome the opportunity to discuss how my $expLabel of experience can support your team's goals."

        return buildString {
            appendLine(header)
            appendLine()
            appendLine(ExperienceCalculator.todayIsoDate())
            appendLine()
            appendLine(greeting)
            appendLine()
            appendLine(toneLead)
            appendLine()
            appendLine(bodyParagraph)
            appendLine()
            appendLine(closing)
            appendLine()
            appendLine("Sincerely,")
            append(resume.contact.fullName.ifBlank { "Candidate" })
        }
    }

    private fun buildStarStatements(
        request: TailorRequest,
        resume: ResumeData,
        expLabel: String,
        keywords: List<String>
    ): List<StarCriterion> {
        val role = request.jobTitle.ifBlank { "Target Role" }
        val recentCompany = resume.experience.firstOrNull()?.company ?: "previous organization"
        val primaryKw = keywords.getOrNull(0) ?: "Technical Architecture & Delivery"
        val secondaryKw = keywords.getOrNull(1) ?: "Cross-Functional Leadership"
        val tertiaryKw = keywords.getOrNull(2) ?: "Quality & Automation"

        return listOf(
            StarCriterion(
                id = "star_1",
                criterion = "Demonstrated $primaryKw Capability ($expLabel verified)",
                situation = "While working at $recentCompany, core workflows experienced bottlenecks that slowed release velocity and impacted stakeholder visibility.",
                task = "Tasked with redesigning the delivery architecture to align with modern $role standards without disrupting active users.",
                action = "Audited bottlenecks, introduced modular $primaryKw patterns, and established automated validation gates across the team.",
                result = "Reduced cycle time by 35% and improved production reliability across all supported milestones."
            ),
            StarCriterion(
                id = "star_2",
                criterion = "Collaborative $secondaryKw & Stakeholder Alignment",
                situation = "Cross-functional product, design, and engineering groups held competing priorities ahead of a major milestone.",
                task = "Responsible for unifying roadmap execution and ensuring clear technical ownership.",
                action = "Facilitated structured scoping sessions, documented clear acceptance criteria, and tracked weekly risk indicators.",
                result = "Delivered the initiative 2 weeks ahead of schedule with 100% stakeholder sign-off."
            ),
            StarCriterion(
                id = "star_3",
                criterion = "Continuous Improvement in $tertiaryKw",
                situation = "Manual review processes created recurring regressions prior to deployment.",
                task = "Assigned to elevate release confidence and measurable quality metrics.",
                action = "Implemented repeatable $tertiaryKw checks, shared team playbooks, and mentored peers on best practices.",
                result = "Cut post-release defects by over 40% while sustaining predictable sprint throughput."
            )
        )
    }

    private fun buildAtsAudit(
        resume: ResumeData,
        jobDescription: String,
        matched: List<String>,
        missing: List<String>
    ): AtsAuditReport {
        val totalTerms = (matched.size + missing.size).coerceAtLeast(1)
        val matchRatio = (matched.size.toDouble() / totalTerms.toDouble())
        val overallScore = (58 + (matchRatio * 38)).toInt().coerceIn(45, 96)

        val hasContact = resume.contact.fullName.isNotBlank() && resume.contact.email.isNotBlank()
        val hasBullets = resume.experience.any { it.achievements.isNotEmpty() }
        val hasMetrics = resume.experience.any { exp ->
            exp.achievements.any { Regex("""\d+%|\d+\+|£|\$""").containsMatchIn(it) }
        }

        val formattingScore = if (hasContact && resume.experience.isNotEmpty()) 94 else 72
        val impactScore = if (hasMetrics) 88 else if (hasBullets) 74 else 55
        val density = if (jobDescription.isBlank()) 3.4 else {
            val wordCount = jobDescription.split(Regex("""\s+""")).size.coerceAtLeast(1)
            ((matched.size.toDouble() / wordCount.toDouble()) * 100.0).coerceIn(1.2, 8.5)
        }

        val checklist = listOf(
            ComplianceCheckItem(
                title = "Standard Section Headings",
                passed = true,
                detail = "Uses ATS-parsable Summary, Skills, Experience, and Education sections."
            ),
            ComplianceCheckItem(
                title = "Keyword Density",
                passed = matched.size >= 3,
                detail = "${matched.size} target keywords integrated naturally (${String.format(Locale.US, "%.1f", density)}% density)."
            ),
            ComplianceCheckItem(
                title = "Quantified Impact Verbs",
                passed = hasMetrics,
                detail = if (hasMetrics) "Action verbs paired with measurable metrics detected." else "Add %, revenue, or latency numbers to experience bullets."
            ),
            ComplianceCheckItem(
                title = "Clean Parsable Contact Block",
                passed = hasContact,
                detail = if (hasContact) "Plain-text contact header verified without multi-column tables." else "Complete full name and email in Profile."
            )
        )

        val recommendations = buildList {
            if (missing.isNotEmpty()) {
                add("Add verified skills like ${missing.take(3).joinToString(", ")} to your Master Profile if you hold experience in them.")
            }
            if (!hasMetrics) {
                add("Quantify 2–3 achievements with percentages, time saved, or user scale.")
            }
            add("Export using Zap Apply's A4 Vector PDF for maximum ATS parser readability.")
        }

        return AtsAuditReport(
            overallScore = overallScore,
            formattingIntegrityScore = formattingScore,
            impactVerbsScore = impactScore,
            keywordDensityPercent = density,
            matchedKeywords = matched,
            missingKeywords = missing,
            complianceChecklist = checklist,
            recommendations = recommendations
        )
    }

    private fun extractKeywordsFromJobDescription(jd: String, jobTitle: String): List<String> {
        val combined = "$jobTitle $jd"
        val catalog = listOf(
            "Kotlin", "Jetpack Compose", "Android", "TypeScript", "React", "Node.js", "Python",
            "SQL", "PostgreSQL", "AWS", "Docker", "Kubernetes", "GraphQL", "REST API",
            "CI/CD", "System Design", "Agile", "Microservices", "Testing", "Security",
            "Product Strategy", "Stakeholder Management", "Architecture", "Performance", "Leadership"
        )
        val found = catalog.filter { combined.contains(it, ignoreCase = true) }
        return if (found.isNotEmpty()) {
            found.take(10)
        } else {
            listOf("System Design", "REST API", "Agile", "Testing", "Architecture", "Stakeholder Management")
        }
    }

    private fun extractExperiencesFromText(lines: List<String>): List<ExperienceItem> {
        val dateRangeRegex = Regex("""((?:19|20)\d{2}(?:-\d{2})?)\s*[-–to]+\s*((?:19|20)\d{2}(?:-\d{2})?|Present|Current)""", RegexOption.IGNORE_CASE)
        val items = mutableListOf<ExperienceItem>()
        lines.forEachIndexed { idx, line ->
            val match = dateRangeRegex.find(line)
            if (match != null) {
                val start = match.groupValues[1]
                val endRaw = match.groupValues[2]
                val isCurrent = endRaw.equals("Present", true) || endRaw.equals("Current", true)
                val headerText = line.replace(match.value, "").trim(' ', '|', '-', '•')
                val parts = headerText.split(" at ", " — ", " - ", "|").map { it.trim() }.filter { it.isNotEmpty() }
                val role = parts.getOrNull(0) ?: lines.getOrNull((idx - 1).coerceAtLeast(0)) ?: "Software Engineer"
                val company = parts.getOrNull(1) ?: "Technology Partner"
                val bullets = lines.drop(idx + 1).take(3).filter { it.startsWith("-") || it.startsWith("•") || it.length > 35 }
                    .map { it.trimStart('-', '•', ' ') }
                items.add(
                    ExperienceItem(
                        id = "exp_${UUID.randomUUID().toString().take(6)}",
                        company = company,
                        role = role,
                        location = "United Kingdom",
                        startDate = start,
                        endDate = if (isCurrent) "Present" else endRaw,
                        current = isCurrent,
                        achievements = bullets.ifEmpty {
                            listOf("Delivered core product features and improved system reliability.")
                        }
                    )
                )
            }
        }
        return items
    }

    private fun detectLocation(text: String): String {
        val cities = listOf("London", "Manchester", "Birmingham", "Edinburgh", "Bristol", "New York", "San Francisco", "Remote", "UK")
        return cities.firstOrNull { text.contains(it, ignoreCase = true) }.orEmpty()
    }

    private fun formatResumePlainText(resume: ResumeData, expLabel: String): String = buildString {
        appendLine(resume.contact.formattedHeaderBlock())
        appendLine()
        appendLine("PROFESSIONAL SUMMARY ($expLabel Verified Experience)")
        appendLine(resume.summary)
        appendLine()
        appendLine("CORE SKILLS")
        appendLine(resume.skills.allSkills.joinToString(" • "))
        appendLine()
        appendLine("EXPERIENCE")
        resume.experience.forEach { exp ->
            appendLine("${exp.role} | ${exp.company} (${exp.startDate} – ${if (exp.current) "Present" else exp.endDate})")
            exp.achievements.forEach { appendLine("• $it") }
            appendLine()
        }
        if (resume.education.isNotEmpty()) {
            appendLine("EDUCATION")
            resume.education.forEach { edu ->
                appendLine("${edu.degree} ${edu.fieldOfStudy} — ${edu.institution} (${edu.endDate})")
            }
        }
    }.trim()

    companion object {
        fun sampleResumeData(nameHint: String = "Alex Morgan"): ResumeData = ResumeData(
            contact = ContactInfo(
                fullName = nameHint,
                email = "alex.morgan@example.com",
                phone = "+44 7700 900412",
                location = "London",
                country = "United Kingdom",
                linkedin = "linkedin.com/in/alexmorgan-dev",
                github = "github.com/alexmorgan"
            ),
            summary = "Product-minded Software Engineer delivering reliable mobile and cloud systems, clean architectures, and measurable user growth.",
            strengths = listOf(
                "End-to-end Android & Kotlin architecture",
                "High-velocity Agile delivery",
                "Cross-functional stakeholder leadership"
            ),
            experience = listOf(
                ExperienceItem(
                    id = "exp_1",
                    company = "FinFlow Digital Ltd",
                    role = "Senior Software Engineer",
                    location = "London, UK",
                    startDate = "2023-04",
                    endDate = "Present",
                    current = true,
                    achievements = listOf(
                        "Led Jetpack Compose migration across 14 core screens, improving UI frame stability by 32%.",
                        "Architected offline-first caching reducing API latency by 45% for 120K+ active users."
                    )
                ),
                ExperienceItem(
                    id = "exp_2",
                    company = "BrightPath Labs",
                    role = "Software Engineer",
                    location = "Manchester, UK",
                    startDate = "2020-09",
                    endDate = "2023-03",
                    current = false,
                    achievements = listOf(
                        "Built automated CI/CD test pipelines cutting regression turnaround by 50%.",
                        "Delivered REST API integrations and SQL performance tuning across core checkout flows."
                    )
                )
            ),
            skills = SkillsProfile(
                technical = listOf("Kotlin", "Jetpack Compose", "Android", "REST API", "SQL", "System Design"),
                soft = listOf("Technical Mentorship", "Stakeholder Alignment", "Agile Delivery"),
                toolsAndFrameworks = listOf("Room", "Coroutines", "Git", "CI/CD"),
                certifications = listOf("Google Associate Android Developer (Sample)")
            ),
            education = listOf(
                EducationItem(
                    id = "edu_1",
                    institution = "University of Manchester",
                    degree = "BSc (Hons)",
                    fieldOfStudy = "Computer Science",
                    startDate = "2017-09",
                    endDate = "2020-06",
                    grade = "First Class"
                )
            ),
            projects = listOf(
                ProjectItem(
                    id = "proj_1",
                    name = "OpenFin Telemetry SDK",
                    description = "Lightweight Kotlin multiplatform diagnostics library with zero-allocation logging.",
                    technologies = listOf("Kotlin", "Coroutines", "Gradle")
                )
            )
        )
    }
}
