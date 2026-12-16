package com.flipanddown.app

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.os.*
import android.provider.Settings
import android.view.WindowManager.LayoutParams
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.flipanddown.app.domain.Phase
import com.flipanddown.app.service.FocusSessionService
import com.flipanddown.app.service.Visibility
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Rule
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.open
import com.flipanddown.app.ui.home.Home
import com.flipanddown.app.ui.insights.Insights
import com.flipanddown.app.ui.onboarding.Welcome
import com.flipanddown.app.ui.session.SessionScreen
import com.flipanddown.app.ui.settings.Detection
import com.flipanddown.app.ui.settings.SettingsScreen
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.theme.*
import com.flipanddown.app.ui.theme.FlipTheme
import dagger.hilt.android.*

@HiltAndroidApp class FlipApp : Application()

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val app: AppModel by viewModels()
    private var quit by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        Visibility.resumed = true
    }

    override fun onPause() {
        Visibility.resumed = false
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        quit = intent.action == "quit"
    }

    @Suppress("DEPRECATION")
    private fun configure(phase: Phase) {
        val warning = phase == Phase.Warning
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(warning)
            setTurnScreenOn(warning)
        } else {
            val flags = LayoutParams.FLAG_SHOW_WHEN_LOCKED or LayoutParams.FLAG_TURN_SCREEN_ON
            if (warning) window.addFlags(flags) else window.clearFlags(flags)
        }
        if (warning || phase == Phase.Arming) window.addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        quit = intent.action == "quit" && savedInstanceState == null
        if (getSharedPreferences("active", MODE_PRIVATE).contains("id") && !app.timer.value.active)
            ContextCompat.startForegroundService(
                this,
                Intent(this, FocusSessionService::class.java).setAction("recover"),
            )
        setContent {
            val manager = getSystemService(NotificationManager::class.java)
            var allowed by remember { mutableStateOf(manager.areNotificationsEnabled()) }
            LifecycleResumeEffect(Unit) {
                allowed = manager.areNotificationsEnabled()
                onPauseOrDispose {}
            }
            val request =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    allowed = it
                }
            val notify: () -> Unit = {
                if (Build.VERSION.SDK_INT >= 33 && !allowed && !app.preferencesRequested) {
                    app.preferencesRequested = true
                    request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else
                    open(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
            }
            val state by
                app.timer.collectAsStateWithLifecycle(
                    minActiveState = androidx.lifecycle.Lifecycle.State.CREATED
                )
            val dashboard by app.dashboard.collectAsStateWithLifecycle()
            var intro by rememberSaveable {
                mutableStateOf(savedInstanceState == null && intent.action == Intent.ACTION_MAIN)
            }
            if (state.phase == Phase.Idle && (intro || dashboard == null)) {
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1050)
                    intro = false
                }
                FlipTheme(1) {
                    Surface(Modifier.fillMaxSize(), color = paper) {
                        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painterResource(R.drawable.ic_launcher_foreground),
                                    null,
                                    Modifier.size(246.dp),
                                )
                                Label(
                                    stringResource(R.string.app_name),
                                    size = 34,
                                    bold = true,
                                    modifier = Modifier.offset(y = (-32).dp),
                                )
                                Label(
                                    stringResource(R.string.tagline),
                                    size = 16,
                                    muted = true,
                                    modifier = Modifier.offset(y = (-24).dp),
                                )
                            }
                            CircularProgressIndicator(
                                Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 44.dp)
                                    .size(25.dp),
                                color = colors.secondary,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                return@setContent
            }
            val data = dashboard ?: return@setContent
            val o = data.options
            val dark =
                palette(o.int("theme"), androidx.compose.foundation.isSystemInDarkTheme()).dark
            LaunchedEffect(state.phase, dark) {
                configure(state.phase)
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    .apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
            }
            FlipTheme(o.int("theme"), o.int("accent")) {
                Box(
                    Modifier.fillMaxSize().background(colors.background),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Surface(
                        Modifier.widthIn(max = 680.dp).fillMaxSize(),
                        color = colors.background,
                    ) {
                        val nav = rememberNavController()
                        if (state.phase != Phase.Idle) {
                            BackHandler {
                                if (state.active) moveTaskToBack(true) else app.dismiss()
                            }
                            SessionScreen(state, data, app, quit) { quit = false }
                        } else if (!o.enabled("onboarded", false)) {
                            Welcome(o, app, notify, allowed)
                        } else {
                            Column(Modifier.safeDrawingPadding().imePadding()) {
                                if (!allowed)
                                    Link(
                                        stringResource(R.string.notification_note),
                                        Modifier.padding(horizontal = 20.dp),
                                        click = notify,
                                    )
                                NavHost(
                                    nav,
                                    "timer",
                                    Modifier.weight(1f),
                                    enterTransition = {
                                        fadeIn(tween(190)) +
                                            slideInHorizontally(tween(210)) { it / 16 }
                                    },
                                    exitTransition = { fadeOut(tween(120)) },
                                    popEnterTransition = {
                                        fadeIn(tween(190)) +
                                            slideInHorizontally(tween(210)) { -it / 16 }
                                    },
                                    popExitTransition = { fadeOut(tween(120)) },
                                ) {
                                    composable("timer") {
                                        TabPage(nav, "timer") { Home(data, app) }
                                    }
                                    composable("insights") {
                                        TabPage(nav, "insights") { Insights(data) }
                                    }
                                    composable("settings") {
                                        TabPage(nav, "settings") {
                                            SettingsScreen(
                                                data,
                                                app,
                                                { nav.navigate("test") },
                                                notify,
                                            )
                                        }
                                    }
                                    composable("test") {
                                        Detection(o.int("sensitivity", 1), { nav.popBackStack() })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TabPage(nav: NavHostController, current: String, screen: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { screen() }
        Rule()
        Row(Modifier.fillMaxWidth()) {
            listOf(
                    "timer" to R.string.timer,
                    "insights" to R.string.insights,
                    "settings" to R.string.settings,
                )
                .forEach { (route, id) ->
                    val active = current == route
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (active) Box(Modifier.size(32.dp, 2.dp).background(colors.primary))
                        Link(
                            stringResource(id),
                            Modifier.fillMaxWidth().heightIn(min = 58.dp),
                            active,
                        ) {
                            if (!active)
                                nav.navigate(route) {
                                    popUpTo("timer") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                        }
                    }
                }
        }
    }
}
