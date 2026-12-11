package com.devekene.zapapply

import com.devekene.zapapply.data.builtin.BuiltInCvParser
import com.devekene.zapapply.data.builtin.BuiltInTailorEngine
import com.devekene.zapapply.data.builtin.LiveInternetJobsFetcher
import com.devekene.zapapply.domain.model.CoverLetterTone
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.TailorRequest
import com.devekene.zapapply.domain.model.TailorStage
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.devekene.zapapply.domain.util.SampleCvFixtures
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInCareerEngineTest {

    @Test
    fun `parses structured resume text offline with contact experience and skills`() {
        val cvText = """
            Jordan Carter
            jordan.carter@example.com | +44 7700 900123 | London, UK
            linkedin.com/in/jordancarter

            SUMMARY
            Senior Android Engineer with extensive experience building Kotlin and Jetpack Compose fintech apps.

            EXPERIENCE
            Senior Android Engineer | FinWave Labs | Jan 2022 - Present
            - Architected modular Jetpack Compose architecture reducing crash rate by 42%.
            - Led CI/CD automation using GitHub Actions and Kotlin Coroutines.

            Android Developer | Northstar Apps | Mar 2019 - Dec 2021
            - Built REST API integrations and SQLite caching for 200K active users.

            SKILLS
            Kotlin, Jetpack Compose, Android SDK, Coroutines, SQL, REST APIs, Git, CI/CD

            EDUCATION
            BSc Computer Science — University of Manchester (2015 - 2018)
        """.trimIndent()

        val resume = BuiltInCvParser.parse(cvText, "Jordan_CV.txt")
        assertEquals("Jordan Carter", resume.contact.fullName)
        assertEquals("jordan.carter@example.com", resume.contact.email)
        assertTrue(resume.experience.isNotEmpty())
        assertTrue(resume.skills.allSkills.any { it.equals("Kotlin", ignoreCase = true) })
        assertTrue(resume.skills.allSkills.any { it.equals("Jetpack Compose", ignoreCase = true) })
    }

    @Test
    fun `tailors resume cover letters and STAR statements while preserving employers`() = runTest {
        val sample = SampleCvFixtures.sampleResumeData("Jordan Carter", "jordan@example.com")
        val verified = ExperienceCalculator.calculateVerifiedExperience(sample.experience)
        val stagesSeen = mutableListOf<TailorStage>()

        val jd = """
            Role: Staff Android Engineer
            Company: Monzo Bank
            Location: London, UK (Hybrid)
            Requirements:
            - Deep expertise in Kotlin, Jetpack Compose, Coroutines, and Clean Architecture
            - Experience scaling CI/CD pipelines and automated testing
            - Strong cross-functional collaboration and technical mentoring
        """.trimIndent()

        val result = BuiltInTailorEngine.tailorApplication(
            request = TailorRequest(jobDetailsInput = jd, tone = CoverLetterTone.PROFESSIONAL),
            resume = sample,
            verifiedExperience = verified,
            membershipTier = MembershipTier.PLATINUM,
            onStageProgress = { stagesSeen.add(it) }
        )

        assertTrue(result.isSuccess)
        val pkg = result.getOrThrow()
        assertEquals(TailorStage.entries, stagesSeen)
        assertEquals("Staff Android Engineer", pkg.jobTitle)
        assertEquals("Monzo Bank", pkg.companyName)
        assertEquals(sample.experience.map { it.company }, pkg.tailoredResume.experience.map { it.company })
        assertEquals(sample.experience.map { it.startDate }, pkg.tailoredResume.experience.map { it.startDate })
        assertEquals(3, pkg.starStatements.size)
        assertTrue(pkg.atsAudit.overallScore in 48..98)
        assertTrue(pkg.interviewQaPrep.size >= 5)

        val conciseLetter = BuiltInTailorEngine.regenerateCoverLetter(
            request = TailorRequest(jobDetailsInput = jd, tone = CoverLetterTone.CONCISE),
            resume = sample,
            verifiedExperience = verified,
            tone = CoverLetterTone.CONCISE
        ).getOrThrow()
        assertNotEquals(pkg.coverLetter, conciseLetter)
        assertTrue(conciseLetter.contains("Monzo Bank"))
    }

    @Test
    fun `jobs fetcher requires active internet connection`() = runTest {
        val offlineFetcher = LiveInternetJobsFetcher(
            appContext = null,
            connectivityOverride = { false }
        )
        val offlineResult = offlineFetcher.searchJobs(
            roleQuery = "Android Engineer",
            locationQuery = "London",
            resume = null,
            verifiedExperience = ExperienceCalculator.calculateVerifiedExperience(emptyList())
        )
        assertTrue(offlineResult.isFailure)
        assertTrue(
            offlineResult.exceptionOrNull()?.message.orEmpty().contains("Internet connection required", ignoreCase = true)
        )
    }
}
