package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ExerciseMode(val label: String) {
    REPS("Reps"),
    TIMED("Seconds");

    companion object {
        fun fromName(raw: String): ExerciseMode =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: REPS
    }
}

data class WorkoutExercise(
    val id: String = "ex_${UUID.randomUUID()}",
    val name: String,
    val sets: Int,
    val mode: ExerciseMode,
    val targetValue: Int, // reps count when REPS, duration seconds when TIMED
    val restSeconds: Int,
    val formCue: String
) {
    val targetDisplay: String
        get() = when (mode) {
            ExerciseMode.REPS -> "$sets × $targetValue reps"
            ExerciseMode.TIMED -> "$sets × ${targetValue}s"
        }

    val singleSetLabel: String
        get() = when (mode) {
            ExerciseMode.REPS -> "$targetValue REPS"
            ExerciseMode.TIMED -> "${targetValue}s"
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("sets", sets)
        put("mode", mode.name)
        put("targetValue", targetValue)
        put("restSeconds", restSeconds)
        put("formCue", formCue)
    }

    companion object {
        fun fromJson(obj: JSONObject): WorkoutExercise? {
            val name = obj.optString("name").trim()
            if (name.isEmpty()) return null
            return WorkoutExercise(
                id = obj.optString("id").takeIf { it.isNotBlank() } ?: "ex_${UUID.randomUUID()}",
                name = name,
                sets = obj.optInt("sets", 3).coerceIn(1, 12),
                mode = ExerciseMode.fromName(obj.optString("mode", "REPS")),
                targetValue = obj.optInt("targetValue", 12).coerceIn(1, 600),
                restSeconds = obj.optInt("restSeconds", 30).coerceIn(0, 300),
                formCue = obj.optString("formCue", "").trim()
            )
        }

        fun listToJsonString(exercises: List<WorkoutExercise>): String =
            JSONArray().apply {
                exercises.forEach { put(it.toJson()) }
            }.toString()

        fun listFromJsonString(raw: String): List<WorkoutExercise> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { fromJson(it) }?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }
}

data class WorkoutRoutine(
    val id: String,
    val name: String,
    val focusTag: String,
    val summary: String,
    val exercises: List<WorkoutExercise>,
    val isBuiltIn: Boolean,
    val updatedAt: Long = 0L
) {
    val totalSets: Int get() = exercises.sumOf { it.sets }

    val estimatedMinutes: Int
        get() {
            val seconds = exercises.sumOf { ex ->
                val workSec = if (ex.mode == ExerciseMode.TIMED) ex.targetValue else (ex.targetValue * 2).coerceIn(15, 45)
                ex.sets * (workSec + ex.restSeconds)
            }
            return ((seconds + 59) / 60).coerceAtLeast(3)
        }
}

@Entity(tableName = "custom_workouts")
data class CustomWorkoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val focusTag: String,
    val exercisesJson: String,
    val updatedAt: Long
) {
    fun toDomain(): WorkoutRoutine {
        val parsedExercises = WorkoutExercise.listFromJsonString(exercisesJson)
        return WorkoutRoutine(
            id = id,
            name = name,
            focusTag = focusTag.ifBlank { "Custom" },
            summary = "Custom routine · ${parsedExercises.size} exercises",
            exercises = parsedExercises,
            isBuiltIn = false,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(routine: WorkoutRoutine): CustomWorkoutEntity = CustomWorkoutEntity(
            id = routine.id.ifBlank { "cw_${UUID.randomUUID()}" },
            name = routine.name.trim(),
            focusTag = routine.focusTag.trim().ifEmpty { "Custom" },
            exercisesJson = WorkoutExercise.listToJsonString(routine.exercises),
            updatedAt = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val routineName: String,
    val focusTag: String,
    val dateIso: String, // yyyy-MM-dd
    val durationSeconds: Int,
    val effortRating: Int, // 1..5
    val completedSets: Int,
    val totalSets: Int,
    val completedAt: Long
)
