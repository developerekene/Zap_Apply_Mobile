package com.devekene.zapapply.domain.util

import com.devekene.zapapply.domain.model.ExperienceItem
import com.devekene.zapapply.domain.model.VerifiedExperience
import java.util.Calendar
import java.util.Locale

object ExperienceCalculator {

    private val monthMap = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    fun calculateVerifiedExperience(
        experiences: List<ExperienceItem>,
        currentYearMonth: Int = currentYearMonthInt()
    ): VerifiedExperience {
        if (experiences.isEmpty()) {
            return VerifiedExperience(0, 0, 0, "0 months")
        }

        val intervals = experiences.mapNotNull { exp ->
            val start = parseYearMonth(exp.startDate) ?: return@mapNotNull null
            val end = if (exp.current || isPresentToken(exp.endDate)) {
                currentYearMonth
            } else {
                parseYearMonth(exp.endDate) ?: currentYearMonth
            }
            val normalizedEnd = maxOf(start, end)
            start to normalizedEnd
        }.sortedBy { it.first }

        if (intervals.isEmpty()) {
            return VerifiedExperience(0, 0, 0, "0 months")
        }

        val merged = mutableListOf<Pair<Int, Int>>()
        var currentStart = intervals[0].first
        var currentEnd = intervals[0].second

        for (i in 1 until intervals.size) {
            val (nextStart, nextEnd) = intervals[i]
            if (nextStart <= currentEnd + 1) {
                currentEnd = maxOf(currentEnd, nextEnd)
            } else {
                merged.add(currentStart to currentEnd)
                currentStart = nextStart
                currentEnd = nextEnd
            }
        }
        merged.add(currentStart to currentEnd)

        val totalMonths = merged.sumOf { (start, end) -> (end - start) + 1 }.coerceAtLeast(0)
        val years = totalMonths / 12
        val months = totalMonths % 12

        val label = when {
            totalMonths == 0 -> "0 months"
            years > 0 && months > 0 -> "${pluralize(years, "year")} ${pluralize(months, "month")}"
            years > 0 -> pluralize(years, "year")
            else -> pluralize(months, "month")
        }

        return VerifiedExperience(
            totalMonths = totalMonths,
            yearsPart = years,
            monthsPart = months,
            formattedLabel = label
        )
    }

    private fun pluralize(count: Int, unit: String): String =
        if (count == 1) "1 $unit" else "$count ${unit}s"

    private fun isPresentToken(raw: String): Boolean {
        val cleaned = raw.trim().lowercase(Locale.US)
        return cleaned.isEmpty() ||
            cleaned.contains("present") ||
            cleaned.contains("current") ||
            cleaned.contains("now") ||
            cleaned.contains("date")
    }

    /**
     * Converts a date string into an integer month index = year * 12 + (month - 1).
     * Supports: "YYYY-MM", "YYYY-MM-DD", "MM/YYYY", "MMM YYYY", "MMMM YYYY", "YYYY".
     */
    internal fun parseYearMonth(raw: String): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        // YYYY-MM or YYYY-MM-DD or YYYY/MM
        Regex("""(\d{4})[-/](\d{1,2})""").find(text)?.let { match ->
            val year = match.groupValues[1].toIntOrNull() ?: return@let
            val month = match.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: return@let
            return year * 12 + (month - 1)
        }

        // MM/YYYY or MM-YYYY
        Regex("""(\d{1,2})[-/](\d{4})""").find(text)?.let { match ->
            val month = match.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: return@let
            val year = match.groupValues[2].toIntOrNull() ?: return@let
            return year * 12 + (month - 1)
        }

        // MonthName YYYY (e.g. "Jan 2021", "September 2019")
        Regex("""([A-Za-z]+)\s*,?\s*(\d{4})""").find(text)?.let { match ->
            val monthStr = match.groupValues[1].lowercase(Locale.US)
            val year = match.groupValues[2].toIntOrNull() ?: return@let
            val month = monthMap[monthStr] ?: return@let
            return year * 12 + (month - 1)
        }

        // YYYY only
        Regex("""\b(19\d{2}|20\d{2})\b""").find(text)?.let { match ->
            val year = match.groupValues[1].toIntOrNull() ?: return@let
            return year * 12
        }

        return null
    }

    fun currentYearMonthInt(): Int {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0-indexed
        return year * 12 + month
    }

    fun todayIsoDate(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }
}
