package com.example.util

import com.example.data.model.DailyRepItem
import com.example.data.model.MistakeEntryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Automatically parses and combines practice reps from today's logged mistakes
 * into a unified, checkable home-workout checklist.
 *
 * Examples:
 * - Two entries with "3 × 15 shadow split-steps" -> "90 shadow split-steps"
 * - "4 × 45s wall drives" -> "180s wall drives"
 * - "40 low serves · 10 flicks" -> "40 low serves" and "10 flicks"
 */
object PracticeRepsAggregator {

    private val setsTimesCountRegex = Regex(
        pattern = """^(\d+)\s*[×xX*]\s*(\d+)(s|sec|min)?\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )
    private val plainCountRegex = Regex(
        pattern = """^(\d+)(s|sec|min)?\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private data class Accumulator(
        val key: String,
        var totalAmount: Int,
        val unit: String, // "", "s", "min"
        val exerciseLabel: String,
        val sourceTitles: LinkedHashSet<String> = linkedSetOf()
    )

    fun todayIsoDate(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun aggregateTodayReps(
        allEntries: List<MistakeEntryEntity>,
        checkedKeys: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyRepItem> {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = formatter.format(Date(nowMillis))

        val todayEntries = allEntries.filter { entry ->
            formatter.format(Date(entry.createdAt)) == today && entry.reps.isNotBlank()
        }
        if (todayEntries.isEmpty()) return emptyList()

        val accumulators = LinkedHashMap<String, Accumulator>()

        todayEntries.forEach { entry ->
            val segments = entry.reps
                .split("·", "+", ",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            segments.forEach { rawSegment ->
                // Skip standalone duration prefixes like "5 min" when accompanied by actual rep segments
                if (segments.size > 1 && rawSegment.matches(Regex("""^\d+\s*min$""", RegexOption.IGNORE_CASE))) {
                    return@forEach
                }

                val parsed = parseSegment(rawSegment)
                val normalizedExercise = parsed.exercise.lowercase(Locale.US).replace(Regex("""\s+"""), " ").trim()
                val key = "${parsed.unit}|$normalizedExercise"

                val existing = accumulators[key]
                if (existing != null) {
                    existing.totalAmount += parsed.amount
                    existing.sourceTitles.add(entry.title)
                } else {
                    accumulators[key] = Accumulator(
                        key = key,
                        totalAmount = parsed.amount,
                        unit = parsed.unit,
                        exerciseLabel = parsed.exercise.trim(),
                        sourceTitles = linkedSetOf(entry.title)
                    )
                }
            }
        }

        return accumulators.values.map { acc ->
            val formattedTotal = when (acc.unit) {
                "s" -> {
                    if (acc.totalAmount >= 60 && acc.totalAmount % 60 == 0) {
                        "${acc.totalAmount / 60} min"
                    } else {
                        "${acc.totalAmount}s"
                    }
                }
                "min" -> "${acc.totalAmount} min"
                else -> "${acc.totalAmount}"
            }
            DailyRepItem(
                key = acc.key,
                displayText = "$formattedTotal ${acc.exerciseLabel}",
                totalAmount = acc.totalAmount,
                unit = acc.unit,
                exerciseName = acc.exerciseLabel,
                sourceCount = acc.sourceTitles.size,
                sourceTitles = acc.sourceTitles.toList(),
                isChecked = checkedKeys.contains(acc.key)
            )
        }
    }

    private data class ParsedRep(
        val amount: Int,
        val unit: String,
        val exercise: String
    )

    private fun parseSegment(segment: String): ParsedRep {
        setsTimesCountRegex.matchEntire(segment)?.let { match ->
            val sets = match.groupValues[1].toIntOrNull() ?: 1
            val perSet = match.groupValues[2].toIntOrNull() ?: 1
            val unitRaw = match.groupValues[3].lowercase(Locale.US)
            val unit = when (unitRaw) {
                "s", "sec" -> "s"
                "min" -> "min"
                else -> ""
            }
            val exercise = match.groupValues[4].trim()
            return ParsedRep(amount = sets * perSet, unit = unit, exercise = exercise)
        }

        plainCountRegex.matchEntire(segment)?.let { match ->
            val amount = match.groupValues[1].toIntOrNull() ?: 1
            val unitRaw = match.groupValues[2].lowercase(Locale.US)
            val unit = when (unitRaw) {
                "s", "sec" -> "s"
                "min" -> "min"
                else -> ""
            }
            val exercise = match.groupValues[3].trim()
            return ParsedRep(amount = amount, unit = unit, exercise = exercise)
        }

        return ParsedRep(amount = 1, unit = "", exercise = segment)
    }
}
