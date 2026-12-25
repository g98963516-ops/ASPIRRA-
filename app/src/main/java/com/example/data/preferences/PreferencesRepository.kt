package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aspirraDataStore by preferencesDataStore(name = "aspirra_prefs")

data class UserPrefs(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val reducedMotion: Boolean = false,
    val activeUserId: String = "",
    val activeUserEmail: String = "",
    val isOfflineWorkspace: Boolean = false,
    val supabaseAccessToken: String = "",
    val supabaseRefreshToken: String = "",
    val onboardingComplete: Boolean = false,
    val studyRemindersEnabled: Boolean = true,
    val homeworkRemindersEnabled: Boolean = true,
    val revisionRemindersEnabled: Boolean = true,
    val testRemindersEnabled: Boolean = true,
    val goalRemindersEnabled: Boolean = true,
    val dailyGoalMinutes: Int = 240,
    val focusDurationMinutes: Int = 45,
    val breakDurationMinutes: Int = 10,
    val lastSyncTimestamp: Long = 0L,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_USER_EMAIL = stringPreferencesKey("active_user_email")
        val IS_OFFLINE_WORKSPACE = booleanPreferencesKey("is_offline_workspace")
        val ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val STUDY_REM = booleanPreferencesKey("rem_study")
        val HOMEWORK_REM = booleanPreferencesKey("rem_homework")
        val REVISION_REM = booleanPreferencesKey("rem_revision")
        val TEST_REM = booleanPreferencesKey("rem_test")
        val GOAL_REM = booleanPreferencesKey("rem_goal")
        val DAILY_GOAL_MIN = intPreferencesKey("daily_goal_minutes")
        val FOCUS_MIN = intPreferencesKey("focus_duration_minutes")
        val BREAK_MIN = intPreferencesKey("break_duration_minutes")
        val LAST_SYNC = stringPreferencesKey("last_sync_ts")
    }

    val prefsFlow: Flow<UserPrefs> = context.aspirraDataStore.data.map { p ->
        UserPrefs(
            themePreference = runCatching {
                ThemePreference.valueOf(p[Keys.THEME] ?: ThemePreference.DARK.name)
            }.getOrDefault(ThemePreference.DARK),
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            activeUserId = p[Keys.ACTIVE_USER_ID] ?: "",
            activeUserEmail = p[Keys.ACTIVE_USER_EMAIL] ?: "",
            isOfflineWorkspace = p[Keys.IS_OFFLINE_WORKSPACE] ?: false,
            supabaseAccessToken = p[Keys.ACCESS_TOKEN] ?: "",
            supabaseRefreshToken = p[Keys.REFRESH_TOKEN] ?: "",
            onboardingComplete = p[Keys.ONBOARDING_COMPLETE] ?: false,
            studyRemindersEnabled = p[Keys.STUDY_REM] ?: true,
            homeworkRemindersEnabled = p[Keys.HOMEWORK_REM] ?: true,
            revisionRemindersEnabled = p[Keys.REVISION_REM] ?: true,
            testRemindersEnabled = p[Keys.TEST_REM] ?: true,
            goalRemindersEnabled = p[Keys.GOAL_REM] ?: true,
            dailyGoalMinutes = p[Keys.DAILY_GOAL_MIN] ?: 240,
            focusDurationMinutes = p[Keys.FOCUS_MIN] ?: 45,
            breakDurationMinutes = p[Keys.BREAK_MIN] ?: 10,
            lastSyncTimestamp = p[Keys.LAST_SYNC]?.toLongOrNull() ?: 0L,
        )
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.aspirraDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.aspirraDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun saveOfflineWorkspaceSession() {
        context.aspirraDataStore.edit {
            it[Keys.ACTIVE_USER_ID] = "local_user"
            it[Keys.ACTIVE_USER_EMAIL] = ""
            it[Keys.IS_OFFLINE_WORKSPACE] = true
            it[Keys.ACCESS_TOKEN] = ""
            it[Keys.REFRESH_TOKEN] = ""
        }
    }

    suspend fun saveSupabaseSession(userId: String, email: String, accessToken: String, refreshToken: String) {
        context.aspirraDataStore.edit {
            it[Keys.ACTIVE_USER_ID] = userId
            it[Keys.ACTIVE_USER_EMAIL] = email
            it[Keys.IS_OFFLINE_WORKSPACE] = false
            it[Keys.ACCESS_TOKEN] = accessToken
            it[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        context.aspirraDataStore.edit { it[Keys.ONBOARDING_COMPLETE] = done }
    }

    suspend fun clearSession() {
        context.aspirraDataStore.edit {
            it[Keys.ACTIVE_USER_ID] = ""
            it[Keys.ACTIVE_USER_EMAIL] = ""
            it[Keys.IS_OFFLINE_WORKSPACE] = false
            it[Keys.ACCESS_TOKEN] = ""
            it[Keys.REFRESH_TOKEN] = ""
            it[Keys.ONBOARDING_COMPLETE] = false
        }
    }

    suspend fun updateReminderPrefs(
        study: Boolean,
        homework: Boolean,
        revision: Boolean,
        test: Boolean,
        goal: Boolean,
    ) {
        context.aspirraDataStore.edit {
            it[Keys.STUDY_REM] = study
            it[Keys.HOMEWORK_REM] = homework
            it[Keys.REVISION_REM] = revision
            it[Keys.TEST_REM] = test
            it[Keys.GOAL_REM] = goal
        }
    }

    suspend fun updateFocusDurations(focusMin: Int, breakMin: Int, dailyGoalMin: Int) {
        context.aspirraDataStore.edit {
            it[Keys.FOCUS_MIN] = focusMin.coerceIn(5, 180)
            it[Keys.BREAK_MIN] = breakMin.coerceIn(1, 60)
            it[Keys.DAILY_GOAL_MIN] = dailyGoalMin.coerceIn(30, 960)
        }
    }

    suspend fun updateLastSync(timestamp: Long) {
        context.aspirraDataStore.edit { it[Keys.LAST_SYNC] = timestamp.toString() }
    }
}
