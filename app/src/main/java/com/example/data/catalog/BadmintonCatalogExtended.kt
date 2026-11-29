package com.example.data.catalog

import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode

/**
 * 46 additional realistic badminton mistakes (err_41 .. err_86) bringing BADORD's
 * offline knowledge base to 86 total entries, each mapped to exact shuttle landing zones
 * and landing modes for instant court-tap auto-recognition.
 */
object BadmintonCatalogExtended {

    private val MY_SHOT = setOf(LandingMode.MY_SHOT)
    private val MY_SIDE = setOf(LandingMode.MY_SIDE)
    private val BOTH = setOf(LandingMode.MY_SHOT, LandingMode.MY_SIDE)

    val extendedErrors: List<BuiltInBadmintonError> = listOf(
        // =====================================================================
        // NET & FRONT-COURT ERRORS (8)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_41",
            title = "Net Tape Clip on Tight Tumble",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Lift Margin High",
            drill = "5-min tape-clearance net drill: hold racket face slightly open (15 deg) and gently push shuttle 5 cm above an imaginary tape height instead of skimming millimeter-thin.",
            reps = "50 net clearance touches",
            landingZones = listOf("into-net", "front-left", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_42",
            title = "Tumbling Net Shot Popped Too High",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Brush Not Push",
            drill = "5-min feather-brush drill: slide strings horizontally across the cork with loose fingers so the shuttle spins tight and flat over the cord instead of bouncing upward.",
            reps = "60 soft net touches",
            landingZones = listOf("front-left", "front-right", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_43",
            title = "Late Lunge Jammed Under the Net",
            category = ErrorCategory.FOOTWORK,
            cue = "Reach Early Net",
            drill = "5-min racket-first lunge: extend racket arm forward before your final lunge step leaves the floor so contact happens out in front at net height instead of below tape.",
            reps = "3 × 20 front lunges",
            landingZones = listOf("front-left", "front-right", "into-net"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_44",
            title = "Brushing Net Cord on Front Rush",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Brake Before Tape",
            drill = "5-min stop-and-tap drill: sprint into a controlled front lunge 60 cm before a wall or taped line, lock torso upright, and snap only the wrist downward without lunging forward.",
            reps = "3 × 18 net rush stops",
            landingZones = listOf("into-net", "front-left", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_45",
            title = "Loose Net Kill Buried Into Tape",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Tap Down Clean",
            drill = "5-min compact net-kill snap: practice a crisp 10 cm finger-squeeze tap forward-and-down from above tape height instead of a big arm swing that catches the cord.",
            reps = "3 × 20 net kill snaps",
            landingZones = listOf("into-net", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_46",
            title = "Predictable Straight Net Return",
            category = ErrorCategory.TACTICS,
            cue = "Disguise Net Angle",
            drill = "5-min 3-option net shadow: approach the net identically, then alternate straight tight tumble, cross-court brush, and rapid late push to the deep backhand corner.",
            reps = "3 × 15 net variations",
            landingZones = listOf("front-left", "front-right", "short-serve"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_47",
            title = "Cross-Court Net Slicing Wide Out",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Aim Inside Tram",
            drill = "5-min cross-net angle control: practice gentle pronation/supination flicks aiming 40 cm inside the opposite sideline so spin curves in-bounds instead of drifting wide.",
            reps = "3 × 16 cross net reps",
            landingZones = listOf("wide-left", "wide-right", "front-left", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_48",
            title = "Beaten by Tight Spinning Hairpin Drop",
            category = ErrorCategory.FOOTWORK,
            cue = "Explode Front Step",
            drill = "5-min rapid two-step front burst: start in low center stance, trigger split-step, take one quick shuffle + explosive front lunge to catch low drops before they die.",
            reps = "3 × 15 front bursts",
            landingZones = listOf("front-left", "front-right", "short-serve"),
            landingModes = MY_SIDE
        ),

        // =====================================================================
        // MID-COURT & DRIVE ERRORS (8)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_49",
            title = "Flat Drive Drilled Straight Into Net",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Aim Above Tape",
            drill = "5-min wall-line drive drill: place a tape line at 1.55m on a wall and rally flat drives strictly 10–15 cm above the strip using crisp short forearm punches.",
            reps = "4 × 45s wall drives",
            landingZones = listOf("into-net", "mid-left", "mid-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_50",
            title = "Popping Up Fast Mid-Court Drives",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Keep Racket Flat",
            drill = "5-min flat-face wall block: keep racket head vertical and out in front of your chest, punching straight back horizontally rather than tilting the face upward.",
            reps = "4 × 45s wall drives",
            landingZones = listOf("mid-left", "mid-right", "long-out"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_51",
            title = "Weak Backhand Defense Floating Mid-Court",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Thumb Drive Deep",
            drill = "5-min backhand thumb-drive drill: drop into defensive squat, press thumb firmly on the wide bevel, and snap a deep lift or flat push past mid-court.",
            reps = "3 × 20 backhand lifts",
            landingZones = listOf("mid-left", "mid-right", "front-left"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_52",
            title = "Caught Flat-Footed on Body Smash",
            category = ErrorCategory.FOOTWORK,
            cue = "Shift Hip Backhand",
            drill = "5-min hip-clear defense shadow: drop low in wide stance, practice quick micro-step left with non-racket foot to open space for a clean backhand block at hip height.",
            reps = "3 × 20 body blocks",
            landingZones = listOf("mid-left", "mid-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_53",
            title = "Late Racket-Up on Fast Drive Exchange",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Elbows Front Up",
            drill = "5-min rapid wall exchange: keep racket hand strictly in front of your nose after every contact with zero drop below chest level during continuous 30-second bursts.",
            reps = "4 × 30s chest-high drives",
            landingZones = listOf("mid-left", "mid-right", "into-net"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_54",
            title = "Flat Drive Sailed Wide of Sideline",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Square Racket Face",
            drill = "5-min straight-rail drive control: focus on finishing the racket face square to the target corridor instead of whipping the wrist outward across your body.",
            reps = "3 × 20 corridor drives",
            landingZones = listOf("wide-left", "wide-right", "mid-left", "mid-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_55",
            title = "Exposed Down the Side Tramlines",
            category = ErrorCategory.FOOTWORK,
            cue = "Cover Wide Channel",
            drill = "5-min wide defensive lunge drill: from center base, trigger split-step and execute full-extension side lunges alternating left and right channels while staying low.",
            reps = "3 × 20 lateral chasses",
            landingZones = listOf("mid-left", "mid-right", "wide-left", "wide-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_56",
            title = "Stepping Back During Mid-Court Attack",
            category = ErrorCategory.TACTICS,
            cue = "Hold Mid Line",
            drill = "5-min forward-intercept shadow: practice leaning chest slightly forward on balls of feet to cut off mid-court drives early instead of retreating toward the baseline.",
            reps = "3 × 18 intercept punches",
            landingZones = listOf("mid-left", "mid-right", "front-left", "front-right"),
            landingModes = BOTH
        ),

        // =====================================================================
        // REAR-COURT & OVERHEAD ERRORS (9)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_57",
            title = "Full Smash Buried Into the Net",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Contact Higher Forward",
            drill = "5-min high-contact smash shadow: reach up slightly in front of your forehead and snap pronation cleanly at the apex instead of swinging late behind your head.",
            reps = "3 × 15 compact smash swings",
            landingZones = listOf("into-net", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_58",
            title = "Defensive Clear Sailing Long Out",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Check Loft Arc",
            drill = "5-min controlled clear rhythm: practice smooth 75% tempo overhead clears focusing on consistent upward arc height rather than muscling flat past the baseline.",
            reps = "3 × 20 controlled clears",
            landingZones = listOf("long-out", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_59",
            title = "Cross-Court Drop Slicing Wide Out",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Aim Inner Corner",
            drill = "5-min slice-angle calibration: shadow cross-court cut drops aiming 50 cm inside the opposite tramline so the natural slice spin keeps the shuttle safely in-bounds.",
            reps = "3 × 16 slice drop swings",
            landingZones = listOf("wide-left", "wide-right", "front-left", "front-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_60",
            title = "Fast Cut-Drop Catching the Net Tape",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Brush High Early",
            drill = "5-min high-slice shadow: contact the shuttle at full overhead reach before slicing across the cork so the steep downward path clears the net cord cleanly.",
            reps = "3 × 18 high-slice drops",
            landingZones = listOf("into-net", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_61",
            title = "Off-Balance Jump Smash Landing",
            category = ErrorCategory.FOOTWORK,
            cue = "Land Balanced Forward",
            drill = "5-min controlled jump-land shadow: execute low 15 cm two-foot takeoffs, rotate hips smoothly in air, and stick a quiet balanced landing ready to sprint forward.",
            reps = "3 × 12 jump-land swings",
            landingZones = listOf("into-net", "wide-left", "wide-right", "rear-right", "rear-left"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_62",
            title = "Late Round-the-Head Clear Falling Short",
            category = ErrorCategory.FOOTWORK,
            cue = "Arch Back Rotate",
            drill = "5-min round-the-head footwork: pivot early into rear-left corner, plant racket foot deep behind shuttle, lean smoothly, and drive full hip rotation through impact.",
            reps = "3 × 15 round-head swings",
            landingZones = listOf("rear-left", "mid-left", "mid-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_63",
            title = "Weak Backhand Drop Into the Net",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Lead Elbow High",
            drill = "5-min high-elbow backhand shadow: turn back to net, lift racket elbow to shoulder height first, then use a crisp forearm supination tap instead of dragging low.",
            reps = "3 × 18 backhand drops",
            landingZones = listOf("into-net", "rear-left", "front-left"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_64",
            title = "Smash Driven Wide of Sideline",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Target Inside Line",
            drill = "5-min line-margin smash shadow: visualize a 40 cm safety margin inside both sidelines, keeping shoulders aligned straight down the line on steep smashes.",
            reps = "3 × 15 line smash swings",
            landingZones = listOf("wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_65",
            title = "Flat Punch Clear Sailing Past Baseline",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Add Loft Margin",
            drill = "5-min punch-clear tempo drill: check the shuttle contact height and add 10% more upward loft when striking from mid-rear so fast clears dip inside the back line.",
            reps = "3 × 15 punch clear swings",
            landingZones = listOf("long-out", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),

        // =====================================================================
        // SERVE & RECEIVE ERRORS (7)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_66",
            title = "Short Serve Landing Short of Service Line",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Follow Through T",
            drill = "5-min target-line serve drill: aim your backhand thumb push 15 cm past the short service line rather than trying to graze the front paint millimeter-thin.",
            reps = "40 low serves",
            landingZones = listOf("short-serve", "into-net"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_67",
            title = "High Singles Serve Landing Short Mid-Court",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "High Deep Backline",
            drill = "5-min singles forehand serve swing: drop weight smoothly from back foot to front foot and accelerate upward cleanly so the shuttle peaks high and drops vertically near the back line.",
            reps = "30 high singles serves",
            landingZones = listOf("mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_68",
            title = "Backhand Flick Serve Sailing Long Out",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Compact Thumb Flick",
            drill = "5-min controlled flick calibration: keep elbow still and use a short 60% thumb-and-finger flick upward so the shuttle bends cleanly down before the doubles back line.",
            reps = "30 flick serves",
            landingZones = listOf("long-out", "rear-left", "rear-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_69",
            title = "Rushing Short-Serve Return Into Net",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Wait Then Tap",
            drill = "5-min poised receive-tap drill: hold racket head steady above tape height, let the shuttle cross the plane cleanly, and guide a calm controlled push instead of lunging wildly.",
            reps = "3 × 15 receive pounces",
            landingZones = listOf("into-net", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_70",
            title = "Standing Too Deep on Short Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Crowd The T",
            drill = "5-min forward receive-line stance: position front foot within one shoe-length of the short service line with non-racket foot loaded so tight low serves are taken above tape.",
            reps = "3 × 15 receive pounces",
            landingZones = listOf("short-serve", "front-left", "front-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_71",
            title = "Pushing Serve Return Wide of Sideline",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Aim Mid Tramline",
            drill = "5-min channel-push shadow: guide backhand/forehand serve returns squarely toward the mid-court inner channel instead of over-angling toward the outer tape.",
            reps = "3 × 20 receive flat pushes",
            landingZones = listOf("wide-left", "wide-right", "short-serve"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_72",
            title = "Beaten Overhead by Surprise Flick Serve",
            category = ErrorCategory.SERVE_RECEIVE,
            cue = "Drop Step Fast",
            drill = "5-min flick-recovery shadow: hold aggressive T-stance, react on a mental clap with an immediate drop-step + hip turn to intercept high flicks above your shoulder.",
            reps = "3 × 15 flick drop-steps",
            landingZones = listOf("rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),

        // =====================================================================
        // FOOTWORK & RECOVERY ERRORS (7)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_73",
            title = "Skipping Split-Step Before Opponent Contact",
            category = ErrorCategory.FOOTWORK,
            cue = "Split Every Shot",
            drill = "5-min rhythmic split-step drill: bounce lightly on forefoot and execute a wide low split landing precisely as you visualize your opponent's strings meeting the cork.",
            reps = "3 × 15 shadow split-steps",
            landingZones = listOf("front-left", "front-right", "mid-left", "mid-right", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_74",
            title = "Crossing Feet on Rear-Corner Retreat",
            category = ErrorCategory.FOOTWORK,
            cue = "Pivot Open Chasse",
            drill = "5-min rear-retreat shadow: open hips sideways immediately after split-step and travel backward with two snappy chassé steps instead of crossing knees.",
            reps = "3 × 15 rear-corner stops",
            landingZones = listOf("rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_75",
            title = "Slow Recovery Push After Deep Front Lunge",
            category = ErrorCategory.FOOTWORK,
            cue = "Push Heel Back",
            drill = "5-min front-lunge rebound drill: lunge deep to front corners, keep torso tall over hips, and drive explosively off the front foot back to center base in one motion.",
            reps = "3 × 20 front lunges",
            landingZones = listOf("rear-left", "rear-right", "mid-left", "mid-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_76",
            title = "Heavy Heel Stomp Losing First-Step Speed",
            category = ErrorCategory.FOOTWORK,
            cue = "Quiet Light Feet",
            drill = "5-min silent pogo-and-split drill: perform quick quiet forefoot pogo hops into low split-steps, focusing on making zero loud stomping noise on the floor.",
            reps = "3 × 20 quiet split hops",
            landingZones = listOf("front-left", "front-right", "mid-left", "mid-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_77",
            title = "Drifting Out of Center Base Position",
            category = ErrorCategory.FOOTWORK,
            cue = "Own The Center",
            drill = "5-min center-anchor shadow: tape an X on your floor, hit any corner shadow stroke, and force both feet to reset cleanly over the X before the next call.",
            reps = "4 × 15 star-touch recoveries",
            landingZones = listOf("front-left", "front-right", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_78",
            title = "Narrow Stance Losing Lateral Reach",
            category = ErrorCategory.FOOTWORK,
            cue = "Wide Low Stance",
            drill = "5-min wide-base defense shadow: set feet 1.5× shoulder-width apart with knees bent 30 deg, practicing crisp single-step reaches to both left and right sidelines.",
            reps = "4 × 45s low-base holds",
            landingZones = listOf("mid-left", "mid-right", "wide-left", "wide-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_79",
            title = "Late Hip Pivot to Deep Forehand Corner",
            category = ErrorCategory.FOOTWORK,
            cue = "Open Hip First",
            drill = "5-min rear-right pivot burst: from center split-step, rotate racket-side hip open immediately and glide cleanly behind the shuttle before striking.",
            reps = "3 × 15 rear-right pivots",
            landingZones = listOf("rear-right", "mid-right"),
            landingModes = MY_SIDE
        ),

        // =====================================================================
        // TACTICS & MENTAL ERRORS (7)
        // =====================================================================
        BuiltInBadmintonError(
            id = "err_80",
            title = "Lifting Short Straight to Waiting Smasher",
            category = ErrorCategory.TACTICS,
            cue = "Push Flat Or Deep",
            drill = "5-min defensive height-and-depth shadow: commit to either pushing flat past mid-court or driving full-depth high lifts strictly to the very back tramline.",
            reps = "3 × 15 directional lifts",
            landingZones = listOf("mid-left", "mid-right", "rear-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_81",
            title = "Feeding Repeatedly to Opponent Forehand",
            category = ErrorCategory.TACTICS,
            cue = "Target Backhand Hip",
            drill = "5-min backhand-pin pattern shadow: rehearse a 3-shot sequence locking opponent into their rear-left backhand corner before opening the opposite front corner.",
            reps = "3 × 12 rally patterns",
            landingZones = listOf("rear-right", "mid-right", "front-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_82",
            title = "Rushing Match Point Into Unforced Error",
            category = ErrorCategory.MENTAL,
            cue = "High Margin Closer",
            drill = "5-min 20-19 match-point routine: slow breathing before serve, pick a high-percentage 2-shot construction pattern, and aim 40 cm inside every boundary line.",
            reps = "10 pressure point reps",
            landingZones = listOf("into-net", "long-out", "wide-left", "wide-right"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_83",
            title = "Playing Tentatively While Protecting a Lead",
            category = ErrorCategory.MENTAL,
            cue = "Commit Full Swing",
            drill = "5-min confident swing rehearsal: visualize leading 17-12 and rehearse full, committed overhead and net-rush shadow swings without decelerating at contact.",
            reps = "10 closer sequence reps",
            landingZones = listOf("into-net", "short-serve", "mid-left", "mid-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_84",
            title = "Poor Shuttle-Length Judgment on Baseline",
            category = ErrorCategory.TACTICS,
            cue = "Track Drop Angle",
            drill = "5-min backline judgment cue: plant non-racket heel as a spatial marker 30 cm inside the baseline and practice holding still to read steep vs. flat shuttle trajectories.",
            reps = "20 baseline call checks",
            landingZones = listOf("long-out", "rear-left", "rear-right"),
            landingModes = MY_SIDE
        ),
        BuiltInBadmintonError(
            id = "err_85",
            title = "Forcing Low-Percentage Line Winner From Defense",
            category = ErrorCategory.TACTICS,
            cue = "Reset Rally First",
            drill = "5-min defense-to-neutral shadow: practice turning off-balance stretches into high deep resets down the middle before looking for aggressive sideline angles.",
            reps = "3 × 15 drive-to-reset sets",
            landingZones = listOf("wide-left", "wide-right", "into-net"),
            landingModes = MY_SHOT
        ),
        BuiltInBadmintonError(
            id = "err_86",
            title = "Telegraphing Clear vs. Drop From Rear Court",
            category = ErrorCategory.TACTICS,
            cue = "Same Prep Swing",
            drill = "5-min unified overhead preparation: raise elbow and non-racket arm identically for every rear stroke, hiding clear vs. drop choice until final wrist speed.",
            reps = "3 × 15 variation swings",
            landingZones = listOf("front-left", "front-right", "rear-left", "rear-right"),
            landingModes = BOTH
        ),
        BuiltInBadmintonError(
            id = "err_87",
            title = "Net Lift Hit Too Long Past Baseline",
            category = ErrorCategory.SHOT_QUALITY,
            cue = "Compact Wrist Lift",
            drill = "5-min controlled front-lift shadow: lunge to the net, keep elbow quiet near your hip, and use a short compact forearm supination lift instead of a full arm swing.",
            reps = "3 × 20 compact net lifts",
            landingZones = listOf("long-out", "front-left", "front-right"),
            landingModes = MY_SHOT
        )
    )
}
