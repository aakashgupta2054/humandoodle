package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.PlayPhase
import com.example.ui.DoodleCricketContent
import com.example.ui.theme.DoodleCricketTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Doodle Cricket 2", appName)
    }

    @Test
    fun `start screen displays scoreboard and play ball button`() {
        var started = false
        composeRule.setContent {
            DoodleCricketTheme {
                DoodleCricketContent(
                    state = MatchUiState(mode = GameMode.ENDLESS, phase = PlayPhase.READY_TO_START),
                    onPitchTap = {},
                    onSwingClick = {},
                    onSetSoundEnabled = {},
                    onSetCommentaryEnabled = {},
                    onSetAllAudioEnabled = {},
                    onPauseToggle = {},
                    onResumeClick = {},
                    onRestartClick = {},
                    onSelectMode = {},
                    onStartMatch = { started = true },
                    onChangeMode = {}
                )
            }
        }

        composeRule.onNodeWithTag("scoreboard_card").assertIsDisplayed()
        composeRule.onNodeWithTag("scoreboard_score_text").assertIsDisplayed()
        composeRule.onNodeWithTag("play_ball_button").assertIsDisplayed()
        composeRule.onNodeWithTag("play_ball_button").performClick()
        assertTrue(started)
    }

    @Test
    fun `active match allows tapping swing button and displays live score`() {
        var swung = false
        composeRule.setContent {
            DoodleCricketTheme {
                DoodleCricketContent(
                    state = MatchUiState(
                        mode = GameMode.TWO_OVERS,
                        phase = PlayPhase.BALL_IN_FLIGHT,
                        runs = 18,
                        wickets = 1,
                        ballsBowled = 5
                    ),
                    onPitchTap = { swung = true },
                    onSwingClick = { swung = true },
                    onSetSoundEnabled = {},
                    onSetCommentaryEnabled = {},
                    onSetAllAudioEnabled = {},
                    onPauseToggle = {},
                    onResumeClick = {},
                    onRestartClick = {},
                    onSelectMode = {},
                    onStartMatch = {},
                    onChangeMode = {}
                )
            }
        }

        composeRule.onNodeWithText("18 / 1").assertIsDisplayed()
        composeRule.onNodeWithText("0.5/2").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("swing_button").performClick()
        assertTrue(swung)
    }

    @Test
    fun `paused match displays pause overlay and triggers resume`() {
        var resumed = false
        composeRule.setContent {
            DoodleCricketTheme {
                DoodleCricketContent(
                    state = MatchUiState(
                        mode = GameMode.ENDLESS,
                        phase = PlayPhase.BALL_IN_FLIGHT,
                        runs = 24,
                        wickets = 0,
                        isPaused = true
                    ),
                    onPitchTap = {},
                    onSwingClick = {},
                    onSetSoundEnabled = {},
                    onSetCommentaryEnabled = {},
                    onSetAllAudioEnabled = {},
                    onPauseToggle = { resumed = true },
                    onResumeClick = { resumed = true },
                    onRestartClick = {},
                    onSelectMode = {},
                    onStartMatch = {},
                    onChangeMode = {}
                )
            }
        }

        composeRule.onNodeWithTag("paused_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("resume_button").performClick()
        assertTrue(resumed)
    }

    @Test
    fun `tapping sound icon opens audio and commentary settings dialog`() {
        composeRule.setContent {
            DoodleCricketTheme {
                DoodleCricketContent(
                    state = MatchUiState(mode = GameMode.ENDLESS, phase = PlayPhase.READY_TO_START),
                    onPitchTap = {},
                    onSwingClick = {},
                    onSetSoundEnabled = {},
                    onSetCommentaryEnabled = {},
                    onSetAllAudioEnabled = {},
                    onPauseToggle = {},
                    onResumeClick = {},
                    onRestartClick = {},
                    onSelectMode = {},
                    onStartMatch = {},
                    onChangeMode = {}
                )
            }
        }

        composeRule.onNodeWithTag("sound_toggle_button").performClick()
        composeRule.onNodeWithTag("audio_settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("sound_effects_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("commentary_switch").assertIsDisplayed()
    }
}
