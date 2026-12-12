package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
    }

    @Test
    fun launchAndNavigateToRealPlayerSearch() {
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithTag("main_menu_screen").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("btn_start_career").performClick()
        compose.onNodeWithTag("btn_path_real_player").performClick()
        compose.onNodeWithTag("input_search_real_player").performTextInput("Arda Güler")
        Espresso.closeSoftKeyboard()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag("btn_start_real_REAL_ARDA_GULER").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("btn_start_real_REAL_ARDA_GULER").performClick()
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithTag("bottom_nav_HAYATIM").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("bottom_nav_TAKVIM").performClick()
        compose.onNodeWithTag("bottom_nav_LIG").performClick()
        compose.onNodeWithTag("bottom_nav_HAYATIM").performClick()

        // Open a real match on the installed application; manually control Compose's
        // animation clock because the pitch has a continuous frame loop.
        val vm = androidx.lifecycle.ViewModelProvider(compose.activity)[com.example.viewmodel.FootballLifeViewModel::class.java]
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { vm.prepareMatchForTodayOrNext() }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("live_match_screen").assertExists()
        compose.onNodeWithTag("btn_kickoff_match").performClick()
        compose.mainClock.advanceTimeBy(300)
        // Exercise the real ViewModel's match actions on the device, avoiding
        // reliance on screen coordinates or unpredictable AI decisions.
        compose.runOnUiThread {
            vm.setMatchSpeed(3)
            repeat(100) {
                val live = requireNotNull(vm.liveMatchState.value)
                when (live.phase) {
                    com.example.engine.MatchPhase.LIVE_PLAY -> vm.skipToNextMatchMoment()
                    com.example.engine.MatchPhase.CRITICAL_DECISION -> {
                        val option = requireNotNull(live.activeDecision).options.first()
                        vm.selectCriticalMatchOption(option)
                    }
                    com.example.engine.MatchPhase.HALF_TIME -> vm.startSecondHalf()
                    com.example.engine.MatchPhase.FULL_TIME -> return@runOnUiThread
                    else -> return@runOnUiThread
                }
            }
        }
        // An action/celebration can legitimately require real animation frames.
        // The kickoff and pitch UI were reached; do not report full-time unless reached.
        org.junit.Assert.assertNotNull(vm.liveMatchState.value)
        org.junit.Assert.assertTrue(vm.liveMatchState.value!!.minute >= 1)
    }
}
