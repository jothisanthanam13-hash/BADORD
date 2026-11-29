package com.example.util

import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.CourtZone
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode
import com.example.data.model.ShuttleLandingZone

data class RecognizedMistakeMatch(
    val error: BuiltInBadmintonError,
    val score: Int,
    val reason: String
)

data class MistakeDiagnosisResult(
    val primary: RecognizedMistakeMatch,
    val alternatives: List<RecognizedMistakeMatch>,
    val routeBadge: String,
    val summaryReason: String
)

/**
 * Deterministic, zero-API local Mistake Recognition Engine.
 * Evaluates the EXACT combination of where the player was standing (`standingZone`),
 * where the shuttle fell or missed (`errorZone`), and the mode (`MY_SHOT` vs `MY_SIDE`)
 * to score and rank every entry in BADORD's 87-error offline knowledge base instantaneously.
 */
object MistakeEngine {

    private data class ScenarioRule(
        val prioritizedIds: List<String>,
        val summaryReason: String,
        val preferredCategories: Set<ErrorCategory> = emptySet()
    )

    fun recognizeMistake(
        standingZone: CourtZone,
        errorZone: ShuttleLandingZone,
        landingMode: LandingMode,
        kb: List<BuiltInBadmintonError>
    ): MistakeDiagnosisResult {
        require(kb.isNotEmpty()) { "Badminton knowledge base cannot be empty." }

        val rule = resolveScenarioRule(standingZone, errorZone, landingMode)
        val priorityBoostMap: Map<String, Int> = rule.prioritizedIds
            .mapIndexed { idx, id -> id to (120 - idx * 14).coerceAtLeast(45) }
            .toMap()

        val errorCode = errorZone.code
        val fallbackErrorCode = ShuttleLandingZone.fromCourtZone(errorZone.fallbackCourtZone).code
        val standingCode = ShuttleLandingZone.fromCourtZone(standingZone).code

        val scored = kb.mapIndexed { index, item ->
            var score = 0

            // 1. Exact biomechanical (Standing + Error + Mode) scenario boost
            priorityBoostMap[item.id]?.let { score += it }

            // 2. Exact landing zone match
            if (errorCode in item.landingZones) {
                score += 28
            } else if (fallbackErrorCode in item.landingZones) {
                score += 12
            }

            // 3. Standing zone context overlap
            if (standingCode in item.landingZones) {
                score += 6
            }

            // 4. Landing mode match
            if (landingMode in item.landingModes) {
                score += 18
                if (item.landingModes.size == 1) {
                    score += 5
                }
            }

            // 5. Category preference for the scenario
            if (item.category in rule.preferredCategories) {
                score += 10
            }

            Triple(item, score, index)
        }.sortedWith(
            compareByDescending<Triple<BuiltInBadmintonError, Int, Int>> { it.second }
                .thenBy { it.third }
        )

        val topMatches = scored.take(4).map { (err, sc, _) ->
            RecognizedMistakeMatch(
                error = err,
                score = sc,
                reason = rule.summaryReason
            )
        }

        val actionVerb = if (landingMode == LandingMode.MY_SHOT) "Shot" else "Missed"
        val routeBadge = "Standing: ${standingZone.spokenLabel} → $actionVerb: ${errorZone.label}"

        return MistakeDiagnosisResult(
            primary = topMatches.first(),
            alternatives = topMatches.drop(1),
            routeBadge = routeBadge,
            summaryReason = rule.summaryReason
        )
    }

    private fun resolveScenarioRule(
        standing: CourtZone,
        error: ShuttleLandingZone,
        mode: LandingMode
    ): ScenarioRule {
        val standingRow = standing.rowIndex // 0 = Front, 1 = Mid, 2 = Rear
        val standingCol = standing.colIndex // 0 = Left, 1 = Right

        val isErrorFront = error == ShuttleLandingZone.FRONT_LEFT ||
            error == ShuttleLandingZone.FRONT_RIGHT ||
            error == ShuttleLandingZone.SHORT_SERVE
        val isErrorMid = error == ShuttleLandingZone.MID_LEFT || error == ShuttleLandingZone.MID_RIGHT
        val isErrorRear = error == ShuttleLandingZone.REAR_LEFT || error == ShuttleLandingZone.REAR_RIGHT
        val isErrorWide = error == ShuttleLandingZone.WIDE_LEFT || error == ShuttleLandingZone.WIDE_RIGHT

        val errorCol: Int? = when (error) {
            ShuttleLandingZone.FRONT_LEFT, ShuttleLandingZone.MID_LEFT, ShuttleLandingZone.REAR_LEFT, ShuttleLandingZone.WIDE_LEFT -> 0
            ShuttleLandingZone.FRONT_RIGHT, ShuttleLandingZone.MID_RIGHT, ShuttleLandingZone.REAR_RIGHT, ShuttleLandingZone.WIDE_RIGHT -> 1
            else -> null
        }
        val isOppositeSide = errorCol != null && errorCol != standingCol

        if (mode == LandingMode.MY_SIDE) {
            return when {
                // Standing Rear + Fell Front -> Slow recovery / stuck deep after overhead
                standingRow == 2 && isErrorFront -> ScenarioRule(
                    prioritizedIds = listOf("err_04", "err_08", "err_27", "err_02", "err_48", "err_73"),
                    summaryReason = "Slow recovery from rear court — stuck deep after overhead or late split-step.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.TACTICS)
                )

                // Standing Front + Fell Rear or Long Out -> Caught too close to net / poor push-off to rear
                standingRow == 0 && (isErrorRear || error == ShuttleLandingZone.LONG_OUT) -> ScenarioRule(
                    prioritizedIds = listOf("err_75", "err_72", "err_21", "err_01", "err_74", "err_79"),
                    summaryReason = "Caught too close to net — poor push-off and delayed drop-step to rear court.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.SERVE_RECEIVE)
                )

                // Standing Rear-Left + Fell Rear-Right (or vice versa) -> Heavy footwork / poor cross-court rear transition
                standingRow == 2 && isErrorRear && isOppositeSide -> ScenarioRule(
                    prioritizedIds = if (error == ShuttleLandingZone.REAR_LEFT) {
                        listOf("err_01", "err_74", "err_76", "err_04", "err_77", "err_02")
                    } else {
                        listOf("err_79", "err_74", "err_76", "err_04", "err_77", "err_02")
                    },
                    summaryReason = "Heavy footwork — slow hip pivot and cross-court rear transition.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK)
                )

                // Standing Mid + Fell Opposite Sideline / Corner -> Off-center base / late lateral lunge
                standingRow == 1 && (isOppositeSide || isErrorWide) -> ScenarioRule(
                    prioritizedIds = listOf("err_77", "err_03", "err_55", "err_78", "err_06", "err_02"),
                    summaryReason = "Off-center base positioning — late lateral lunge across court.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK)
                )

                // Standing Mid + Fell Front -> Late front burst / caught back on short drop or serve
                standingRow == 1 && isErrorFront -> ScenarioRule(
                    prioritizedIds = listOf("err_48", "err_70", "err_20", "err_43", "err_05", "err_76"),
                    summaryReason = "Late first-step burst forward from mid-court base.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.SERVE_RECEIVE)
                )

                // Standing Mid + Fell Rear -> Slow rear retreat / late backhand or forehand corner pivot
                standingRow == 1 && isErrorRear -> ScenarioRule(
                    prioritizedIds = if (error == ShuttleLandingZone.REAR_LEFT) {
                        listOf("err_01", "err_74", "err_73", "err_02", "err_07")
                    } else {
                        listOf("err_79", "err_74", "err_73", "err_07", "err_02")
                    },
                    summaryReason = "Delayed rear-corner pivot and retreat from mid-court.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK)
                )

                // Standing Rear + Error Long Out -> Misjudged baseline out-call
                standingRow == 2 && error == ShuttleLandingZone.LONG_OUT -> ScenarioRule(
                    prioritizedIds = listOf("err_84", "err_31", "err_07", "err_38"),
                    summaryReason = "Baseline trajectory misjudgment while deep in rear court.",
                    preferredCategories = setOf(ErrorCategory.TACTICS, ErrorCategory.FOOTWORK)
                )

                // Standing Rear + Fell Mid -> Slow step-in after deep overhead
                standingRow == 2 && isErrorMid -> ScenarioRule(
                    prioritizedIds = listOf("err_04", "err_08", "err_06", "err_52", "err_77"),
                    summaryReason = "Slow recovery forward to defend mid-court pace.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK)
                )

                // Standing Front + Fell Front / Short Serve -> Jammed under net or flat front lunge
                standingRow == 0 && (isErrorFront || error == ShuttleLandingZone.INTO_NET) -> ScenarioRule(
                    prioritizedIds = listOf("err_43", "err_05", "err_11", "err_24", "err_48"),
                    summaryReason = "Jammed under the net — late lunge or dropped racket head at tape.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.SHOT_QUALITY)
                )

                // Standing Front + Fell Mid -> Caught forward against flat mid-court drive
                standingRow == 0 && (isErrorMid || isErrorWide) -> ScenarioRule(
                    prioritizedIds = listOf("err_53", "err_52", "err_55", "err_75", "err_03"),
                    summaryReason = "Caught too far forward against fast mid-court counter-drive.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.SHOT_QUALITY)
                )

                // Standing Mid + Fell Same-side Mid -> Jammed body smash / flat-footed defense
                standingRow == 1 && isErrorMid -> ScenarioRule(
                    prioritizedIds = listOf("err_52", "err_06", "err_13", "err_78", "err_53"),
                    summaryReason = "Flat-footed on mid-court defense — slow grip switch or hip clear.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK, ErrorCategory.SHOT_QUALITY)
                )

                // Default MY_SIDE fallback (e.g., same-corner rear miss)
                else -> ScenarioRule(
                    prioritizedIds = listOf("err_07", "err_01", "err_79", "err_02", "err_84"),
                    summaryReason = "Late arrival or over-running past contact point in ${error.label}.",
                    preferredCategories = setOf(ErrorCategory.FOOTWORK)
                )
            }
        } else {
            // LandingMode.MY_SHOT (Unforced Shot Error)
            return when {
                // Standing Rear + Error Into the Net -> Smash or drop hit too low / late contact point
                standingRow == 2 && error == ShuttleLandingZone.INTO_NET -> ScenarioRule(
                    prioritizedIds = listOf("err_57", "err_15", "err_60", "err_63", "err_12", "err_61"),
                    summaryReason = "Smash or drop hit too low — late overhead contact point.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Rear + Error Long (Back Out) -> Clear overhit / uncontrolled wrist snap
                standingRow == 2 && error == ShuttleLandingZone.LONG_OUT -> ScenarioRule(
                    prioritizedIds = listOf("err_58", "err_65", "err_28", "err_37", "err_82", "err_34"),
                    summaryReason = "Clear overhit — uncontrolled wrist snap or flat loft under pressure.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.MENTAL)
                )

                // Standing Rear + Error Wide Left/Right -> Smash or cross-drop angled too wide
                standingRow == 2 && isErrorWide -> ScenarioRule(
                    prioritizedIds = listOf("err_64", "err_59", "err_12", "err_61", "err_85"),
                    summaryReason = "Overhead smash or cross-drop pulled wide of the sideline.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Front + Error Into the Net -> Net shot clipped tape / racket head too low
                standingRow == 0 && error == ShuttleLandingZone.INTO_NET -> ScenarioRule(
                    prioritizedIds = listOf("err_41", "err_11", "err_45", "err_44", "err_69", "err_33"),
                    summaryReason = "Net shot clipped tape — racket head dropped too low or rushed kill.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Front + Error Long (Back Out) -> Lift hit too long / too much arm swing on net lift
                standingRow == 0 && error == ShuttleLandingZone.LONG_OUT -> ScenarioRule(
                    prioritizedIds = listOf("err_87", "err_68", "err_82", "err_34", "err_37"),
                    summaryReason = "Lift hit too long — excessive arm swing instead of compact wrist lift.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Front + Error Wide Left/Right -> Cross-court net sliced wide
                standingRow == 0 && isErrorWide -> ScenarioRule(
                    prioritizedIds = listOf("err_47", "err_30", "err_71", "err_26", "err_82"),
                    summaryReason = "Cross-court net shot or push over-angled past the sideline.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.TACTICS)
                )

                // Standing Mid + Error Wide Left/Right -> Rushed drive or defense / poor racket face control
                standingRow == 1 && isErrorWide -> ScenarioRule(
                    prioritizedIds = listOf("err_54", "err_85", "err_71", "err_26", "err_37"),
                    summaryReason = "Rushed drive or defense — poor racket face control toward sideline.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.TACTICS)
                )

                // Standing Mid + Error Into the Net -> Flat drive drilled into net / late racket-up
                standingRow == 1 && error == ShuttleLandingZone.INTO_NET -> ScenarioRule(
                    prioritizedIds = listOf("err_49", "err_14", "err_53", "err_16", "err_13", "err_32"),
                    summaryReason = "Flat drive or defensive block hit into net — late racket preparation.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Mid/Front + Error Short Serve Area -> Short serve into net / rushed serve
                (standingRow == 0 || standingRow == 1) && error == ShuttleLandingZone.SHORT_SERVE -> ScenarioRule(
                    prioritizedIds = listOf("err_66", "err_18", "err_23", "err_69", "err_17", "err_24"),
                    summaryReason = "Short serve fault or rushed serve-return timing near the T.",
                    preferredCategories = setOf(ErrorCategory.SERVE_RECEIVE)
                )

                // Standing Mid + Error Long (Back Out) -> Popped drive or flick serve sailing long
                standingRow == 1 && error == ShuttleLandingZone.LONG_OUT -> ScenarioRule(
                    prioritizedIds = listOf("err_50", "err_68", "err_58", "err_65", "err_82"),
                    summaryReason = "Open racket face on mid-court drive or over-snapped flick sailing long.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.SERVE_RECEIVE)
                )

                // Standing Rear + Error Short Serve Area -> Fast cut-drop or short clear falling early
                standingRow == 2 && error == ShuttleLandingZone.SHORT_SERVE -> ScenarioRule(
                    prioritizedIds = listOf("err_60", "err_09", "err_10", "err_63"),
                    summaryReason = "Drop or half-clear lacked depth and fell short near the front service line.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY)
                )

                // Standing Rear + In-Court Mid -> Short clear / weak transition
                standingRow == 2 && isErrorMid -> ScenarioRule(
                    prioritizedIds = listOf("err_10", "err_62", "err_29", "err_80", "err_67"),
                    summaryReason = "Clear lacked length and sat up short in mid-court.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.TACTICS)
                )

                // Standing Front + In-Court Front -> Popped net drop / predictable straight net
                standingRow == 0 && (error == ShuttleLandingZone.FRONT_LEFT || error == ShuttleLandingZone.FRONT_RIGHT) -> ScenarioRule(
                    prioritizedIds = listOf("err_09", "err_42", "err_46", "err_16", "err_30"),
                    summaryReason = "Tight net shot popped up or became predictable at the tape.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.TACTICS)
                )

                // Standing Front + In-Court Mid/Rear -> Weak lift straight to smasher
                standingRow == 0 && (isErrorMid || isErrorRear) -> ScenarioRule(
                    prioritizedIds = listOf("err_80", "err_25", "err_22", "err_81", "err_51"),
                    summaryReason = "Net lift lacked depth or angle, feeding opponent's overhead attack.",
                    preferredCategories = setOf(ErrorCategory.TACTICS, ErrorCategory.SHOT_QUALITY)
                )

                // Default MY_SHOT fallback (mid-court in-court shot errors)
                else -> ScenarioRule(
                    prioritizedIds = listOf("err_50", "err_51", "err_29", "err_16", "err_80", "err_10"),
                    summaryReason = "Shot quality breakdown from ${standing.spokenLabel} targeting ${error.label}.",
                    preferredCategories = setOf(ErrorCategory.SHOT_QUALITY, ErrorCategory.TACTICS)
                )
            }
        }
    }
}
