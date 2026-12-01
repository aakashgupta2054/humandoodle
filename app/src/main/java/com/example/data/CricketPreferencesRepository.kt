package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cricketDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "doodle_cricket_prefs"
)

data class CricketPreferences(
    val bestEndless: Int = 0,
    val bestTwoOvers: Int = 0,
    val bestFiveOvers: Int = 0,
    val soundEnabled: Boolean = true,
    val commentaryEnabled: Boolean = true
) {
    fun bestFor(mode: GameMode): Int = when (mode) {
        GameMode.ENDLESS -> bestEndless
        GameMode.TWO_OVERS -> bestTwoOvers
        GameMode.FIVE_OVERS -> bestFiveOvers
    }
}

class CricketPreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_ENDLESS = intPreferencesKey("best_endless")
        val BEST_TWO_OVERS = intPreferencesKey("best_two_overs")
        val BEST_FIVE_OVERS = intPreferencesKey("best_five_overs")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val COMMENTARY_ENABLED = booleanPreferencesKey("commentary_enabled")
    }

    val preferencesFlow: Flow<CricketPreferences> = context.cricketDataStore.data.map { prefs ->
        CricketPreferences(
            bestEndless = prefs[Keys.BEST_ENDLESS] ?: 0,
            bestTwoOvers = prefs[Keys.BEST_TWO_OVERS] ?: 0,
            bestFiveOvers = prefs[Keys.BEST_FIVE_OVERS] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            commentaryEnabled = prefs[Keys.COMMENTARY_ENABLED] ?: true
        )
    }

    suspend fun updateBestScoreIfHigher(mode: GameMode, score: Int) {
        context.cricketDataStore.edit { prefs ->
            val key = when (mode) {
                GameMode.ENDLESS -> Keys.BEST_ENDLESS
                GameMode.TWO_OVERS -> Keys.BEST_TWO_OVERS
                GameMode.FIVE_OVERS -> Keys.BEST_FIVE_OVERS
            }
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.cricketDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setCommentaryEnabled(enabled: Boolean) {
        context.cricketDataStore.edit { prefs ->
            prefs[Keys.COMMENTARY_ENABLED] = enabled
        }
    }
}
