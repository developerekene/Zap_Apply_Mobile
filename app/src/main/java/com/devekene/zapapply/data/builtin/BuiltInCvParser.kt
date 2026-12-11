package com.devekene.zapapply.data.builtin

import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile
import java.util.Locale
import java.util.UUID

object BuiltInCvParser {

    internal val technicalSkillsTaxonomy: List<String> = listOf(
        "Kotlin", "Java", "Jetpack Compose", "Android", "Android SDK", "Swift", "SwiftUI", "iOS",
        "Flutter", "Dart", "React Native", "TypeScript", "JavaScript", "React", "Next.js", "Angular",
        "Vue.js", "Node.js", "Express", "Python", "Django", "FastAPI", "Flask", "Go", "Golang", "Rust",
        "C#", ".NET", "ASP.NET", "C++", "C", "PHP", "Laravel", "Ruby", "Ruby on Rails", "Scala",
        "HTML", "CSS", "Tailwind CSS", "Sass", "GraphQL", "REST API", "RESTful APIs", "gRPC", "WebSockets",
        "SQL", "PostgreSQL", "MySQL", "SQLite", "MongoDB", "Redis", "Elasticsearch", "DynamoDB", "Oracle",
        "System Design", "Microservices", "Distributed Systems", "Clean Architecture", "MVVM", "MVI", "OOP",
        "Unit Testing", "UI Testing", "Automated Testing", "TDD", "Performance Optimization", "Security",
        "Cybersecurity", "OAuth", "JWT", "Cryptography", "Networking", "Linux", "Bash", "Shell Scripting",
        "Machine Learning", "Deep Learning", "Data Science", "Data Analysis", "Data Engineering", "NLP",
        "PyTorch", "TensorFlow", "Scikit-learn", "Pandas", "NumPy", "Spark", "Hadoop", "Airflow", "dbt",
        "Power BI", "Tableau", "Looker", "Excel", "ETL", "BigQuery", "Snowflake", "A/B Testing",
        "AWS", "Azure", "Google Cloud", "GCP", "Cloud Architecture", "DevOps", "SRE", "Terraform",
        "Kubernetes", "Docker", "CI/CD", "Jenkins", "GitHub Actions", "Ansible", "Helm",
        "Product Management", "Product Strategy", "Roadmapping", "User Research", "UX Design", "UI Design",
        "Wireframing", "Prototyping", "Design Systems", "Accessibility", "WCAG", "SEO", "SEM",
        "Digital Marketing", "Content Strategy", "Growth Marketing", "CRM", "B2B Sales", "Account Management",
        "Financial Analysis", "Financial Modeling", "Accounting", "IFRS", "GAAP", "Budgeting", "Forecasting",
        "Risk Management", "Compliance", "Audit", "Supply Chain", "Procurement", "Operations Management",
        "Project Management", "Program Management", "Business Analysis", "Requirements Gathering",
        "Clinical Care", "Patient Care", "Healthcare Compliance", "NHS", "Pharmacy", "Legal Research",
        "HR Management", "Talent Acquisition", "Recruiting", "Customer Success", "Technical Support"
    )

    internal val toolsAndFrameworksTaxonomy: List<String> = listOf(
        "Git", "GitHub", "GitLab", "Bitbucket", "Jira", "Confluence", "Trello", "Asana", "Linear", "Notion",
        "Figma", "Sketch", "Adobe XD", "Photoshop", "Illustrator", "Android Studio", "Xcode", "VS Code",
        "IntelliJ IDEA", "Gradle", "Maven", "npm", "Webpack", "Vite", "Firebase", "Supabase", "Room",
        "Retrofit", "Ktor", "OkHttp", "Hilt", "Dagger", "Coroutines", "RxJava", "Spring Boot", "Hibernate",
        "JUnit", "Espresso", "Robolectric", "Selenium", "Cypress", "Playwright", "Postman", "Swagger",
        "Datadog", "Grafana", "Prometheus", "Sentry", "Splunk", "New Relic", "Kafka", "RabbitMQ",
        "Salesforce", "HubSpot", "SAP", "Oracle ERP", "Workday", "Zendesk", "ServiceNow", "Slack",
        "Microsoft Office", "Google Workspace", "PowerPoint", "SharePoint", "QuickBooks", "Xero"
    )

    internal val softSkillsTaxonomy: List<String> = listOf(
        "Leadership", "Team Leadership", "Technical Mentorship", "Mentoring", "Stakeholder Management",
        "Stakeholder Alignment", "Communication", "Cross-Functional Collaboration", "Problem Solving",
        "Analytical Thinking", "Strategic Planning", "Agile", "Agile Delivery", "Scrum", "Kanban",
        "Time Management", "Adaptability", "Conflict Resolution", "Decision Making", "Negotiation",
        "Client Relationship Management", "Presentation Skills", "Public Speaking", "Ownership",
        "Attention to Detail", "Critical Thinking", "Coaching", "Change Management"
    )

    private val certKeywords = listOf(
        "Certified", "Certification", "AWS Certified", "Azure", "GCP", "Google Associate", "PMP",
        "PRINCE2", "Scrum Master", "CSM", "PSM", "CISSP", "CompTIA", "CCNA", "ACCA", "ACA", "CFA",
        "CIMA", "ITIL", "Six Sigma", "TOGAF", "CKA", "CKAD", "NMC", "GMC"
    )

    private val sectionHeaderMap = mapOf(
        "summary" to listOf("summary", "professional summary", "executive summary", "profile", "about me", "objective", "career objective", "personal statement"),
        "experience" to listOf("experience", "work experience", "professional experience", "employment history", "career history", "work history", "relevant experience"),
        "skills" to listOf("skills", "technical skills", "core skills", "competencies", "core competencies", "technologies", "skills & certifications", "tech stack", "tools & technologies"),
        "education" to listOf("education", "academic background", "qualifications", "education & qualifications", "academic qualifications"),
        "projects" to listOf("projects", "key projects", "selected projects", "personal projects", "portfolio"),
        "certifications" to listOf("certifications", "licenses & certifications", "certificates", "awards & certifications", "courses")
    )

    private val dateRangeRegex = Regex(
        """((?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\s*,?\s*(?:19|20)\d{2}|(?:19|20)\d{2}[-/]\d{1,2}|\d{1,2}[-/](?:19|20)\d{2}|(?:19|20)\d{2})\s*(?:[-–—]|to)\s*(Present|Current|Now|Ongoing|(?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\s*,?\s*(?:19|20)\d{2}|(?:19|20)\d{2}[-/]\d{1,2}|\d{1,2}[-/](?:19|20)\d{2}|(?:19|20)\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val phoneRegex = Regex("""(?:\+?\d{1,3}[\s.\-]?)?(?:\(?\d{2,4}\)?[\s.\-]?)\d{3,4}[\s.\-]?\d{3,4}""")
    private val linkedInRegex = Regex("""(?:https?://)?(?:www\.)?linkedin\.com/in/[A-Za-z0-9\-_%]+""", RegexOption.IGNORE_CASE)
    private val githubRegex = Regex("""(?:https?://)?(?:www\.)?github\.com/[A-Za-z0-9\-_]+""", RegexOption.IGNORE_CASE)
    private val urlRegex = Regex("""https?://[A-Za-z0-9.\-_/?=&%#]+""", RegexOption.IGNORE_CASE)
    private val ukPostcodeRegex = Regex("""\b[A-Z]{1,2}\d[A-Z\d]?\s*\d[A-Z]{2}\b""")

    fun parse(rawText: String, fileName: String? = null, hasImageOnly: Boolean = false): ResumeData {
        val cleanedText = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (cleanedText.isBlank()) {
            return buildFallbackFromFilename(fileName, hasImageOnly)
        }

        val lines = cleanedText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val sections = splitIntoSections(lines)

        val contact = extractContact(lines, cleanedText, fileName)
        val skills = extractSkills(cleanedText, sections["skills"].orEmpty(), sections["certifications"].orEmpty())
        val experience = extractExperience(sections["experience"].orEmpty(), lines)
        val education = extractEducation(sections["education"].orEmpty())
        val projects = extractProjects(sections["projects"].orEmpty())
        val summary = extractSummary(sections["summary"].orEmpty(), experience, skills, lines)
        val strengths = buildStrengths(summary, experience, skills)

        return ResumeData(
            contact = contact,
            summary = summary,
            strengths = strengths,
            experience = experience,
            skills = skills,
            education = education,
            projects = projects
        )
    }

    private fun buildFallbackFromFilename(fileName: String?, hasImageOnly: Boolean): ResumeData {
        val cleanName = fileName
            ?.substringBeforeLast('.')
            ?.replace(Regex("""[_\-]+"""), " ")
            ?.replace(Regex("""\b(cv|resume|curriculum|vitae|final|updated|v\d+|\d{4})\b""", RegexOption.IGNORE_CASE), "")
            ?.replace(Regex("""\s{2,}"""), " ")
            ?.trim()
            ?.takeIf { it.length in 3..45 }
            ?: "Candidate Profile"

        val note = if (hasImageOnly) {
            "CV image attached (${fileName.orEmpty()}). For detailed bullet and timeline extraction, upload a text-based PDF or DOCX, or tap Paste Text to add your full CV content."
        } else {
            "CV file attached (${fileName.orEmpty()}). This file appears to contain scanned images without selectable text — tap Paste Text or Edit above to complete your timeline and skills."
        }

        return ResumeData(
            contact = ContactInfo(fullName = cleanName),
            summary = note,
            strengths = listOf("Master Profile ready for completion", "Prepared for 1-Click ATS tailoring"),
            experience = emptyList(),
            skills = SkillsProfile()
        )
    }

    private fun splitIntoSections(lines: List<String>): Map<String, List<String>> {
        val sections = linkedMapOf<String, MutableList<String>>()
        var currentKey = "header"
        sections[currentKey] = mutableListOf()

        for (line in lines) {
            val normalized = line
                .trimEnd(':')
                .replace(Regex("""^[•\-*#=\s]+"""), "")
                .trim()
                .lowercase(Locale.US)

            val matchedSection = if (line.length <= 45) {
                sectionHeaderMap.entries.firstOrNull { (_, aliases) ->
                    aliases.any { alias -> normalized == alias || (normalized.startsWith("$alias ") && line.length <= alias.length + 14) }
                }?.key
            } else {
                null
            }

            if (matchedSection != null) {
                currentKey = matchedSection
                sections.getOrPut(currentKey) { mutableListOf() }
            } else {
                sections.getOrPut(currentKey) { mutableListOf() }.add(line)
            }
        }
        return sections
    }

    private fun extractContact(lines: List<String>, fullText: String, fileName: String?): ContactInfo {
        val topBlock = lines.take(10).joinToString("\n")
        val email = emailRegex.find(topBlock)?.value ?: emailRegex.find(fullText)?.value.orEmpty()
        val phone = phoneRegex.find(topBlock)?.value?.trim()
            ?: phoneRegex.find(fullText)?.value?.trim().orEmpty()
        val linkedin = linkedInRegex.find(fullText)?.value.orEmpty()
        val github = githubRegex.find(fullText)?.value.orEmpty()
        val portfolio = urlRegex.findAll(fullText)
            .map { it.value }
            .firstOrNull { !it.contains("linkedin.com", true) && !it.contains("github.com", true) }
            .orEmpty()
        val postCode = ukPostcodeRegex.find(topBlock)?.value.orEmpty()

        val nameCandidate = lines.take(5).firstOrNull { line ->
            val cleaned = line.replace(Regex("""[|•,]"""), " ").trim()
            val words = cleaned.split(Regex("""\s+""")).filter { it.isNotBlank() }
            cleaned.length in 3..46 &&
                words.size in 2..4 &&
                !cleaned.contains("@") &&
                !cleaned.any { it.isDigit() } &&
                !sectionHeaderMap.values.flatten().contains(cleaned.lowercase(Locale.US)) &&
                !cleaned.startsWith("http", ignoreCase = true)
        }?.let { raw ->
            if (raw == raw.uppercase(Locale.US)) {
                raw.lowercase(Locale.US).split(" ").joinToString(" ") { w ->
                    w.replaceFirstChar { c -> c.titlecase(Locale.US) }
                }
            } else {
                raw
            }
        } ?: fileName?.substringBeforeLast('.')?.replace(Regex("""[_\-]+"""), " ")?.trim().orEmpty()

        val knownCities = listOf(
            "London", "Manchester", "Birmingham", "Leeds", "Bristol", "Edinburgh", "Glasgow", "Liverpool",
            "Cambridge", "Oxford", "Cardiff", "Belfast", "Newcastle", "Sheffield", "Nottingham", "Brighton",
            "New York", "San Francisco", "Austin", "Seattle", "Chicago", "Boston", "Los Angeles",
            "Toronto", "Vancouver", "Dublin", "Berlin", "Amsterdam", "Paris", "Lagos", "Abuja", "Remote"
        )
        val locationMatch = knownCities.firstOrNull { city ->
            Regex("""\b${Regex.escape(city)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(topBlock)
        }.orEmpty()
        val country = when {
            topBlock.contains("United Kingdom", true) || topBlock.contains(", UK", true) || postCode.isNotBlank() -> "United Kingdom"
            topBlock.contains("United States", true) || topBlock.contains("USA", true) -> "United States"
            topBlock.contains("Canada", true) -> "Canada"
            topBlock.contains("Nigeria", true) -> "Nigeria"
            topBlock.contains("Ireland", true) -> "Ireland"
            topBlock.contains("Germany", true) -> "Germany"
            else -> ""
        }
        val location = when {
            locationMatch.isNotBlank() && country.isNotBlank() && !locationMatch.equals("Remote", true) -> "$locationMatch, $country"
            locationMatch.isNotBlank() -> locationMatch
            country.isNotBlank() -> country
            else -> ""
        }

        return ContactInfo(
            fullName = nameCandidate.ifBlank { "Candidate" },
            email = email,
            phone = phone,
            location = location,
            postCode = postCode,
            country = country,
            linkedin = linkedin,
            github = github,
            portfolio = portfolio
        )
    }

    private fun extractSkills(
        fullText: String,
        skillsSection: List<String>,
        certSection: List<String>
    ): SkillsProfile {
        val technical = linkedSetOf<String>()
        val tools = linkedSetOf<String>()
        val soft = linkedSetOf<String>()
        val certs = linkedSetOf<String>()

        fun matchesWord(text: String, term: String): Boolean {
            val escaped = Regex.escape(term)
            return Regex("""(?<![A-Za-z0-9])$escaped(?![A-Za-z0-9])""", RegexOption.IGNORE_CASE).containsMatchIn(text)
        }

        technicalSkillsTaxonomy.forEach { if (matchesWord(fullText, it)) technical.add(it) }
        toolsAndFrameworksTaxonomy.forEach { if (matchesWord(fullText, it)) tools.add(it) }
        softSkillsTaxonomy.forEach { if (matchesWord(fullText, it)) soft.add(it) }

        skillsSection.forEach { line ->
            val stripped = line.substringAfter(':', line)
            stripped.split(Regex("""[,•|;/]+"""))
                .map { it.replace(Regex("""^[\-\*\s]+"""), "").trim() }
                .filter { it.length in 2..36 && it.count { ch -> ch == ' ' } <= 3 }
                .forEach { token ->
                    val alreadyPresent = (technical + tools + soft + certs).any { it.equals(token, ignoreCase = true) }
                    if (!alreadyPresent) {
                        when {
                            certKeywords.any { token.contains(it, ignoreCase = true) } -> certs.add(token)
                            else -> technical.add(token)
                        }
                    }
                }
        }

        certSection.forEach { line ->
            val clean = line.replace(Regex("""^[•\-*\s]+"""), "").trim()
            if (clean.length in 4..90) certs.add(clean)
        }
        fullText.lines().forEach { line ->
            val clean = line.replace(Regex("""^[•\-*\s]+"""), "").trim()
            if (clean.length in 6..80 && certKeywords.any { clean.contains(it, ignoreCase = true) } && certs.size < 6) {
                if (!clean.contains("@") && !clean.contains("http", true)) {
                    certs.add(clean)
                }
            }
        }

        return SkillsProfile(
            technical = technical.take(18),
            soft = soft.take(10),
            toolsAndFrameworks = tools.take(14),
            certifications = certs.take(8)
        )
    }

    private fun extractExperience(expSection: List<String>, allLines: List<String>): List<ExperienceItem> {
        val sourceLines = if (expSection.isNotEmpty()) expSection else allLines
        val items = mutableListOf<ExperienceItem>()

        var currentRole = ""
        var currentCompany = ""
        var currentLocation = ""
        var currentStart = ""
        var currentEnd = ""
        var isCurrent = false
        var bullets = mutableListOf<String>()

        fun flushCurrent() {
            if (currentRole.isNotBlank() || currentCompany.isNotBlank()) {
                val safeBullets = bullets
                    .map { it.replace(Regex("""^[•\-*▪►]\s*"""), "").trim() }
                    .filter { it.length >= 12 }
                    .distinct()
                    .take(6)
                items.add(
                    ExperienceItem(
                        id = "exp_${UUID.randomUUID().toString().take(6)}",
                        company = currentCompany.ifBlank { "Employer" },
                        role = currentRole.ifBlank { "Specialist" },
                        location = currentLocation,
                        startDate = normalizeDateToken(currentStart),
                        endDate = if (isCurrent) "Present" else normalizeDateToken(currentEnd),
                        current = isCurrent,
                        achievements = safeBullets.ifEmpty {
                            listOf("Delivered core responsibilities and measurable outcomes across ${currentRole.ifBlank { "this role" }}.")
                        }
                    )
                )
            }
            currentRole = ""
            currentCompany = ""
            currentLocation = ""
            currentStart = ""
            currentEnd = ""
            isCurrent = false
            bullets = mutableListOf()
        }

        var idx = 0
        while (idx < sourceLines.size) {
            val line = sourceLines[idx]
            val dateMatch = dateRangeRegex.find(line)
            val isBullet = line.startsWith("•") || line.startsWith("-") || line.startsWith("*") || line.startsWith("▪")

            if (dateMatch != null && !isBullet) {
                flushCurrent()
                currentStart = dateMatch.groupValues[1].trim()
                val rawEnd = dateMatch.groupValues[2].trim()
                isCurrent = rawEnd.equals("Present", true) || rawEnd.equals("Current", true) || rawEnd.equals("Now", true) || rawEnd.equals("Ongoing", true)
                currentEnd = if (isCurrent) "Present" else rawEnd

                val remainder = line.replace(dateMatch.value, "")
                    .replace(Regex("""[()\[\]]"""), " ")
                    .replace(Regex("""^\s*[|•\-–—,]+\s*|\s*[|•\-–—,]+\s*$"""), "")
                    .trim()

                if (remainder.isNotBlank()) {
                    val (r, c, loc) = splitRoleCompanyLocation(remainder)
                    currentRole = r
                    currentCompany = c
                    currentLocation = loc
                } else if (idx > 0 && !sourceLines[idx - 1].startsWith("•") && sourceLines[idx - 1].length <= 95) {
                    val (r, c, loc) = splitRoleCompanyLocation(sourceLines[idx - 1])
                    currentRole = r
                    currentCompany = c
                    currentLocation = loc
                }

                if ((currentCompany.isBlank() || currentRole.isBlank()) && idx + 1 < sourceLines.size) {
                    val nextLine = sourceLines[idx + 1]
                    val nextIsBullet = nextLine.startsWith("•") || nextLine.startsWith("-") || nextLine.startsWith("*")
                    if (!nextIsBullet && nextLine.length <= 85 && dateRangeRegex.find(nextLine) == null) {
                        val (nr, nc, nloc) = splitRoleCompanyLocation(nextLine)
                        if (currentRole.isBlank()) currentRole = nr
                        if (currentCompany.isBlank()) currentCompany = if (nc.isNotBlank()) nc else nr
                        if (currentLocation.isBlank()) currentLocation = nloc
                        idx++
                    }
                }
            } else if (currentRole.isNotBlank() || currentCompany.isNotBlank()) {
                val cleaned = line.replace(Regex("""^[•\-*▪►]\s*"""), "").trim()
                if (cleaned.length >= 14) {
                    bullets.add(cleaned)
                }
            }
            idx++
        }
        flushCurrent()

        return items.take(8)
    }

    private fun splitRoleCompanyLocation(raw: String): Triple<String, String, String> {
        val parts = raw.split(Regex("""\s*[|•—–]\s*|\s+at\s+|\s+-\s+""", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        return when (parts.size) {
            0 -> Triple("", "", "")
            1 -> {
                val commaParts = parts[0].split(",").map { it.trim() }.filter { it.isNotBlank() }
                if (commaParts.size >= 2) {
                    Triple(commaParts[0], commaParts[1], commaParts.drop(2).joinToString(", "))
                } else {
                    Triple(parts[0], "", "")
                }
            }
            2 -> Triple(parts[0], parts[1], "")
            else -> Triple(parts[0], parts[1], parts.drop(2).joinToString(", "))
        }
    }

    private fun normalizeDateToken(token: String): String {
        val t = token.trim()
        if (t.isEmpty()) return ""
        if (t.equals("Present", true) || t.equals("Current", true) || t.equals("Now", true)) return "Present"

        Regex("""(\d{4})[-/](\d{1,2})""").find(t)?.let { m ->
            val y = m.groupValues[1]
            val mo = m.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: 1
            return String.format(Locale.US, "%s-%02d", y, mo)
        }
        Regex("""(\d{1,2})[-/](\d{4})""").find(t)?.let { m ->
            val mo = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 1
            val y = m.groupValues[2]
            return String.format(Locale.US, "%s-%02d", y, mo)
        }
        val monthLookup = mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
            "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
        )
        Regex("""([A-Za-z]{3,9})\s*,?\s*((?:19|20)\d{2})""").find(t)?.let { m ->
            val mo = monthLookup[m.groupValues[1].take(3).lowercase(Locale.US)] ?: 1
            val y = m.groupValues[2]
            return String.format(Locale.US, "%s-%02d", y, mo)
        }
        Regex("""\b((?:19|20)\d{2})\b""").find(t)?.let { m ->
            return "${m.groupValues[1]}-01"
        }
        return t
    }

    private fun extractEducation(eduLines: List<String>): List<EducationItem> {
        if (eduLines.isEmpty()) return emptyList()
        val degreeRegex = Regex(
            """\b(BSc|BA|BEng|MSc|MA|MEng|MBA|PhD|Doctorate|Bachelor|Master|Diploma|HND|Foundation|PGDip|LLB|MD)\b""",
            RegexOption.IGNORE_CASE
        )
        val items = mutableListOf<EducationItem>()
        var idx = 0
        while (idx < eduLines.size && items.size < 4) {
            val line = eduLines[idx]
            val dates = dateRangeRegex.find(line)
            val yearOnly = Regex("""\b(19|20)\d{2}\b""").find(line)?.value.orEmpty()
            val clean = line.replace(dates?.value.orEmpty(), "").trim(' ', '|', '-', '–', ',')
            if (clean.length >= 6 && (degreeRegex.containsMatchIn(clean) || clean.contains("University", true) || clean.contains("College", true) || clean.contains("Institute", true) || dates != null)) {
                val nextLine = eduLines.getOrNull(idx + 1).orEmpty()
                val parts = clean.split(Regex("""\s*[|—–]\s*|\s+-\s+""")).map { it.trim() }.filter { it.isNotBlank() }
                val degree = parts.firstOrNull { degreeRegex.containsMatchIn(it) } ?: parts.firstOrNull().orEmpty()
                val inst = parts.firstOrNull { it != degree }
                    ?: nextLine.takeIf { it.contains("University", true) || it.contains("College", true) || it.contains("School", true) }
                    ?: "Academic Institution"
                if (inst == nextLine && nextLine.isNotBlank()) idx++

                items.add(
                    EducationItem(
                        id = "edu_${items.size + 1}",
                        institution = inst,
                        degree = degree,
                        fieldOfStudy = "",
                        startDate = dates?.groupValues?.get(1)?.trim().orEmpty(),
                        endDate = dates?.groupValues?.get(2)?.trim()?.ifBlank { yearOnly } ?: yearOnly,
                        grade = Regex("""(First Class|2:1|2:2|Distinction|Merit|GPA\s*[\d.]+)""", RegexOption.IGNORE_CASE)
                            .find("$line $nextLine")?.value.orEmpty()
                    )
                )
            }
            idx++
        }
        return items
    }

    private fun extractProjects(projLines: List<String>): List<ProjectItem> {
        if (projLines.isEmpty()) return emptyList()
        val projects = mutableListOf<ProjectItem>()
        var idx = 0
        while (idx < projLines.size && projects.size < 4) {
            val line = projLines[idx].replace(Regex("""^[•\-*]\s*"""), "").trim()
            if (line.length >= 4) {
                val split = line.split(Regex("""\s*[:—–]\s*|\s+-\s+"""), limit = 2)
                val name = split[0].take(60)
                val desc = if (split.size > 1) {
                    split[1]
                } else {
                    projLines.getOrNull(idx + 1)?.replace(Regex("""^[•\-*]\s*"""), "")?.trim().orEmpty()
                }
                if (split.size == 1 && desc.isNotBlank()) idx++
                val techs = (technicalSkillsTaxonomy + toolsAndFrameworksTaxonomy)
                    .filter { desc.contains(it, ignoreCase = true) || name.contains(it, ignoreCase = true) }
                    .distinct()
                    .take(5)
                projects.add(
                    ProjectItem(
                        id = "proj_${projects.size + 1}",
                        name = name,
                        description = desc.ifBlank { line },
                        technologies = techs
                    )
                )
            }
            idx++
        }
        return projects
    }

    private fun extractSummary(
        summarySection: List<String>,
        experience: List<ExperienceItem>,
        skills: SkillsProfile,
        allLines: List<String>
    ): String {
        if (summarySection.isNotEmpty()) {
            return summarySection.joinToString(" ")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
                .take(650)
        }
        val firstLongParagraph = allLines.drop(1).firstOrNull { line ->
            line.length in 70..550 &&
                !line.startsWith("•") &&
                !line.startsWith("-") &&
                !line.contains("@") &&
                dateRangeRegex.find(line) == null
        }
        if (!firstLongParagraph.isNullOrBlank()) return firstLongParagraph

        val primaryRole = experience.firstOrNull()?.role?.ifBlank { "Results-driven Professional" } ?: "Results-driven Professional"
        val topSkills = skills.allSkills.take(5).joinToString(", ")
        return if (topSkills.isNotBlank()) {
            "$primaryRole with proven delivery across $topSkills and cross-functional execution."
        } else {
            "$primaryRole focused on high-quality delivery, measurable impact, and continuous improvement."
        }
    }

    private fun buildStrengths(
        summary: String,
        experience: List<ExperienceItem>,
        skills: SkillsProfile
    ): List<String> {
        val out = mutableListOf<String>()
        if (skills.technical.isNotEmpty()) {
            out.add("Core domain expertise: ${skills.technical.take(4).joinToString(", ")}")
        }
        if (experience.isNotEmpty()) {
            out.add("Verified track record across ${experience.size} role${if (experience.size == 1) "" else "s"} (${experience.first().role})")
        }
        if (skills.toolsAndFrameworks.isNotEmpty()) {
            out.add("Production tooling: ${skills.toolsAndFrameworks.take(4).joinToString(", ")}")
        }
        if (out.isEmpty() && summary.isNotBlank()) {
            out.add("Structured Master Profile ready for 1-Click ATS tailoring")
        }
        return out.take(3)
    }
}
