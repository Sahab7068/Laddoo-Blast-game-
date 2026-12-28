package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ads.AudienceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.laddooDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "laddoo_blast_progress"
)

data class SavedProgress(
    val coins: Int = 200,
    val hammers: Int = 3,
    val eventPoints: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val audienceMode: AudienceMode = AudienceMode.GENERAL,
    val totalCompletedLevels: Int = 0,
    val lastInterstitialAtMs: Long = 0L,
    val lastAppOpenAtMs: Long = 0L,
    val completedAtLastInterstitial: Int = 0
)

class GameProgressStore(private val context: Context) {

    private object Keys {
        val COINS = intPreferencesKey("coins")
        val HAMMERS = intPreferencesKey("hammers")
        val EVENT_POINTS = intPreferencesKey("event_points")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUDIENCE_MODE = stringPreferencesKey("audience_mode")
        val TOTAL_COMPLETED = intPreferencesKey("total_completed_levels")
        val LAST_INTERSTITIAL_AT = longPreferencesKey("last_interstitial_at_ms")
        val LAST_APP_OPEN_AT = longPreferencesKey("last_app_open_at_ms")
        val COMPLETED_AT_LAST_INTERSTITIAL = intPreferencesKey("completed_at_last_interstitial")
    }

    val progress: Flow<SavedProgress> = context.laddooDataStore.data.map { prefs ->
        val mode = prefs[Keys.AUDIENCE_MODE]?.let { raw ->
            runCatching { AudienceMode.valueOf(raw) }.getOrNull()
        } ?: AudienceMode.GENERAL
        SavedProgress(
            coins = prefs[Keys.COINS] ?: 200,
            hammers = prefs[Keys.HAMMERS] ?: 3,
            eventPoints = prefs[Keys.EVENT_POINTS] ?: 0,
            highestUnlockedLevel = prefs[Keys.HIGHEST_LEVEL] ?: 1,
            levelStars = parseStarsCsv(prefs[Keys.LEVEL_STARS].orEmpty()),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            audienceMode = mode,
            totalCompletedLevels = prefs[Keys.TOTAL_COMPLETED] ?: 0,
            lastInterstitialAtMs = prefs[Keys.LAST_INTERSTITIAL_AT] ?: 0L,
            lastAppOpenAtMs = prefs[Keys.LAST_APP_OPEN_AT] ?: 0L,
            completedAtLastInterstitial = prefs[Keys.COMPLETED_AT_LAST_INTERSTITIAL] ?: 0
        )
    }

    suspend fun recordLevelWin(
        levelNumber: Int,
        stars: Int,
        coinsEarned: Int,
        isBonusChallenge: Boolean
    ) {
        context.laddooDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 200
            prefs[Keys.COINS] = currentCoins + coinsEarned
            if (!isBonusChallenge) {
                val map = parseStarsCsv(prefs[Keys.LEVEL_STARS].orEmpty()).toMutableMap()
                val prev = map[levelNumber] ?: 0
                if (stars > prev) map[levelNumber] = stars
                prefs[Keys.LEVEL_STARS] = toStarsCsv(map)

                val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
                if (levelNumber >= highest && levelNumber < 15) {
                    prefs[Keys.HIGHEST_LEVEL] = levelNumber + 1
                }
            }
        }
    }

    suspend fun grantBonusReward(coins: Int, hammers: Int, eventPoints: Int) {
        context.laddooDataStore.edit { prefs ->
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 200) + coins
            prefs[Keys.HAMMERS] = (prefs[Keys.HAMMERS] ?: 3) + hammers
            prefs[Keys.EVENT_POINTS] = (prefs[Keys.EVENT_POINTS] ?: 0) + eventPoints
        }
    }

    suspend fun consumeHammer(): Boolean {
        var used = false
        context.laddooDataStore.edit { prefs ->
            val count = prefs[Keys.HAMMERS] ?: 3
            if (count > 0) {
                prefs[Keys.HAMMERS] = count - 1
                used = true
            }
        }
        return used
    }

    suspend fun buyHammerWithCoins(cost: Int = 120): Boolean {
        var bought = false
        context.laddooDataStore.edit { prefs ->
            val coins = prefs[Keys.COINS] ?: 200
            if (coins >= cost) {
                prefs[Keys.COINS] = coins - cost
                prefs[Keys.HAMMERS] = (prefs[Keys.HAMMERS] ?: 3) + 1
                bought = true
            }
        }
        return bought
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.laddooDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.laddooDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAudienceMode(mode: AudienceMode) {
        context.laddooDataStore.edit { it[Keys.AUDIENCE_MODE] = mode.name }
    }

    suspend fun saveAdFrequency(
        totalCompleted: Int,
        lastInterstitialAt: Long,
        lastAppOpenAt: Long,
        completedAtLastInterstitial: Int
    ) {
        context.laddooDataStore.edit { prefs ->
            prefs[Keys.TOTAL_COMPLETED] = totalCompleted
            prefs[Keys.LAST_INTERSTITIAL_AT] = lastInterstitialAt
            prefs[Keys.LAST_APP_OPEN_AT] = lastAppOpenAt
            prefs[Keys.COMPLETED_AT_LAST_INTERSTITIAL] = completedAtLastInterstitial
        }
    }

    private fun parseStarsCsv(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val lvl = parts[0].toIntOrNull()
                    val s = parts[1].toIntOrNull()
                    if (lvl != null && s != null) lvl to s else null
                } else null
            }.toMap()
    }

    private fun toStarsCsv(map: Map<Int, Int>): String {
        return map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
    }
}
