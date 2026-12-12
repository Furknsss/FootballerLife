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
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun screenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val dir = File(instrumentation.targetContext.filesDir, "ui-evidence").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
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
        screenshot("01-main-menu")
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
        screenshot("02-career-hub")
        compose.onNodeWithTag("bottom_nav_TAKVIM").performClick()
        screenshot("03-calendar")
        compose.onNodeWithTag("bottom_nav_LIG").performClick()
        screenshot("04-league")
        compose.onNodeWithTag("bottom_nav_HAYATIM").performClick()
    }
}
