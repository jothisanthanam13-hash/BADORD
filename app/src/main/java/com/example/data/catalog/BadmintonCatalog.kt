package com.example.data.catalog

import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.CourtZone
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode
import com.example.data.model.MatchPhase
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.ShuttleLandingZone

object BadmintonCatalog {

    private val MY_SHOT = setOf(LandingMode.MY_SHOT)
    private val MY_SIDE = setOf(LandingMode.MY_SIDE)
    private val BOTH = setOf(LandingMode.MY_SHOT, LandingMode.MY_SIDE)

    val opponentPlaystyles: List<String> = listOf(
        "Aggressive Smasher",
        "Net Tactician",
        "Counter-Puncher",
        "Deceptive / Hold",
        "High-Pace Runner",
        "Defensive Wall"
    )

    /**
     * Original 40 realistic badminton errors (err_01 .. err_40), each now mapped
     * to exact `landingZones` and `landingModes` for court-tap auto-recognition.
     */
    private val coreErrors: List<BuiltInBadmintonError> = listOf(
        // --- FOOTWORK (8) ---
        BuiltInBadmintonError(
            id = "err_01",
            title = "Late Footwork to Rear Backhand",
            category = ErrorCategory.FOOTWORK,
            cue = "Split. Pivot. Reach.",
            drill = "5-min shadow footwork: explode from center base with a sharp split-step, open the backhand hip, chassé twice to the rear-left corner, swing high, and scissor-kick back to center.",
            reps = "3 × 15 shadow split-steps",
            landingZones = listOf("rear-left", "mid-left"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_02",
            title = "Failing to Split-Step on Contact",
            category = ErrorCategory.FOOTWORK,
            cue = "Time Your Split",
            drill = "5-min metronome split-step drill: hop 5 cm widening feet right as opponent strikes, then push explosively toward one of 4 corners without heel-strike lag.",
            reps = "3 × 15 shadow split-steps",
            landingZones = listOf("front-left", "front-right", "mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_03",
            title = "Crossing Feet on Side Lunge",
            category = ErrorCategory.FOOTWORK,
            cue = "Chasse Not Cross",
            drill = "5-min lateral defense glide: mark two points 2.5m apart, glide sideways using a quick chassé step + wide lunge without ever letting ankles cross.",
            reps = "3 × 20 lateral chasses",
            landingZones = listOf("mid-left", "mid-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_04",
            title = "Slow Return to Base Position",
            category = ErrorCategory.FOOTWORK,
            cue = "Sprint Back Center",
            drill = "5-min 6-corner star touch: place 6 markers on the floor, sprint out to touch each corner with racket hand and snap back immediately to the center mark.",
            reps = "4 × 15 star-touch recoveries",
            landingZones = listOf("front-left", "front-right", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_05",
            title = "Heavy Heel Landing at Net Lunge",
            category = ErrorCategory.FOOTWORK,
            cue = "Roll Heel Toe",
            drill = "5-min controlled front-lunge drill: point racket-foot toes straight toward the corner, land smoothly heel-to-toe with knee aligned over ankle, then push straight back.",
            reps = "3 × 20 front lunges",
            landingZones = listOf("front-left", "front-right", "short-serve"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_06",
            title = "Standing Flat-Footed on Defense",
            category = ErrorCategory.FOOTWORK,
            cue = "Low Base Ready",
            drill = "5-min defensive bounce stance: drop knees into an athletic squat, stay on balls of feet, racket at chest height in backhand grip, reacting to imaginary body smashes.",
            reps = "4 × 45s low-base holds",
            landingZones = listOf("mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_07",
            title = "Over-Running Past the Shuttle",
            category = ErrorCategory.FOOTWORK,
            cue = "Brake Before Swing",
            drill = "5-min deceleration shadow: take two explosive steps toward rear-right, plant the rear foot cleanly with a slight knee bend to brake momentum before swinging.",
            reps = "3 × 15 rear-corner stops",
            landingZones = listOf("rear-right", "rear-left", "long-out"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_08",
            title = "Skipping Scissor-Kick Recovery",
            category = ErrorCategory.FOOTWORK,
            cue = "Kick Through Swing",
            drill = "5-min scissor-kick rotation drill: practice rotating hips mid-air on overhead shadow strokes so your non-racket foot lands behind and springs you straight forward.",
            reps = "3 × 15 scissor-kick swings",
            landingZones = listOf("rear-left", "rear-right", "front-left", "front-right"),
            landingModes = MY_SIDE
        ),

        // --- SHOT QUALITY (8) ---
        BuiltInBadmintonError(
            id = "err_09",
            title = "Popping Up Net Drops",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Soft Wrist Net",
            drill = "5-min shuttle cushion drill: relax fingers to 30% tension, extend racket arm early in front of your body, and gently tumble a shuttle straight up 15 cm off the strings.",
            reps = "60 soft net touches",
            landingZones = listOf("front-left", "front-right", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_10",
            title = "Hitting Clears Too Short",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "High Contact Clear",
            drill = "5-min wall pronation shadow: stand sideways, track high contact above shoulder with non-racket arm, and snap forearm smoothly through impact without dropping elbow.",
            reps = "4 × 20 pronation swings",
            landingZones = listOf("mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_11",
            title = "Dropping Racket Head at Net",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Racket Up Always",
            drill = "5-min mirror ready-stance lunge: lunge forward onto your racket leg while keeping the racket head strictly above tape height before your front heel touches down.",
            reps = "3 × 20 front lunges",
            landingZones = listOf("front-left", "front-right", "into-net"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_12",
            title = "Over-Swinging Smash Recovery",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Recover After Smash",
            drill = "5-min compact whip-smash drill: hit 70% power forearm-snap shadow smashes with crisp finger squeeze (no wild arm swing) and recoil instantly to ready stance.",
            reps = "3 × 15 compact smash swings",
            landingZones = listOf("into-net", "wide-left", "wide-right", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_13",
            title = "Slow Forehand-to-Backhand Grip Switch",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Thumb Up Backhand",
            drill = "5-min rapid grip-rolling drill: hold racket in front of chest, roll handle cleanly with fingers between V-forehand and flat-thumb backhand while bouncing on toes.",
            reps = "100 rapid grip switches",
            landingZones = listOf("mid-left", "mid-right", "into-net"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_14",
            title = "Weak Mid-Court Drive Intercept",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Punch Flat Drive",
            drill = "5-min wall drive rapid-fire: stand 1.5m from a flat wall and rally fast flat drives using short finger-squeeze punches with a compact elbow in front of your ribs.",
            reps = "4 × 45s wall drives",
            landingZones = listOf("mid-left", "mid-right", "into-net"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_15",
            title = "Low Contact Point on Overhead",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Hit At Peak",
            drill = "5-min high-reach shuttle toss: toss a shuttle overhead with your non-racket hand and tap it at maximum arm extension slightly in front of your forehead.",
            reps = "3 × 20 peak overhead taps",
            landingZones = listOf("into-net", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_16",
            title = "Tense Grip on Defensive Soft Block",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Relax Grip Block",
            drill = "5-min finger-cushion drop drill: hold handle loosely with thumb/index pinch, absorb imaginary smash pace by letting fingers soften 1 cm on contact.",
            reps = "3 × 25 soft block cushions",
            landingZones = listOf("front-left", "front-right", "into-net", "mid-left", "mid-right"),
            landingModes = MY_SHOT
        ),

        // --- SERVE / RECEIVE (8) ---
        BuiltInBadmintonError(
            id = "err_17",
            title = "Predictable High Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Tight Low Serve",
            drill = "5-min backhand thumb-push practice: stand in front of a taped target strip at net height (1.55m), use pure thumb pressure and short pendulum stroke with zero backswing.",
            reps = "40 low serves · 10 flick serves",
            landingZones = listOf("short-serve", "mid-left", "mid-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_18",
            title = "Serving Short Into the Net Tape",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Push Through Tape",
            drill = "5-min smooth follow-through serve: hold shuttle tilted slightly toward strings and guide the thumb push cleanly upward 10 cm past contact without stabbing.",
            reps = "40 low serves",
            landingZones = listOf("into-net", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_19",
            title = "Telegraphing Backhand Flick Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Same Setup Flick",
            drill = "5-min identical-setup drill: alternate 3 low serves and 1 flick serve using the exact same elbow height and pause, adding snap only in the final 5 cm.",
            reps = "30 low serves · 15 flick serves",
            landingZones = listOf("short-serve", "long-out", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_20",
            title = "Standing Too Far Back on Receive",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Toe The Line",
            drill = "5-min aggressive receive stance: place front toes 15 cm behind an imaginary short-service line, racket head above net height, weight 65% forward ready to pounce.",
            reps = "3 × 15 receive pounces",
            landingZones = listOf("short-serve", "front-left", "front-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_21",
            title = "Lunging Blindly at Flick Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Watch Server Wrist",
            drill = "5-min receive reaction drill: hold aggressive front stance, practice a quick drop-step back with non-racket foot the instant you visualize a sudden wrist snap.",
            reps = "3 × 15 flick drop-steps",
            landingZones = listOf("rear-left", "rear-right", "short-serve"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_22",
            title = "Lifting Every Short Serve High",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Push Mid Channels",
            drill = "5-min flat receive push shadow: take the imaginary low serve early at tape height and punch a compact flat push toward the mid-court tramlines instead of lifting.",
            reps = "3 × 20 receive flat pushes",
            landingZones = listOf("short-serve", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_23",
            title = "Rushing Serve Before Ready",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Breathe Check Target",
            drill = "5-min pre-serve ritual: step to the T, exhale slowly for 2 seconds, lock eyes on the exact target corner, hold shuttle still for 1 second, then serve.",
            reps = "25 serve routine reps",
            landingZones = listOf("short-serve", "into-net", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_24",
            title = "Dropping Racket on Return of Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "High Racket Receive",
            drill = "5-min wall receive shadow: keep racket tip pointed directly at opponent's shuttle hand during setup so your first strike is purely forward with zero backswing.",
            reps = "3 × 20 high-racket receives",
            landingZones = listOf("short-serve", "front-left", "front-right", "into-net"),
            landingModes = BOTH
        ),

        // --- TACTICS (8) ---
        BuiltInBadmintonError(
            id = "err_25",
            title = "Lifting Straight to Opponent Forehand",
            category = ErrorCategory.TACTICS,
            cue = "Lift Cross Deep",
            drill = "5-min corner target visualization: lunge to front-right, pause 0.2s, then snap wrist diagonally toward opponent's deep rear-left backhand corner.",
            reps = "3 × 15 directional lifts",
            landingZones = listOf("rear-right", "mid-right", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_26",
            title = "Rushing the Third-Shot Kill",
            category = ErrorCategory.TACTICS,
            cue = "Patience Build Rally",
            drill = "5-min 3-shot sequence shadow: rehearse Serve -> Controlled Push -> High-Percentage Drop before committing to a kill, exhaling steadily between shots.",
            reps = "3 × 12 rally patterns",
            landingZones = listOf("into-net", "wide-left", "wide-right", "long-out"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_27",
            title = "Leaving Front Court Uncovered After Drop",
            category = ErrorCategory.TACTICS,
            cue = "Follow Drop Forward",
            drill = "5-min drop-and-creep shadow: execute a rear-court drop, land forward, and immediately take two crisp steps toward mid-front expecting a tight net reply.",
            reps = "3 × 15 drop-to-net runs",
            landingZones = listOf("front-left", "front-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_28",
            title = "Smashing Every Lift at Full Power",
            category = ErrorCategory.TACTICS,
            cue = "Steep Over Hard",
            drill = "5-min pace-variation shadow: alternate 1 steep 65% stick-smash, 1 fast cut-drop, and 1 punch clear from the same overhead preparation to break opponent rhythm.",
            reps = "3 × 15 variation swings",
            landingZones = listOf("into-net", "long-out", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_29",
            title = "Playing Straight Down the Middle",
            category = ErrorCategory.TACTICS,
            cue = "Hit Four Corners",
            drill = "5-min 4-corner pattern shadow: visualize stretching your opponent diagonally from front-left to rear-right, aiming strictly inside the outer 60 cm channels.",
            reps = "3 × 12 diagonal patterns",
            landingZones = listOf("mid-left", "mid-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_30",
            title = "Telegraphing Cross-Court Net Shot",
            category = ErrorCategory.TACTICS,
            cue = "Hold Then Flick",
            drill = "5-min deception pause drill: approach the net with identical straight-drop body angle, freeze racket face for a beat, then slice cleanly across at the last millisecond.",
            reps = "3 × 16 hold-and-slice reps",
            landingZones = listOf("front-left", "front-right", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_31",
            title = "Misjudging Baseline Out-Calls",
            category = ErrorCategory.TACTICS,
            cue = "Watch Shuttle Drop",
            drill = "5-min posture & eye-tracking cue: hold back-line foot reference in peripheral vision while watching the shuttle's vertical drop angle instead of panicking early.",
            reps = "20 baseline call checks",
            landingZones = listOf("long-out", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_32",
            title = "Stuck in Attacking Flat Rally vs Counter-Puncher",
            category = ErrorCategory.TACTICS,
            cue = "Change Pace High",
            drill = "5-min pace-reset shadow: simulate 3 fast flat mid-court drives followed by 1 high defensive reset clear to buy 2 seconds and reclaim center base.",
            reps = "3 × 15 drive-to-reset sets",
            landingZones = listOf("mid-left", "mid-right", "into-net"),
            landingModes = BOTH
        ),

        // --- MENTAL (8) ---
        BuiltInBadmintonError(
            id = "err_33",
            title = "Tilting After Unforced Net Error",
            category = ErrorCategory.MENTAL,
            cue = "Flush Next Point",
            drill = "5-min 10-second reset rehearsal: turn away from net, adjust strings, take one 4-second inhale + 6-second exhale, and state your next single tactical cue.",
            reps = "10 mental reset cycles",
            landingZones = listOf("into-net", "front-left", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_34",
            title = "Tightening Up at 19-19 Deuce",
            category = ErrorCategory.MENTAL,
            cue = "Loose Shoulders Swing",
            drill = "5-min high-pressure visualization: drop both shoulders away from ears, shake out racket hand, and rehearse two confident full-swing shadow points at 19-19.",
            reps = "10 pressure point reps",
            landingZones = listOf("into-net", "long-out", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_35",
            title = "Losing Focus After Winning Set 1",
            category = ErrorCategory.MENTAL,
            cue = "Start Zero Zero",
            drill = "5-min interval reset routine: simulate walking out for Set 2 with high knee bounces, sharp split-step hops, and committing to winning the first 3 points cleanly.",
            reps = "3 × 15 shadow split-steps",
            landingZones = listOf("front-left", "front-right", "mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_36",
            title = "Rushing Between Points When Down",
            category = ErrorCategory.MENTAL,
            cue = "Own The Tempo",
            drill = "5-min paced walk-back drill: after an imaginary lost rally, walk slowly to towel spot, breathe in 4s / out 6s, and step back to the T only when heart rate settles.",
            reps = "10 tempo breath cycles",
            landingZones = listOf("into-net", "short-serve", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_37",
            title = "Second-Guessing Shot Mid-Swing",
            category = ErrorCategory.MENTAL,
            cue = "Commit One Shot",
            drill = "5-min call-and-commit shadow: call out 'Clear', 'Drop', or 'Smash' out loud before your split-step finishes, then execute with 100% committed follow-through.",
            reps = "3 × 15 committed swings",
            landingZones = listOf("into-net", "long-out", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_38",
            title = "Holding Breath During Long Rallies",
            category = ErrorCategory.MENTAL,
            cue = "Exhale On Strike",
            drill = "5-min rhythmic exhale shadow: pair every single overhead and lunge stroke with a sharp audible exhale through the mouth to keep muscles oxygenated in Set 3.",
            reps = "3 × 20 exhale swings",
            landingZones = listOf("rear-left", "rear-right", "long-out"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_39",
            title = "Playing Passive When Leading 18-13",
            category = ErrorCategory.MENTAL,
            cue = "Keep Attacking Lines",
            drill = "5-min closer mindset shadow: visualize leading 18-13 and commit to stepping forward to take shuttles early rather than pushing defensive mid-court lifts.",
            reps = "10 closer sequence reps",
            landingZones = listOf("mid-left", "mid-right", "front-left", "front-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_40",
            title = "Watching Scoreboard Instead of Shuttle",
            category = ErrorCategory.MENTAL,
            cue = "Eyes On Cork",
            drill = "5-min cork-tracking focus drill: hold a shuttle at eye level, track the cork intently while moving it rapidly left-right and near-far without breaking gaze.",
            reps = "4 × 45s cork tracking",
            landingZones = listOf("into-net", "short-serve", "mid-left", "mid-right"),
            landingModes = BOTH
        )
    )

    /**
     * Full 86-entry offline badminton mistake knowledge base (40 core + 46 extended).
     */
    val builtInErrors: List<BuiltInBadmintonError> = coreErrors + BadmintonCatalogExtended.extendedErrors

    /**
     * Fast deterministic suggestion filter for Shuttle Falling Place Recognition.
     * Prioritizes exact landing-zone + landing-mode matches, then exact landing-zone matches,
     * ensuring every tapped court spot or boundary returns 5-6 crisp, relevant mistakes.
     */
    fun suggestMistakesForLanding(
        landingZone: ShuttleLandingZone,
        mode: LandingMode,
        limit: Int = 6
    ): List<BuiltInBadmintonError> {
        val code = landingZone.code
        val exactZoneAndMode = builtInErrors.filter { err ->
            code in err.landingZones && mode in err.landingModes
        }
        if (exactZoneAndMode.size >= limit) {
            return exactZoneAndMode.take(limit)
        }
        val exactZoneAnyMode = builtInErrors.filter { err ->
            code in err.landingZones && err !in exactZoneAndMode
        }
        val combined = exactZoneAndMode + exactZoneAnyMode
        if (combined.size >= limit) {
            return combined.take(limit)
        }
        val fallbackCode = ShuttleLandingZone.fromCourtZone(landingZone.fallbackCourtZone).code
        val fallbackMatches = builtInErrors.filter { err ->
            fallbackCode in err.landingZones && err !in combined
        }
        return (combined + fallbackMatches).take(limit)
    }

    fun createDemoEntries(nowMillis: Long): List<MistakeEntryEntity> {
        val e1 = builtInErrors[0] // Late Footwork to Rear Backhand
        val e2 = builtInErrors[8] // Popping Up Net Drops
        val e3 = builtInErrors[1] // Failing to Split-Step on Contact
        return listOf(
            MistakeEntryEntity(
                id = "demo_entry_1",
                errorId = e1.id,
                title = e1.title,
                cue = e1.cue,
                drill = e1.drill,
                reps = e1.reps,
                zoneCode = CourtZone.REAR_L.code,
                tapX = 0.22f,
                tapY = 0.84f,
                energyLevel = 3,
                opponentPlaystyle = "Aggressive Smasher",
                matchPhase = MatchPhase.SET_3.code,
                isPinned = true,
                cleanSessions = 3,
                isMastered = false,
                isDemo = true,
                createdAt = nowMillis - 1000L * 60 * 120,
                notes = "Late pivot when pushed deep to backhand after fast cross-court drive.",
                shuttleLandingZone = ShuttleLandingZone.REAR_LEFT.code,
                landingMode = LandingMode.MY_SIDE.code,
                playerStandingZone = CourtZone.MID_R.code,
                playerStandingX = 0.66f,
                playerStandingY = 0.52f
            ),
            MistakeEntryEntity(
                id = "demo_entry_2",
                errorId = e2.id,
                title = e2.title,
                cue = e2.cue,
                drill = e2.drill,
                reps = e2.reps,
                zoneCode = CourtZone.FRONT_R.code,
                tapX = 0.74f,
                tapY = 0.17f,
                energyLevel = 4,
                opponentPlaystyle = "Net Tactician",
                matchPhase = MatchPhase.MID_GAME.code,
                isPinned = false,
                cleanSessions = 2,
                isMastered = false,
                isDemo = true,
                createdAt = nowMillis - 1000L * 60 * 75,
                notes = "Gripped handle too tight under net pressure.",
                shuttleLandingZone = ShuttleLandingZone.INTO_NET.code,
                landingMode = LandingMode.MY_SHOT.code,
                playerStandingZone = CourtZone.FRONT_R.code,
                playerStandingX = 0.72f,
                playerStandingY = 0.20f
            ),
            MistakeEntryEntity(
                id = "demo_entry_3",
                errorId = e3.id,
                title = e3.title,
                cue = e3.cue,
                drill = e3.drill,
                reps = e3.reps,
                zoneCode = CourtZone.REAR_L.code,
                tapX = 0.28f,
                tapY = 0.78f,
                energyLevel = 2,
                opponentPlaystyle = "High-Pace Runner",
                matchPhase = MatchPhase.END_GAME.code,
                isPinned = false,
                cleanSessions = 1,
                isMastered = false,
                isDemo = true,
                createdAt = nowMillis - 1000L * 60 * 30,
                notes = "Skipped split-step in final 5 points when legs felt heavy.",
                shuttleLandingZone = ShuttleLandingZone.LONG_OUT.code,
                landingMode = LandingMode.MY_SHOT.code,
                playerStandingZone = CourtZone.REAR_L.code,
                playerStandingX = 0.26f,
                playerStandingY = 0.80f
            )
        )
    }

    fun createDemoDiaryEntry(nowMillis: Long): com.example.data.model.DiaryEntryEntity {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
        return com.example.data.model.DiaryEntryEntity(
            id = "diary_$yesterdayIso",
            dateIso = yesterdayIso,
            sessionType = com.example.data.model.DiarySessionType.MATCH.name,
            workedWell = "Kept backhand low serves tight over the tape and controlled mid-court flat exchanges in Set 1.",
            tomorrowTakeaway = "Trigger the split-step a fraction earlier before pivoting into the rear-left backhand corner.",
            body = "Played three tight singles sets against an aggressive smasher. My net tumble felt noticeably calmer when I relaxed my grip before contact, forcing four weak lifts in the first set. Fatigue crept in around 16-16 in Set 3 and my footwork slowed on deep cross-court clears. Spent five minutes after cooldown doing shadow split-steps to lock in the hip turn.",
            isDemo = true,
            updatedAt = cal.timeInMillis
        )
    }
}
