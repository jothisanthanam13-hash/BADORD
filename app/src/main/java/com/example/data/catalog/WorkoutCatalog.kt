package com.example.data.catalog

import com.example.data.model.ExerciseMode
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine

object WorkoutCatalog {

    val focusTagPresets: List<String> = listOf(
        "First-Step Speed",
        "Jump Power",
        "Lower-Body Control",
        "Upper & Core",
        "Footwork Conditioning",
        "Agility & Recovery"
    )

    val builtInRoutines: List<WorkoutRoutine> = listOf(
        WorkoutRoutine(
            id = "builtin_split_step_speed",
            name = "Explosive Split-Step & First-Step Speed",
            focusTag = "First-Step Speed",
            summary = "Ankle stiffness, rapid split-step timing, and explosive lateral launch out of the base position.",
            isBuiltIn = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "ss_1",
                    name = "Pogo Jumps",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 20,
                    restSeconds = 30,
                    formCue = "Keep ankles stiff and rebound off the balls of your feet with minimal ground time."
                ),
                WorkoutExercise(
                    id = "ss_2",
                    name = "Split-Step Drops",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 12,
                    restSeconds = 35,
                    formCue = "Snap into a wide athletic base on landing, chest forward and knees loaded."
                ),
                WorkoutExercise(
                    id = "ss_3",
                    name = "Lateral Skater Bounds",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 16,
                    restSeconds = 40,
                    formCue = "Drive low off the outside edge and stick each single-leg landing cleanly."
                ),
                WorkoutExercise(
                    id = "ss_4",
                    name = "Standing Broad Jumps",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 8,
                    restSeconds = 45,
                    formCue = "Swing arms through fast, project hips forward, and absorb quietly in a quarter squat."
                )
            )
        ),
        WorkoutRoutine(
            id = "builtin_smash_jump_power",
            name = "Smash Jump & Landing Power",
            focusTag = "Jump Power",
            summary = "Vertical takeoff explosiveness and quiet, joint-safe landings for repeated rear-court jump smashes.",
            isBuiltIn = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "sj_1",
                    name = "Squat Jumps",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 10,
                    restSeconds = 45,
                    formCue = "Load hips fast and extend tall like reaching the highest overhead contact point."
                ),
                WorkoutExercise(
                    id = "sj_2",
                    name = "Tuck Jumps",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 8,
                    restSeconds = 50,
                    formCue = "Pull knees rapidly toward chest and touch down silently on the mid-foot."
                ),
                WorkoutExercise(
                    id = "sj_3",
                    name = "Single-Leg Hops",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 12,
                    restSeconds = 40,
                    formCue = "Six controlled hops per leg; keep the knee tracking cleanly over the second toe."
                ),
                WorkoutExercise(
                    id = "sj_4",
                    name = "Depth-Drop Landings",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 8,
                    restSeconds = 45,
                    formCue = "Drop from toes into a rigid athletic quarter-squat and freeze for one full second."
                )
            )
        ),
        WorkoutRoutine(
            id = "builtin_lunge_recovery",
            name = "Lunge Recovery & Lower-Body Control",
            focusTag = "Lower-Body Control",
            summary = "Deceleration strength and front-court lunge push-off power for fast recovery to center base.",
            isBuiltIn = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "lr_1",
                    name = "Split-Lunge Jumps",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 12,
                    restSeconds = 45,
                    formCue = "Keep torso upright and switch legs cleanly in mid-air without front-knee collapse."
                ),
                WorkoutExercise(
                    id = "lr_2",
                    name = "Reverse Lunge to Knee Drive",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 16,
                    restSeconds = 35,
                    formCue = "Eight per leg; push through the front heel to simulate recovering off a deep net lunge."
                ),
                WorkoutExercise(
                    id = "lr_3",
                    name = "Isometric Wall Sit",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 45,
                    restSeconds = 35,
                    formCue = "Thighs parallel to the floor, lower back pressed flat, and slow steady breathing."
                ),
                WorkoutExercise(
                    id = "lr_4",
                    name = "Single-Leg Calf Raises",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 20,
                    restSeconds = 30,
                    formCue = "Ten per side; drive high onto the big toe and lower with a controlled two-second tempo."
                )
            )
        ),
        WorkoutRoutine(
            id = "builtin_upper_core_stability",
            name = "Upper-Body & Core Stability",
            focusTag = "Upper & Core",
            summary = "Shoulder durability, rotational trunk bracing, and crisp upper-body snap for late-set clears and drives.",
            isBuiltIn = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "uc_1",
                    name = "Pike Push-Ups",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 10,
                    restSeconds = 40,
                    formCue = "Hips piked high; lower head forward of hands to build overhead shoulder control."
                ),
                WorkoutExercise(
                    id = "uc_2",
                    name = "Explosive Push-Ups",
                    sets = 3,
                    mode = ExerciseMode.REPS,
                    targetValue = 8,
                    restSeconds = 45,
                    formCue = "Keep ribs braced tight and drive forcefully off the floor with light hand lift."
                ),
                WorkoutExercise(
                    id = "uc_3",
                    name = "Plank Shoulder Taps",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 35,
                    restSeconds = 30,
                    formCue = "Widen feet slightly and lock hips square with zero side-to-side sway."
                ),
                WorkoutExercise(
                    id = "uc_4",
                    name = "Hollow Body Hold",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 35,
                    restSeconds = 30,
                    formCue = "Glue lower back flat into the floor, arms long overhead and legs squeezed tight."
                )
            )
        ),
        WorkoutRoutine(
            id = "builtin_jump_rope_conditioning",
            name = "Jump Rope & Footwork Conditioning",
            focusTag = "Footwork Conditioning",
            summary = "Rhythmic foot speed, calf endurance, and rally-pace cardio with or without a physical jump rope.",
            isBuiltIn = true,
            exercises = listOf(
                WorkoutExercise(
                    id = "jr_1",
                    name = "High-Knee Skips",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 40,
                    restSeconds = 25,
                    formCue = "Snap knees briskly with quick wrist turns and quiet forefoot contacts."
                ),
                WorkoutExercise(
                    id = "jr_2",
                    name = "Double-Unders / Fast Skips",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 30,
                    restSeconds = 35,
                    formCue = "Stay tall with elbows tucked; rebound cleanly rather than kicking heels back."
                ),
                WorkoutExercise(
                    id = "jr_3",
                    name = "Boxer Step",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 45,
                    restSeconds = 25,
                    formCue = "Shift weight smoothly left-to-right to keep calves loose during long rallies."
                ),
                WorkoutExercise(
                    id = "jr_4",
                    name = "Side-to-Side Hops",
                    sets = 3,
                    mode = ExerciseMode.TIMED,
                    targetValue = 40,
                    restSeconds = 30,
                    formCue = "Keep feet close and snap rhythmically across an imaginary court line."
                )
            )
        )
    )
}
