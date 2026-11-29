package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import com.example.data.catalog.BadmintonCatalog
import com.example.data.local.BadordDatabase
import com.example.data.local.BadordPreferences
import com.example.data.local.BadordPrefsState
import com.example.data.model.CourtZone
import com.example.data.model.CustomWorkoutEntity
import com.example.data.model.DayStreakStatus
import com.example.data.model.DiaryEntryEntity
import com.example.data.model.DiarySessionType
import com.example.data.model.DominantHand
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode
import com.example.data.model.MatchPhase
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.PlayerProfile
import com.example.data.model.PrimaryFormat
import com.example.data.model.ShuttleLandingZone
import com.example.data.model.SkillLevel
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutLogEntity
import com.example.data.model.WorkoutRoutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class BadordRepository(
    private val context: Context,
    private val database: BadordDatabase = BadordDatabase.getInstance(context),
    private val preferences: BadordPreferences = BadordPreferences(context)
) {
    private val dao = database.mistakeDao()
    private val diaryDao = database.diaryDao()
    private val customWorkoutDao = database.customWorkoutDao()
    private val workoutLogDao = database.workoutLogDao()

    val entriesFlow: Flow<List<MistakeEntryEntity>> = dao.observeAll()
    val diaryEntriesFlow: Flow<List<DiaryEntryEntity>> = diaryDao.observeAll()
    val customWorkoutsFlow: Flow<List<WorkoutRoutine>> = customWorkoutDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }
    val workoutLogsFlow: Flow<List<WorkoutLogEntity>> = workoutLogDao.observeAll()
    val prefsFlow: Flow<BadordPrefsState> = preferences.prefsFlow

    suspend fun ensureDemoSeeded() = withContext(Dispatchers.IO) {
        val prefs = preferences.getSnapshot()
        val now = System.currentTimeMillis()
        if (!prefs.hasSeededDemo) {
            val demoEntries = BadmintonCatalog.createDemoEntries(now)
            dao.insertAll(demoEntries)
            diaryDao.upsert(BadmintonCatalog.createDemoDiaryEntry(now))
            val seedDates = listOf(
                isoDateDaysAgo(2),
                isoDateDaysAgo(1),
                isoDateDaysAgo(0)
            )
            preferences.addActiveDates(seedDates)
            preferences.markDemoSeeded()
            preferences.markDiaryDemoSeeded()
        } else if (!prefs.hasSeededDiaryDemo) {
            // If upgrading from Stage 3 and user still has demo mistakes (or empty diary), seed the 1 sample diary entry
            val existingDiary = diaryDao.getAllSnapshot()
            val hasDemoMistakes = dao.getAllSnapshot().any { it.isDemo }
            if (existingDiary.isEmpty() && hasDemoMistakes) {
                diaryDao.upsert(BadmintonCatalog.createDemoDiaryEntry(now))
            }
            preferences.markDiaryDemoSeeded()
        }
    }

    suspend fun restoreDemoData() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.deleteDemoEntries()
        diaryDao.deleteDemoEntries()
        val existing = dao.getAllSnapshot()
        val hasExistingPin = existing.any { it.isPinned && !it.isMastered }
        val demoEntries = BadmintonCatalog.createDemoEntries(now).map { entry ->
            if (hasExistingPin) entry.copy(isPinned = false) else entry
        }
        dao.insertAll(demoEntries)
        diaryDao.upsert(BadmintonCatalog.createDemoDiaryEntry(now))
        preferences.addActiveDates(listOf(isoDateDaysAgo(2), isoDateDaysAgo(1), isoDateDaysAgo(0)))
    }

    suspend fun clearDemoData() = withContext(Dispatchers.IO) {
        dao.deleteDemoEntries()
        diaryDao.deleteDemoEntries()
    }

    suspend fun saveDiaryEntry(
        dateIso: String,
        sessionType: DiarySessionType,
        workedWell: String,
        tomorrowTakeaway: String,
        body: String
    ) = withContext(Dispatchers.IO) {
        val cleanedWorkedWell = workedWell.trim()
        val cleanedTakeaway = tomorrowTakeaway.trim()
        val cleanedBody = body.trim()
        val id = "diary_$dateIso"

        // If all text fields are blank, do not create an empty stub (preserve existing unless deleted explicitly)
        if (cleanedWorkedWell.isEmpty() && cleanedTakeaway.isEmpty() && cleanedBody.isEmpty()) {
            return@withContext
        }

        val entry = DiaryEntryEntity(
            id = id,
            dateIso = dateIso,
            sessionType = sessionType.name,
            workedWell = cleanedWorkedWell,
            tomorrowTakeaway = cleanedTakeaway,
            body = cleanedBody,
            isDemo = false,
            updatedAt = System.currentTimeMillis()
        )
        diaryDao.upsert(entry)
        recordActivityDate(dateIso)
    }

    suspend fun deleteDiaryEntry(entryId: String) = withContext(Dispatchers.IO) {
        diaryDao.deleteById(entryId)
    }

    suspend fun saveCustomWorkout(routine: WorkoutRoutine) = withContext(Dispatchers.IO) {
        val entity = CustomWorkoutEntity.fromDomain(routine)
        customWorkoutDao.upsert(entity)
    }

    suspend fun deleteCustomWorkout(workoutId: String) = withContext(Dispatchers.IO) {
        customWorkoutDao.deleteById(workoutId)
    }

    suspend fun logCompletedWorkout(
        routine: WorkoutRoutine,
        durationSeconds: Int,
        effortRating: Int,
        completedSets: Int,
        totalSets: Int
    ) = withContext(Dispatchers.IO) {
        val today = isoDateDaysAgo(0)
        val log = WorkoutLogEntity(
            id = "wlog_${UUID.randomUUID()}",
            routineId = routine.id,
            routineName = routine.name,
            focusTag = routine.focusTag,
            dateIso = today,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            effortRating = effortRating.coerceIn(1, 5),
            completedSets = completedSets.coerceAtLeast(0),
            totalSets = totalSets.coerceAtLeast(1),
            completedAt = System.currentTimeMillis()
        )
        workoutLogDao.insert(log)
        recordActivityToday()
    }

    suspend fun deleteWorkoutLog(logId: String) = withContext(Dispatchers.IO) {
        workoutLogDao.deleteById(logId)
    }

    suspend fun logMistake(
        errorId: String?,
        title: String,
        cue: String,
        drill: String,
        reps: String,
        zone: CourtZone,
        shuttleLandingZone: ShuttleLandingZone,
        landingMode: LandingMode,
        playerStandingZone: CourtZone?,
        playerStandingX: Float?,
        playerStandingY: Float?,
        tapX: Float,
        tapY: Float,
        energyLevel: Int,
        opponentPlaystyle: String,
        matchPhase: MatchPhase,
        pinAsMainFocus: Boolean,
        notes: String
    ) = withContext(Dispatchers.IO) {
        if (pinAsMainFocus) {
            dao.unpinAll()
        }
        val entry = MistakeEntryEntity(
            id = "err_${UUID.randomUUID()}",
            errorId = errorId,
            title = title.trim(),
            cue = cue.trim(),
            drill = drill.trim(),
            reps = reps.trim(),
            zoneCode = zone.code,
            tapX = tapX.coerceIn(0.04f, 0.96f),
            tapY = tapY.coerceIn(0.04f, 0.96f),
            energyLevel = energyLevel.coerceIn(1, 5),
            opponentPlaystyle = opponentPlaystyle.trim(),
            matchPhase = matchPhase.code,
            isPinned = pinAsMainFocus,
            cleanSessions = 0,
            isMastered = false,
            isDemo = false,
            createdAt = System.currentTimeMillis(),
            masteredAt = null,
            notes = notes.trim(),
            shuttleLandingZone = shuttleLandingZone.code,
            landingMode = landingMode.code,
            playerStandingZone = playerStandingZone?.code ?: "",
            playerStandingX = playerStandingX?.coerceIn(0.04f, 0.96f) ?: -1f,
            playerStandingY = playerStandingY?.coerceIn(0.04f, 0.96f) ?: -1f
        )
        dao.insert(entry)
        recordActivityToday()
    }

    suspend fun togglePin(entryId: String) = withContext(Dispatchers.IO) {
        val entry = dao.getById(entryId) ?: return@withContext
        if (entry.isMastered) return@withContext
        if (entry.isPinned) {
            dao.update(entry.copy(isPinned = false))
        } else {
            dao.unpinAll()
            dao.update(entry.copy(isPinned = true))
        }
    }

    suspend fun incrementCleanSession(entryId: String): Boolean = withContext(Dispatchers.IO) {
        val entry = dao.getById(entryId) ?: return@withContext false
        if (entry.isMastered) return@withContext false
        val nextCount = (entry.cleanSessions + 1).coerceAtMost(5)
        val newlyMastered = nextCount >= 5
        dao.update(
            entry.copy(
                cleanSessions = nextCount,
                isMastered = newlyMastered,
                isPinned = if (newlyMastered) false else entry.isPinned,
                masteredAt = if (newlyMastered) System.currentTimeMillis() else null
            )
        )
        recordActivityToday()
        newlyMastered
    }

    suspend fun restoreFromMastered(entryId: String) = withContext(Dispatchers.IO) {
        val entry = dao.getById(entryId) ?: return@withContext
        dao.update(
            entry.copy(
                cleanSessions = 0,
                isMastered = false,
                masteredAt = null
            )
        )
    }

    suspend fun deleteEntry(entryId: String) = withContext(Dispatchers.IO) {
        dao.deleteById(entryId)
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        preferences.setDarkTheme(isDark)
    }

    suspend fun savePlayerProfile(profile: PlayerProfile, markSetupComplete: Boolean) {
        preferences.savePlayerProfile(profile, markSetupComplete)
    }

    suspend fun toggleTodayRepChecked(repKey: String) {
        preferences.toggleTodayRepChecked(repKey)
        recordActivityToday()
    }

    suspend fun clearTodayRepsChecklist() {
        preferences.clearTodayRepsChecklist()
    }

    suspend fun saveCustomLogoFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxDim = 256
            val compressedBitmap = decodeAndScaleLogoBitmap(uri, maxDim)
                ?: error("Unable to decode selected image.")

            val fileName = "badord_logo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png"
            val logoFile = File(context.filesDir, fileName)

            try {
                logoFile.outputStream().use { out ->
                    val ok = compressedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    if (!ok) error("Failed to compress logo image.")
                    out.flush()
                }
            } finally {
                if (!compressedBitmap.isRecycled) {
                    compressedBitmap.recycle()
                }
            }

            if (!logoFile.exists() || logoFile.length() == 0L) {
                logoFile.delete()
                error("Saved logo file is empty.")
            }

            preferences.setCustomLogoPath(logoFile.absolutePath)

            // Clean up any older custom logo files only after the new file is safely persisted
            context.filesDir.listFiles { file ->
                (file.name.startsWith("badord_custom_logo_") || file.name.startsWith("badord_logo_")) &&
                    file.name != logoFile.name
            }?.forEach { it.delete() }

            logoFile.absolutePath
        }
    }

    private fun decodeAndScaleLogoBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val rawBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val srcW = info.size.width.coerceAtLeast(1)
                val srcH = info.size.height.coerceAtLeast(1)
                val (targetW, targetH) = computeFitDimensions(srcW, srcH, maxDim)
                decoder.setTargetSize(targetW, targetH)
            }
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth.coerceAtLeast(1)
            val srcH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while ((srcW / sampleSize) > maxDim * 2 || (srcH / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null
        }

        val (targetW, targetH) = computeFitDimensions(rawBitmap.width, rawBitmap.height, maxDim)
        if (rawBitmap.width == targetW && rawBitmap.height == targetH && rawBitmap.config == Bitmap.Config.ARGB_8888) {
            return rawBitmap
        }

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            rawBitmap,
            Rect(0, 0, rawBitmap.width, rawBitmap.height),
            Rect(0, 0, targetW, targetH),
            paint
        )
        if (!rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        return output
    }

    private fun computeFitDimensions(srcW: Int, srcH: Int, maxDim: Int): Pair<Int, Int> {
        val safeW = srcW.coerceAtLeast(1)
        val safeH = srcH.coerceAtLeast(1)
        if (safeW <= maxDim && safeH <= maxDim) return safeW to safeH
        val scale = minOf(maxDim.toFloat() / safeW.toFloat(), maxDim.toFloat() / safeH.toFloat())
        val outW = (safeW * scale).toInt().coerceIn(1, maxDim)
        val outH = (safeH * scale).toInt().coerceIn(1, maxDim)
        return outW to outH
    }

    suspend fun resetCustomLogo() = withContext(Dispatchers.IO) {
        preferences.setCustomLogoPath(null)
        context.filesDir.listFiles { file ->
            file.name.startsWith("badord_custom_logo_") || file.name.startsWith("badord_logo_")
        }?.forEach { it.delete() }
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val entries = dao.getAllSnapshot()
        val diaryEntries = diaryDao.getAllSnapshot()
        val customWorkouts = customWorkoutDao.getAllSnapshot()
        val workoutLogs = workoutLogDao.getAllSnapshot()
        val prefs = preferences.getSnapshot()
        val profile = prefs.playerProfile

        val root = JSONObject().apply {
            put("app", "BADORD")
            put("storageKey", "badord_state_v1")
            put("version", 7)
            put("exportedAt", System.currentTimeMillis())
            put("isDarkTheme", prefs.isDarkTheme)
            put("hasCompletedSetup", prefs.hasCompletedSetup)
            put("playerProfile", JSONObject().apply {
                put("name", profile.name)
                put("dominantHand", profile.dominantHand.name)
                put("primaryFormat", profile.primaryFormat.name)
                put("skillLevel", profile.skillLevel.name)
                put("focusAreas", JSONArray(profile.focusAreas.map { it.name }))
                put("weeklyGoalDays", profile.weeklyGoalDays)
            })
            put("activeDates", JSONArray(prefs.activeDates.sorted()))
            put("entries", JSONArray().apply {
                entries.forEach { entry ->
                    put(
                        JSONObject().apply {
                            put("id", entry.id)
                            put("errorId", entry.errorId ?: JSONObject.NULL)
                            put("title", entry.title)
                            put("cue", entry.cue)
                            put("drill", entry.drill)
                            put("reps", entry.reps)
                            put("zoneCode", entry.zoneCode)
                            put("shuttleLandingZone", entry.landingZone.code)
                            put("landingMode", entry.mode.code)
                            put("playerStandingZone", entry.playerStandingZone)
                            if (entry.hasStandingPoint) {
                                put("playerStandingPoint", JSONObject().apply {
                                    put("x", entry.playerStandingX.toDouble())
                                    put("y", entry.playerStandingY.toDouble())
                                })
                            } else {
                                put("playerStandingPoint", JSONObject.NULL)
                            }
                            put("tapX", entry.tapX.toDouble())
                            put("tapY", entry.tapY.toDouble())
                            put("energyLevel", entry.energyLevel)
                            put("opponentPlaystyle", entry.opponentPlaystyle)
                            put("matchPhase", entry.matchPhase)
                            put("isPinned", entry.isPinned)
                            put("cleanSessions", entry.cleanSessions)
                            put("isMastered", entry.isMastered)
                            put("isDemo", entry.isDemo)
                            put("createdAt", entry.createdAt)
                            put("masteredAt", entry.masteredAt ?: JSONObject.NULL)
                            put("notes", entry.notes)
                        }
                    )
                }
            })
            put("diaryEntries", JSONArray().apply {
                diaryEntries.forEach { diary ->
                    put(
                        JSONObject().apply {
                            put("id", diary.id)
                            put("dateIso", diary.dateIso)
                            put("sessionType", diary.sessionType)
                            put("workedWell", diary.workedWell)
                            put("tomorrowTakeaway", diary.tomorrowTakeaway)
                            put("body", diary.body)
                            put("isDemo", diary.isDemo)
                            put("updatedAt", diary.updatedAt)
                        }
                    )
                }
            })
            put("customWorkouts", JSONArray().apply {
                customWorkouts.forEach { workout ->
                    val exercises = WorkoutExercise.listFromJsonString(workout.exercisesJson)
                    put(
                        JSONObject().apply {
                            put("id", workout.id)
                            put("name", workout.name)
                            put("focusTag", workout.focusTag)
                            put("exercises", JSONArray().apply {
                                exercises.forEach { put(it.toJson()) }
                            })
                            put("updatedAt", workout.updatedAt)
                        }
                    )
                }
            })
            put("workoutLogs", JSONArray().apply {
                workoutLogs.forEach { log ->
                    put(
                        JSONObject().apply {
                            put("id", log.id)
                            put("routineId", log.routineId)
                            put("routineName", log.routineName)
                            put("focusTag", log.focusTag)
                            put("dateIso", log.dateIso)
                            put("durationSeconds", log.durationSeconds)
                            put("effortRating", log.effortRating)
                            put("completedSets", log.completedSets)
                            put("totalSets", log.totalSets)
                            put("completedAt", log.completedAt)
                        }
                    )
                }
            })
        }
        root.toString(2)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson.trim())
            val entriesArray = root.optJSONArray("entries")
                ?: error("Invalid BADORD JSON: missing 'entries' array.")

            val parsed = mutableListOf<MistakeEntryEntity>()
            var alreadyPinned = false

            for (i in 0 until entriesArray.length()) {
                val obj = entriesArray.getJSONObject(i)
                val cleanSessions = obj.optInt("cleanSessions", 0).coerceIn(0, 5)
                val isMastered = obj.optBoolean("isMastered", cleanSessions >= 5) || cleanSessions >= 5
                val requestedPin = obj.optBoolean("isPinned", false) && !isMastered
                val finalPin = requestedPin && !alreadyPinned
                if (finalPin) alreadyPinned = true

                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue

                val parsedZone = CourtZone.fromCode(obj.optString("zoneCode", CourtZone.MID_L.code))
                val parsedLandingZone = ShuttleLandingZone.fromCode(
                    obj.optString("shuttleLandingZone", ""),
                    fallback = parsedZone
                )
                val parsedLandingMode = LandingMode.fromCode(
                    obj.optString("landingMode", LandingMode.MY_SIDE.code)
                )
                val rawStandingZone = obj.optString("playerStandingZone", "").trim()
                val parsedStandingZone = if (rawStandingZone.isNotEmpty() && rawStandingZone != "null") {
                    CourtZone.fromCode(rawStandingZone).code
                } else ""
                val standingPointObj = obj.optJSONObject("playerStandingPoint")
                val parsedStandingX = standingPointObj?.optDouble("x", -1.0)?.toFloat()
                    ?.takeIf { it in 0f..1f } ?: -1f
                val parsedStandingY = standingPointObj?.optDouble("y", -1.0)?.toFloat()
                    ?.takeIf { it in 0f..1f } ?: -1f

                parsed.add(
                    MistakeEntryEntity(
                        id = obj.optString("id").takeIf { it.isNotBlank() } ?: "imp_${UUID.randomUUID()}",
                        errorId = obj.optString("errorId").takeIf { it.isNotBlank() && it != "null" },
                        title = title,
                        cue = obj.optString("cue").takeIf { it.isNotBlank() } ?: "Stay Sharp Now",
                        drill = obj.optString("drill"),
                        reps = obj.optString("reps"),
                        zoneCode = parsedZone.code,
                        tapX = obj.optDouble("tapX", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                        tapY = obj.optDouble("tapY", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                        energyLevel = obj.optInt("energyLevel", 3).coerceIn(1, 5),
                        opponentPlaystyle = obj.optString("opponentPlaystyle"),
                        matchPhase = MatchPhase.fromCode(obj.optString("matchPhase", MatchPhase.MID_GAME.code)).code,
                        isPinned = finalPin,
                        cleanSessions = cleanSessions,
                        isMastered = isMastered,
                        isDemo = obj.optBoolean("isDemo", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        masteredAt = if (obj.isNull("masteredAt")) null else obj.optLong("masteredAt"),
                        notes = obj.optString("notes", ""),
                        shuttleLandingZone = parsedLandingZone.code,
                        landingMode = parsedLandingMode.code,
                        playerStandingZone = parsedStandingZone,
                        playerStandingX = parsedStandingX,
                        playerStandingY = parsedStandingY
                    )
                )
            }

            dao.deleteAll()
            if (parsed.isNotEmpty()) {
                dao.insertAll(parsed)
            }

            val parsedDiary = mutableListOf<DiaryEntryEntity>()
            val diaryArray = root.optJSONArray("diaryEntries")
            if (diaryArray != null) {
                for (i in 0 until diaryArray.length()) {
                    val obj = diaryArray.getJSONObject(i)
                    val dateIso = obj.optString("dateIso").trim()
                    if (dateIso.isEmpty()) continue
                    parsedDiary.add(
                        DiaryEntryEntity(
                            id = obj.optString("id").takeIf { it.isNotBlank() } ?: "diary_$dateIso",
                            dateIso = dateIso,
                            sessionType = DiarySessionType.fromName(obj.optString("sessionType", "PRACTICE")).name,
                            workedWell = obj.optString("workedWell", ""),
                            tomorrowTakeaway = obj.optString("tomorrowTakeaway", ""),
                            body = obj.optString("body", ""),
                            isDemo = obj.optBoolean("isDemo", false),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                diaryDao.deleteAll()
                if (parsedDiary.isNotEmpty()) {
                    diaryDao.insertAll(parsedDiary)
                }
            }

            val parsedCustomWorkouts = mutableListOf<CustomWorkoutEntity>()
            val customWorkoutsArray = root.optJSONArray("customWorkouts")
            if (customWorkoutsArray != null) {
                for (i in 0 until customWorkoutsArray.length()) {
                    val obj = customWorkoutsArray.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    val exercisesArr = obj.optJSONArray("exercises")
                    val exercises = buildList {
                        if (exercisesArr != null) {
                            for (j in 0 until exercisesArr.length()) {
                                exercisesArr.optJSONObject(j)
                                    ?.let { WorkoutExercise.fromJson(it) }
                                    ?.let { add(it) }
                            }
                        }
                    }
                    if (exercises.isEmpty()) continue
                    parsedCustomWorkouts.add(
                        CustomWorkoutEntity(
                            id = obj.optString("id").takeIf { it.isNotBlank() } ?: "cw_${UUID.randomUUID()}",
                            name = name,
                            focusTag = obj.optString("focusTag", "Custom").ifBlank { "Custom" },
                            exercisesJson = WorkoutExercise.listToJsonString(exercises),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                customWorkoutDao.deleteAll()
                if (parsedCustomWorkouts.isNotEmpty()) {
                    customWorkoutDao.insertAll(parsedCustomWorkouts)
                }
            }

            val parsedWorkoutLogs = mutableListOf<WorkoutLogEntity>()
            val workoutLogsArray = root.optJSONArray("workoutLogs")
            if (workoutLogsArray != null) {
                for (i in 0 until workoutLogsArray.length()) {
                    val obj = workoutLogsArray.getJSONObject(i)
                    val routineName = obj.optString("routineName").trim()
                    if (routineName.isEmpty()) continue
                    parsedWorkoutLogs.add(
                        WorkoutLogEntity(
                            id = obj.optString("id").takeIf { it.isNotBlank() } ?: "wlog_${UUID.randomUUID()}",
                            routineId = obj.optString("routineId", ""),
                            routineName = routineName,
                            focusTag = obj.optString("focusTag", "Conditioning"),
                            dateIso = obj.optString("dateIso").ifBlank { isoDateDaysAgo(0) },
                            durationSeconds = obj.optInt("durationSeconds", 60).coerceAtLeast(1),
                            effortRating = obj.optInt("effortRating", 3).coerceIn(1, 5),
                            completedSets = obj.optInt("completedSets", 1).coerceAtLeast(0),
                            totalSets = obj.optInt("totalSets", 1).coerceAtLeast(1),
                            completedAt = obj.optLong("completedAt", System.currentTimeMillis())
                        )
                    )
                }
                workoutLogDao.deleteAll()
                if (parsedWorkoutLogs.isNotEmpty()) {
                    workoutLogDao.insertAll(parsedWorkoutLogs)
                }
            }

            val datesArray = root.optJSONArray("activeDates")
            if (datesArray != null) {
                val dates = mutableListOf<String>()
                for (i in 0 until datesArray.length()) {
                    val d = datesArray.optString(i).trim()
                    if (d.isNotEmpty()) dates.add(d)
                }
                preferences.replaceActiveDates(dates)
            }

            root.optJSONObject("playerProfile")?.let { profileObj ->
                val focusList = mutableListOf<ErrorCategory>()
                val focusArr = profileObj.optJSONArray("focusAreas")
                if (focusArr != null) {
                    for (i in 0 until focusArr.length()) {
                        ErrorCategory.fromNameOrNull(focusArr.optString(i))?.let { focusList.add(it) }
                    }
                }
                val importedProfile = PlayerProfile(
                    name = profileObj.optString("name", ""),
                    dominantHand = DominantHand.fromName(profileObj.optString("dominantHand", "RIGHT")),
                    primaryFormat = PrimaryFormat.fromName(profileObj.optString("primaryFormat", "SINGLES")),
                    skillLevel = SkillLevel.fromName(profileObj.optString("skillLevel", "INTERMEDIATE")),
                    focusAreas = focusList.distinct().take(2).ifEmpty { listOf(ErrorCategory.FOOTWORK) },
                    weeklyGoalDays = profileObj.optInt("weeklyGoalDays", 4).coerceIn(1, 7)
                )
                preferences.savePlayerProfile(
                    profile = importedProfile,
                    markSetupComplete = root.optBoolean("hasCompletedSetup", true)
                )
            }

            preferences.markDemoSeeded()
            preferences.markDiaryDemoSeeded()
            parsed.size + parsedDiary.size + parsedCustomWorkouts.size + parsedWorkoutLogs.size
        }
    }

    private suspend fun recordActivityToday() {
        preferences.addActiveDates(listOf(isoDateDaysAgo(0)))
    }

    private suspend fun recordActivityDate(dateIso: String) {
        if (dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            preferences.addActiveDates(listOf(dateIso))
        }
    }

    fun calculateStreakCount(activeDates: Set<String>): Int {
        if (activeDates.isEmpty()) return 0
        val today = isoDateDaysAgo(0)
        val yesterday = isoDateDaysAgo(1)
        var offset = when {
            activeDates.contains(today) -> 0
            activeDates.contains(yesterday) -> 1
            else -> return 0
        }
        var streak = 0
        while (activeDates.contains(isoDateDaysAgo(offset))) {
            streak++
            offset++
        }
        return streak
    }

    fun buildLast7Days(activeDates: Set<String>): List<DayStreakStatus> {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortFormatter = SimpleDateFormat("EEEEE", Locale.US)
        val fullFormatter = SimpleDateFormat("EEE", Locale.US)
        val list = mutableListOf<DayStreakStatus>()
        for (daysAgo in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val date: Date = cal.time
            val iso = isoFormatter.format(date)
            list.add(
                DayStreakStatus(
                    isoDate = iso,
                    shortDayLabel = shortFormatter.format(date).uppercase(Locale.US),
                    fullDayLabel = fullFormatter.format(date),
                    isCompleted = activeDates.contains(iso),
                    isToday = daysAgo == 0
                )
            )
        }
        return list
    }

    private fun isoDateDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
}
