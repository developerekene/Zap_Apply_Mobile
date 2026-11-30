package com.devekene.zapapply.domain.util

import com.devekene.zapapply.domain.model.ContactInfo
import com.devekene.zapapply.domain.model.EducationItem
import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.ProjectItem
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.SkillsProfile

object SampleCvFixtures {
    fun sampleResumeData(nameHint: String = "Alex Morgan", emailHint: String = ""): ResumeData = ResumeData(
        contact = ContactInfo(
            fullName = nameHint.ifBlank { "Alex Morgan" },
            email = emailHint.ifBlank { "alex.morgan@example.com" },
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
            toolsAndFrameworks = listOf("Firebase", "Coroutines", "Git", "CI/CD"),
            certifications = listOf("Google Associate Android Developer")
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
