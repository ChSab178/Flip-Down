package com.flipanddown.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.flipanddown.app.data.*
import com.flipanddown.app.domain.*
import com.flipanddown.app.service.ReminderAccess
import com.flipanddown.app.ui.home.Home
import com.flipanddown.app.ui.insights.Insights
import com.flipanddown.app.ui.onboarding.Welcome
import com.flipanddown.app.ui.session.SessionScreen
import com.flipanddown.app.ui.settings.SettingsScreen
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.state.Dashboard
import com.flipanddown.app.ui.theme.FlipTheme
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import java.time.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PersonalizationDeviceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val prefs =
        object : SettingsRepository {
            override val options = MutableStateFlow(Options())

            override suspend fun save(key: String, value: Any) {
                options.value = Options(options.value.values + (key to value.toString()))
            }
        }

    private fun show(content: @Composable (Options, AppModel) -> Unit) {
        val application = rule.activity.application
        val repo =
            EntryPointAccessors.fromApplication(application, ReminderAccess::class.java).sessions()
        val vm = AppModel(application, repo, prefs)
        rule.setContent {
            val o by prefs.options.collectAsState()
            FlipTheme(o.int("theme"), o.int("accent")) { content(o, vm) }
        }
    }

    private fun guide() {
        val button = R.string.app_info
        rule.onNodeWithText(rule.activity.getString(button)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun onboardingGuideAndTheme() {
        show { o, vm -> Welcome(o, vm, {}, true) }
        rule.onNodeWithText("Skip").performClick()
        rule.onNodeWithText("System").performScrollTo().performClick()
        rule.onNodeWithText("Sage").performClick()
        rule.waitUntil(5000) { prefs.options.value.int("theme") == 4 }
        guide()
    }

    @Test
    fun customLabel() {
        show { o, vm ->
            Home(Dashboard(emptyList(), o, LocalDate.now(), ZoneId.systemDefault()), vm)
        }
        rule.onNodeWithText("No label", substring = true).performClick()
        rule
            .onNodeWithText("Add custom label", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        rule.onNode(hasSetTextAction()).performTextInput("Sketchbook")
        rule.onNodeWithText("Save and select").performScrollTo().performClick()
        rule.waitUntil(5000) { prefs.options.value.customLabels == listOf("Sketchbook") }
        rule.onNodeWithText("Sketchbook", substring = true).assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription("Remove Sketchbook").performScrollTo().performClick()
        rule.onNodeWithText("Remove").performClick()
        rule.waitUntil(5000) { prefs.options.value.customLabels.isEmpty() }
    }

    @Test
    fun settingsGuide() {
        show { o, vm ->
            SettingsScreen(
                Dashboard(emptyList(), o, LocalDate.now(), ZoneId.systemDefault()),
                vm,
                {},
                {},
            )
        }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Keep the timer running"))
        guide()
    }

    @Test
    fun customAccentValidation() {
        show { o, vm -> Welcome(o, vm, {}, true) }
        rule.onNodeWithText("Skip").performClick()
        rule.onNodeWithText("Custom accent").performScrollTo().performClick()
        rule.onNodeWithText("Fine-tune RGB or hex").performScrollTo().performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("xyz")
        rule.onNodeWithText("Use color").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("#12AB56")
        rule.onNodeWithText("Use color").performScrollTo().performClick()
        rule.waitUntil(5000) { prefs.options.value.int("accent") == 0xFF12AB56.toInt() }
    }

    @Test
    fun touchPickerSavesWithoutKeyboard() {
        show { o, vm -> Welcome(o, vm, {}, true) }
        rule.onNodeWithText("Skip").performClick()
        rule.onNodeWithText("Custom accent").performScrollTo().performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.onNodeWithContentDescription("Pick a hue").performScrollTo().performTouchInput {
            click(center)
        }
        rule.onNodeWithContentDescription("Pick a shade").performScrollTo().performTouchInput {
            click(center)
        }
        rule.onNodeWithText("Use color").performScrollTo().performClick()
        rule.waitUntil(5000) { prefs.options.value.int("accent") < 0 }
        val rgb = prefs.options.value.int("accent")
        assertTrue(((rgb ushr 16) and 255) in 61..67)
        assertTrue(((rgb ushr 8) and 255) in 125..131)
        assertTrue((rgb and 255) in 125..131)
    }

    @Test
    fun compactTimerKeepsActionsReachable() {
        show { o, vm ->
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, 1.5f)
            ) {
                Box(Modifier.size(280.dp, 350.dp)) {
                    Home(Dashboard(emptyList(), o, LocalDate.now(), ZoneId.systemDefault()), vm)
                }
            }
        }
        rule.onNodeWithText("Start").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Custom").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithText("Done").performScrollTo().assertIsDisplayed()
    }

    // Explicit opt-in. Only capture the tagged app surface with synthetic local data.
    @Test
    fun documentationScreens() {
        org.junit.Assume.assumeTrue(
            InstrumentationRegistry.getArguments().getString("screenshots") == "true"
        )
        val zone = ZoneId.of("UTC")
        val date = LocalDate.of(2026, 12, 16)
        val rows =
            (0L..80L)
                .filter { it < 6 || (it % 5 != 1L && it % 7 != 0L) }
                .map { day ->
                    val end =
                        date.minusDays(day).atTime(11, 30).atZone(zone).toInstant().toEpochMilli()
                    val duration = (if (day == 0L) 45L else (day * 37L % 112L) + 15L) * 60000L
                    Session(
                        "sample-$day",
                        end - duration,
                        end,
                        duration,
                        duration,
                        Status.COMPLETED,
                        0,
                        "Reading",
                    )
                }
        var screen by mutableStateOf("timer")
        show { o, vm ->
            val data = remember { Dashboard(rows, o, date, zone) }
            FlipTheme(if (screen == "focus") 6 else 1, if (screen == "focus") 4 else 0) {
                Surface(Modifier.fillMaxSize().testTag("capture")) {
                    when (screen) {
                        "welcome" -> Welcome(o, vm, {}, true)
                        "focus" ->
                            SessionScreen(
                                Timer(Phase.Running, 1500000, 375000),
                                data,
                                vm,
                                false,
                                {},
                            )
                        else ->
                            TabPage(rememberNavController(), screen) {
                                if (screen == "insights") Insights(data) else Home(data, vm)
                            }
                    }
                }
            }
        }
        for (name in listOf("timer", "insights", "focus", "welcome")) {
            rule.runOnIdle { screen = name }
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(1100)
            val bitmap = rule.onNodeWithTag("capture").captureToImage().asAndroidBitmap()
            File(rule.activity.cacheDir, "docs-$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
    }
}
