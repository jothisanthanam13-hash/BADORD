package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DominantHand
import com.example.data.model.ErrorCategory
import com.example.data.model.PlayerProfile
import com.example.data.model.PrimaryFormat
import com.example.data.model.SkillLevel
import com.example.util.PracticeRepsAggregator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.badordDataStore: DataStore<Preferences> by preferencesDataStore(name = "badord_prefs")

data class BadordPrefsState(
    val isDarkTheme: Boolean = true,
    val customLogoPath: String? = null,
    val hasSeededDemo: Boolean = false,
    val hasSeededDiaryDemo: Boolean = false,
    val hasCompletedSetup: Boolean = false,
    val playerProfile: PlayerProfile = PlayerProfile(),
    val activeDates: Set<String> = emptySet(),
    val todayCheckedRepKeys: Set<String> = emptySet()
)

class BadordPreferences(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val BADORD_LOGO = stringPreferencesKey("badord_logo")
        val LEGACY_CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_path")
        val HAS_SEEDED_DEMO = booleanPreferencesKey("has_seeded_demo")
        val HAS_SEEDED_DIARY_DEMO = booleanPreferencesKey("has_seeded_diary_demo")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val DOMINANT_HAND = stringPreferencesKey("dominant_hand")
        val PRIMARY_FORMAT = stringPreferencesKey("primary_format")
        val SKILL_LEVEL = stringPreferencesKey("skill_level")
        val FOCUS_AREAS_CSV = stringPreferencesKey("focus_areas_csv")
        val WEEKLY_GOAL_DAYS = intPreferencesKey("weekly_goal_days")
        val ACTIVE_DATES_CSV = stringPreferencesKey("active_dates_csv")
        val CHECKLIST_DATE = stringPreferencesKey("checklist_date")
        val CHECKLIST_KEYS_ENCODED = stringPreferencesKey("checklist_keys_encoded")
    }

    private val keySeparator = "\u001F"

    val prefsFlow: Flow<BadordPrefsState> = context.badordDataStore.data.map { prefs ->
        val rawDates = prefs[Keys.ACTIVE_DATES_CSV].orEmpty()
        val parsedDates = if (rawDates.isBlank()) {
            emptySet()
        } else {
            rawDates.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }

        val today = PracticeRepsAggregator.todayIsoDate()
        val storedChecklistDate = prefs[Keys.CHECKLIST_DATE]
        val checkedRepKeys = if (storedChecklistDate == today) {
            prefs[Keys.CHECKLIST_KEYS_ENCODED]
                .orEmpty()
                .split(keySeparator)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        } else {
            emptySet()
        }

        val rawFocus = prefs[Keys.FOCUS_AREAS_CSV].orEmpty()
        val parsedFocus = rawFocus
            .split(",")
            .mapNotNull { ErrorCategory.fromNameOrNull(it) }
            .distinct()
            .take(2)
            .ifEmpty { listOf(ErrorCategory.FOOTWORK) }

        val profile = PlayerProfile(
            name = prefs[Keys.PLAYER_NAME].orEmpty(),
            dominantHand = DominantHand.fromName(prefs[Keys.DOMINANT_HAND].orEmpty()),
            primaryFormat = PrimaryFormat.fromName(prefs[Keys.PRIMARY_FORMAT].orEmpty()),
            skillLevel = SkillLevel.fromName(prefs[Keys.SKILL_LEVEL].orEmpty()),
            focusAreas = parsedFocus,
            weeklyGoalDays = (prefs[Keys.WEEKLY_GOAL_DAYS] ?: 4).coerceIn(1, 7)
        )

        BadordPrefsState(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            customLogoPath = (prefs[Keys.BADORD_LOGO] ?: prefs[Keys.LEGACY_CUSTOM_LOGO_PATH])?.takeIf { it.isNotBlank() },
            hasSeededDemo = prefs[Keys.HAS_SEEDED_DEMO] ?: false,
            hasSeededDiaryDemo = prefs[Keys.HAS_SEEDED_DIARY_DEMO] ?: false,
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            playerProfile = profile,
            activeDates = parsedDates,
            todayCheckedRepKeys = checkedRepKeys
        )
    }

    suspend fun getSnapshot(): BadordPrefsState = prefsFlow.first()

    suspend fun setDarkTheme(isDark: Boolean) {
        context.badordDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun savePlayerProfile(profile: PlayerProfile, markSetupComplete: Boolean) {
        context.badordDataStore.edit { prefs ->
            prefs[Keys.PLAYER_NAME] = profile.name.trim()
            prefs[Keys.DOMINANT_HAND] = profile.dominantHand.name
            prefs[Keys.PRIMARY_FORMAT] = profile.primaryFormat.name
            prefs[Keys.SKILL_LEVEL] = profile.skillLevel.name
            prefs[Keys.FOCUS_AREAS_CSV] = profile.focusAreas
                .distinct()
                .take(2)
                .joinToString(",") { it.name }
            prefs[Keys.WEEKLY_GOAL_DAYS] = profile.weeklyGoalDays.coerceIn(1, 7)
            if (markSetupComplete) {
                prefs[Keys.HAS_COMPLETED_SETUP] = true
            }
        }
    }

    suspend fun setCustomLogoPath(path: String?) {
        context.badordDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.BADORD_LOGO)
                prefs.remove(Keys.LEGACY_CUSTOM_LOGO_PATH)
            } else {
                prefs[Keys.BADORD_LOGO] = path
                prefs.remove(Keys.LEGACY_CUSTOM_LOGO_PATH)
            }
        }
    }

    suspend fun markDemoSeeded() {
        context.badordDataStore.edit { it[Keys.HAS_SEEDED_DEMO] = true }
    }

    suspend fun markDiaryDemoSeeded() {
        context.badordDataStore.edit { it[Keys.HAS_SEEDED_DIARY_DEMO] = true }
    }

    suspend fun addActiveDates(dates: Collection<String>) {
        context.badordDataStore.edit { prefs ->
            val current = prefs[Keys.ACTIVE_DATES_CSV]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            current.addAll(dates)
            prefs[Keys.ACTIVE_DATES_CSV] = current.sorted().joinToString(",")
        }
    }

    suspend fun replaceActiveDates(dates: Collection<String>) {
        context.badordDataStore.edit { prefs ->
            val cleaned = dates.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            prefs[Keys.ACTIVE_DATES_CSV] = cleaned.sorted().joinToString(",")
        }
    }

    suspend fun toggleTodayRepChecked(repKey: String) {
        val today = PracticeRepsAggregator.todayIsoDate()
        context.badordDataStore.edit { prefs ->
            val current = if (prefs[Keys.CHECKLIST_DATE] == today) {
                prefs[Keys.CHECKLIST_KEYS_ENCODED]
                    .orEmpty()
                    .split(keySeparator)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
            if (!current.add(repKey)) {
                current.remove(repKey)
            }
            prefs[Keys.CHECKLIST_DATE] = today
            prefs[Keys.CHECKLIST_KEYS_ENCODED] = current.joinToString(keySeparator)
        }
    }

    suspend fun clearTodayRepsChecklist() {
        val today = PracticeRepsAggregator.todayIsoDate()
        context.badordDataStore.edit { prefs ->
            prefs[Keys.CHECKLIST_DATE] = today
            prefs[Keys.CHECKLIST_KEYS_ENCODED] = ""
        }
    }
}
