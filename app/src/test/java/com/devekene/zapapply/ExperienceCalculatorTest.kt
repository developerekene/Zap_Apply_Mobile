package com.devekene.zapapply

import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.util.ExperienceCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class ExperienceCalculatorTest {

    @Test
    fun `merges overlapping employment intervals accurately`() {
        val roles = listOf(
            ExperienceItem(
                id = "1",
                company = "Company A",
                role = "Senior Engineer",
                startDate = "2022-01",
                endDate = "2024-12",
                current = false
            ),
            ExperienceItem(
                id = "2",
                company = "Company B (Overlapping)",
                role = "Consultant",
                startDate = "2023-06",
                endDate = "2024-06",
                current = false
            )
        )
        val result = ExperienceCalculator.calculateVerifiedExperience(roles)
        assertEquals(36, result.totalMonths)
        assertEquals(3, result.yearsPart)
        assertEquals(0, result.monthsPart)
        assertEquals("3 years", result.formattedLabel)
    }

    @Test
    fun `formats years and remaining months cleanly`() {
        val roles = listOf(
            ExperienceItem(
                id = "1",
                company = "Company A",
                role = "Engineer",
                startDate = "2020-01",
                endDate = "2022-04",
                current = false
            )
        )
        val result = ExperienceCalculator.calculateVerifiedExperience(roles)
        assertEquals(28, result.totalMonths)
        assertEquals("2 years 4 months", result.formattedLabel)
    }
}
