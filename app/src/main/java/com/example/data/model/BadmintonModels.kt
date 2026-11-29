package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CourtZone(
    val code: String,
    val label: String,
    val spokenLabel: String,
    val rowIndex: Int, // 0 = Front (near net), 1 = Mid, 2 = Rear (baseline)
    val colIndex: Int  // 0 = Left, 1 = Right
) {
    FRONT_L("FRONT_L", "Front-L", "Front-Left", 0, 0),
    FRONT_R("FRONT_R", "Front-R", "Front-Right", 0, 1),
    MID_L("MID_L", "Mid-L", "Mid-Left", 1, 0),
    MID_R("MID_R", "Mid-R", "Mid-Right", 1, 1),
    REAR_L("REAR_L", "Rear-L", "Rear-Left", 2, 0),
    REAR_R("REAR_R", "Rear-R", "Rear-Right", 2, 1);

    companion object {
        fun fromCode(code: String): CourtZone =
            entries.firstOrNull { it.code == code || it.label.equals(code, ignoreCase = true) } ?: MID_L

        fun fromNormalizedPosition(nx: Float, ny: Float): CourtZone {
            val col = if (nx < 0.5f) 0 else 1
            val row = when {
                ny < 0.333f -> 0
                ny < 0.666f -> 1
                else -> 2
            }
            return entries.first { it.rowIndex == row && it.colIndex == col }
        }
    }
}

enum class LandingMode(
    val code: String,
    val label: String,
    val shortLabel: String
) {
    MY_SHOT("my-shot", "My Shot Landed", "Unforced Error"),
    MY_SIDE("my-side", "Shuttle Fell On My Side", "Missed Recovery");

    companion object {
        fun fromCode(raw: String?): LandingMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: MY_SIDE
    }
}

enum class ShuttleLandingZone(
    val code: String,
    val label: String,
    val shortLabel: String,
    val isBoundary: Boolean,
    val fallbackCourtZone: CourtZone,
    val defaultPinX: Float,
    val defaultPinY: Float,
    val defaultCourtX: Float,
    val defaultCourtY: Float
) {
    // 6 Inside Court Zones
    FRONT_LEFT("front-left", "Front-Left", "Front-L", false, CourtZone.FRONT_L, 0.25f, 0.16f, 0.25f, 0.16f),
    FRONT_RIGHT("front-right", "Front-Right", "Front-R", false, CourtZone.FRONT_R, 0.75f, 0.16f, 0.75f, 0.16f),
    MID_LEFT("mid-left", "Mid-Left", "Mid-L", false, CourtZone.MID_L, 0.25f, 0.50f, 0.25f, 0.50f),
    MID_RIGHT("mid-right", "Mid-Right", "Mid-R", false, CourtZone.MID_R, 0.75f, 0.50f, 0.75f, 0.50f),
    REAR_LEFT("rear-left", "Rear-Left", "Rear-L", false, CourtZone.REAR_L, 0.25f, 0.83f, 0.25f, 0.83f),
    REAR_RIGHT("rear-right", "Rear-Right", "Rear-R", false, CourtZone.REAR_R, 0.75f, 0.83f, 0.75f, 0.83f),

    // 5 Clickable Error Boundary Zones
    INTO_NET("into-net", "Into the Net", "Into Net", true, CourtZone.FRONT_L, 0.50f, -0.06f, 0.50f, 0.05f),
    SHORT_SERVE("short-serve", "Short Serve Area", "Short Serve", true, CourtZone.FRONT_R, 0.50f, 0.30f, 0.50f, 0.30f),
    WIDE_LEFT("wide-left", "Wide Left", "Wide Left", true, CourtZone.MID_L, -0.09f, 0.50f, 0.05f, 0.50f),
    WIDE_RIGHT("wide-right", "Wide Right", "Wide Right", true, CourtZone.MID_R, 1.09f, 0.50f, 0.95f, 0.50f),
    LONG_OUT("long-out", "Long (Back Out)", "Long Out", true, CourtZone.REAR_L, 0.50f, 1.07f, 0.50f, 0.95f);

    companion object {
        val insideCourtZones: List<ShuttleLandingZone> = listOf(
            FRONT_LEFT, FRONT_RIGHT, MID_LEFT, MID_RIGHT, REAR_LEFT, REAR_RIGHT
        )

        val boundaryErrorZones: List<ShuttleLandingZone> = listOf(
            INTO_NET, SHORT_SERVE, WIDE_LEFT, WIDE_RIGHT, LONG_OUT
        )

        fun fromCourtZone(zone: CourtZone): ShuttleLandingZone = when (zone) {
            CourtZone.FRONT_L -> FRONT_LEFT
            CourtZone.FRONT_R -> FRONT_RIGHT
            CourtZone.MID_L -> MID_LEFT
            CourtZone.MID_R -> MID_RIGHT
            CourtZone.REAR_L -> REAR_LEFT
            CourtZone.REAR_R -> REAR_RIGHT
        }

        fun fromCode(raw: String?, fallback: CourtZone = CourtZone.MID_L): ShuttleLandingZone {
            if (raw.isNullOrBlank()) return fromCourtZone(fallback)
            return entries.firstOrNull {
                it.code.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true) ||
                    it.name.equals(raw.trim(), ignoreCase = true)
            } ?: fromCourtZone(fallback)
        }
    }
}

enum class MatchPhase(val code: String, val label: String) {
    START("START", "Start"),
    MID_GAME("MID_GAME", "Mid-Game"),
    END_GAME("END_GAME", "End-Game"),
    SET_3("SET_3", "Set 3");

    companion object {
        fun fromCode(code: String): MatchPhase =
            entries.firstOrNull { it.code == code || it.label.equals(code, ignoreCase = true) } ?: MID_GAME
    }
}

enum class ErrorCategory(val label: String) {
    ALL("All"),
    FOOTWORK("Footwork"),
    SHOT_QUALITY("Shot Quality"),
    SERVE_RECEIVE("Serve/Receive"),
    TACTICS("Tactics"),
    MENTAL("Mental");

    companion object {
        val selectableFocusAreas: List<ErrorCategory> = listOf(
            FOOTWORK, SHOT_QUALITY, SERVE_RECEIVE, TACTICS, MENTAL
        )

        fun fromNameOrNull(raw: String): ErrorCategory? =
            selectableFocusAreas.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class DiarySessionType(val label: String) {
    PRACTICE("Practice"),
    MATCH("Match"),
    SOLO_DRILLS("Solo Drills"),
    TOURNAMENT("Tournament"),
    REST_DAY("Rest Day");

    companion object {
        fun fromName(raw: String): DiarySessionType =
            entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true)
            } ?: PRACTICE
    }
}

enum class DominantHand(val label: String) {
    RIGHT("Right"),
    LEFT("Left");

    companion object {
        fun fromName(raw: String): DominantHand =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RIGHT
    }
}

enum class PrimaryFormat(val label: String) {
    SINGLES("Singles"),
    DOUBLES("Doubles"),
    BOTH("Both");

    companion object {
        fun fromName(raw: String): PrimaryFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SINGLES
    }
}

enum class SkillLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromName(raw: String): SkillLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INTERMEDIATE
    }
}

data class PlayerProfile(
    val name: String = "",
    val dominantHand: DominantHand = DominantHand.RIGHT,
    val primaryFormat: PrimaryFormat = PrimaryFormat.SINGLES,
    val skillLevel: SkillLevel = SkillLevel.INTERMEDIATE,
    val focusAreas: List<ErrorCategory> = listOf(ErrorCategory.FOOTWORK),
    val weeklyGoalDays: Int = 4
) {
    val displayName: String get() = name.trim().ifEmpty { "Player" }
}

enum class StatsTimeRange(val label: String, val days: Int?) {
    DAYS_7("7D", 7),
    DAYS_30("30D", 30),
    ALL_TIME("All Time", null)
}

data class BuiltInBadmintonError(
    val id: String,
    val title: String,
    val category: ErrorCategory,
    val cue: String, // Short 3-word reminder cue
    val drill: String, // 5-minute home drill
    val reps: String, // Practice reps
    val landingZones: List<String> = emptyList(), // ShuttleLandingZone codes
    val landingModes: Set<LandingMode> = setOf(LandingMode.MY_SHOT, LandingMode.MY_SIDE)
)

@Entity(tableName = "mistake_entries")
data class MistakeEntryEntity(
    @PrimaryKey val id: String,
    val errorId: String?, // Built-in catalog ID or null for custom
    val title: String,
    val cue: String,
    val drill: String,
    val reps: String,
    val zoneCode: String,
    val tapX: Float, // Normalized 0f..1f across court width
    val tapY: Float, // Normalized 0f..1f across court depth (0 = net, 1 = baseline)
    val energyLevel: Int, // 1..5
    val opponentPlaystyle: String,
    val matchPhase: String,
    val isPinned: Boolean,
    val cleanSessions: Int, // 0..5, reaching 5 moves to Mastered
    val isMastered: Boolean,
    val isDemo: Boolean,
    val createdAt: Long,
    val masteredAt: Long? = null,
    val notes: String = "",
    val shuttleLandingZone: String = "",
    val landingMode: String = LandingMode.MY_SIDE.code,
    val playerStandingZone: String = "",
    val playerStandingX: Float = -1f,
    val playerStandingY: Float = -1f
) {
    val zone: CourtZone get() = CourtZone.fromCode(zoneCode)
    val phase: MatchPhase get() = MatchPhase.fromCode(matchPhase)
    val landingZone: ShuttleLandingZone get() = ShuttleLandingZone.fromCode(shuttleLandingZone, zone)
    val mode: LandingMode get() = LandingMode.fromCode(landingMode)
    val standingZone: CourtZone? get() = playerStandingZone.takeIf { it.isNotBlank() }?.let { CourtZone.fromCode(it) }
    val hasStandingPoint: Boolean get() = playerStandingX in 0f..1f && playerStandingY in 0f..1f
}

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val dateIso: String, // yyyy-MM-dd
    val sessionType: String, // DiarySessionType.name
    val workedWell: String,
    val tomorrowTakeaway: String,
    val body: String,
    val isDemo: Boolean,
    val updatedAt: Long
) {
    val type: DiarySessionType get() = DiarySessionType.fromName(sessionType)

    val wordCount: Int
        get() = body.trim().split(Regex("""\s+""")).count { it.isNotBlank() }

    val previewText: String
        get() = body.trim().ifEmpty {
            listOf(workedWell.trim(), tomorrowTakeaway.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
        }.ifEmpty { "No journal notes written." }
}

data class DayStreakStatus(
    val isoDate: String,
    val shortDayLabel: String, // e.g., "M", "T", "W"
    val fullDayLabel: String,  // e.g., "Mon"
    val isCompleted: Boolean,
    val isToday: Boolean
)

data class PreloadedDrill(
    val entryId: String,
    val title: String,
    val cue: String,
    val drill: String,
    val reps: String,
    val zoneLabel: String
)

data class DailyRepItem(
    val key: String,
    val displayText: String,
    val totalAmount: Int,
    val unit: String,
    val exerciseName: String,
    val sourceCount: Int,
    val sourceTitles: List<String>,
    val isChecked: Boolean
)

enum class DrillTimerPhase(val label: String) {
    IDLE("READY"),
    COUNTDOWN("GET READY"),
    WORK("WORK"),
    REST("REST"),
    COMPLETE("COMPLETE")
}

data class FormOverlayLine(
    val startX: Float, // Normalized 0f..1f relative to video overlay size
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorIndex: Int = 0 // 0 = Electric Blue, 1 = Crisp White, 2 = Red
)
