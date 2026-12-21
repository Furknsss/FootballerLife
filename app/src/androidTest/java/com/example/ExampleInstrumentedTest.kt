package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.example.engine.MatchPhase
import com.example.engine.match.PitchPoint
import com.example.ui.screens.match.Match3DCamera
import com.example.viewmodel.FootballLifeViewModel
import android.os.SystemClock
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun screenshot(name: String, requiredTag: String? = null) {
        if (requiredTag != null) {
            val deadline = SystemClock.elapsedRealtime() + 10_000L
            while (SystemClock.elapsedRealtime() < deadline) {
                if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeBy(100)
                if (compose.onAllNodesWithTag(requiredTag).fetchSemanticsNodes().isNotEmpty()) break
                SystemClock.sleep(60)
            }
            compose.onNodeWithTag(requiredTag).assertExists()
        }
        if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        // Semantics can precede the actual SurfaceFlinger buffer swap.
        SystemClock.sleep(350)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val dir = File(instrumentation.targetContext.filesDir, "ui-evidence").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test
    fun kitSurvivesActivityRecreation() {
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithTag("main_menu_screen").fetchSemanticsNodes().isNotEmpty()
        }
        fun openSettings() {
            compose.onNodeWithTag("btn_settings").performScrollTo().performClick()
            compose.onNodeWithTag("settings_screen").assertExists()
        }
        val vm = compose.runOnUiThread {
            androidx.lifecycle.ViewModelProvider(compose.activity)[FootballLifeViewModel::class.java]
        }
        fun activeKit() = vm.userSettings.value.kitTheme
        openSettings()
        val original = activeKit()
        val next = if (original == "ICE") "SOLAR" else "ICE"
        try {
            compose.onNodeWithTag("kit_$next").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 5_000) { activeKit() == next }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithTag("kit_$next").assertIsSelected()
            assertEquals(next, activeKit())
        } finally {
            compose.onNodeWithTag("kit_$original").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 5_000) { activeKit() == original }
        }
    }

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
        screenshot("01-main-menu", "main_menu_screen")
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
        screenshot("02-career-hub", "player_hub_screen")
        compose.onNodeWithTag("bottom_nav_TAKVIM").performClick()
        screenshot("03-calendar", "calendar_screen")
        compose.onNodeWithTag("bottom_nav_LIG").performClick()
        screenshot("04-league", "league_world_screen")
        compose.onNodeWithTag("bottom_nav_HAYATIM").performClick()

        // Continue through the real installed app, not a mocked match screen.
        val vm = androidx.lifecycle.ViewModelProvider(compose.activity)[FootballLifeViewModel::class.java]
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { vm.prepareMatchForTodayOrNext() }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("live_match_screen").assertExists()
        screenshot("05-match-lobby", "btn_kickoff_match")
        compose.onNodeWithTag("btn_kickoff_match").performClick()
        compose.mainClock.advanceTimeBy(300)
        screenshot("06-match-2d", "pitch_2d_canvas")

        var usedSwipe = false
        val deadline = SystemClock.elapsedRealtime() + 120_000L
        while (SystemClock.elapsedRealtime() < deadline) {
            val live = requireNotNull(vm.liveMatchState.value)
            when (live.phase) {
                MatchPhase.LIVE_PLAY -> compose.runOnUiThread { vm.skipToNextMatchMoment() }
                MatchPhase.HALF_TIME -> compose.runOnUiThread { vm.startSecondHalf() }
                MatchPhase.CRITICAL_DECISION -> {
                    compose.mainClock.advanceTimeBy(600)
                    if (!usedSwipe) {
                        SystemClock.sleep(400) // allow the native GL surface to draw
                        screenshot("07-match-3d-decision", "pitch_real_3d")
                        val inst = InstrumentationRegistry.getInstrumentation()
                        val evidenceDir = File(inst.targetContext.filesDir, "ui-evidence")
                        for (command in listOf("gfxinfo", "meminfo")) {
                            val descriptor = inst.uiAutomation.executeShellCommand("dumpsys $command ${inst.targetContext.packageName}")
                            android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
                                File(evidenceDir, "$command-live.txt").outputStream().use { output -> input.copyTo(output) }
                            }
                        }
                        val previous = live.userDecisionsTotal
                        compose.onNodeWithTag("pitch_gesture_input").performTouchInput {
                            val w = width.toFloat()
                            val h = height.toFloat()
                            val origin = requireNotNull(Match3DCamera.project(PitchPoint(live.ball.x, live.ball.y), live, w, h))
                            val direction = if (live.userIsHome) 1f else -1f
                            val candidates = listOf(
                                PitchPoint(if (live.userIsHome) 97f else 3f, 50f),
                                PitchPoint((live.ball.x + direction * 15f).coerceIn(1f, 99f), (live.ball.y + 10f).coerceIn(2f, 98f)),
                                PitchPoint((live.ball.x - direction * 15f).coerceIn(1f, 99f), (live.ball.y - 10f).coerceIn(2f, 98f))
                            )
                            val target = requireNotNull(candidates.mapNotNull { Match3DCamera.project(it, live, w, h) }
                                .firstOrNull { it.x in 5f..(w-5f) && it.y in 5f..(h-5f) && (it-origin).getDistance() > 35f })
                            swipe(origin, target, durationMillis = 450)
                        }
                        compose.mainClock.advanceTimeBy(300)
                        org.junit.Assert.assertTrue("Swipe must commit a tactical decision", requireNotNull(vm.liveMatchState.value).userDecisionsTotal > previous)
                        usedSwipe = true
                        screenshot("08-match-3d-result")
                    } else {
                        compose.runOnUiThread { vm.selectCriticalMatchOption(requireNotNull(live.activeDecision).options.first()) }
                    }
                }
                MatchPhase.FULL_TIME -> {
                    compose.mainClock.advanceTimeBy(400)
                    screenshot("09-match-full-time", "btn_finish_match_to_locker")
                    org.junit.Assert.assertTrue("At least one actual swipe must be exercised", usedSwipe)
                    val fixtureId = live.fixture.id
                    compose.runOnUiThread { vm.finishMatchAndCommitResults() }
                    compose.mainClock.advanceTimeBy(600)
                    org.junit.Assert.assertTrue(requireNotNull(vm.activeCareer.value).fixtures.first { it.id == fixtureId }.played)
                    screenshot("10-post-match", "post_match_locker_screen")
                    return
                }
                else -> Unit
            }
            compose.mainClock.advanceTimeBy(100)
            SystemClock.sleep(150)
        }
        org.junit.Assert.fail("Match did not reach full-time within 120 seconds")
    }
}
