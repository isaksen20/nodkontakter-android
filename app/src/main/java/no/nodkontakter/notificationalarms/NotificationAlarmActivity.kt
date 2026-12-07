package no.nodkontakter.notificationalarms

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import no.nodkontakter.EmergencyApplication
import no.nodkontakter.language.AppLanguage
import no.nodkontakter.R
import no.nodkontakter.language.text
import no.nodkontakter.ui.ActiveNotificationAlarmCard

/** Only our immutable alarm PendingIntent can launch this non-exported lock-screen view. */
class NotificationAlarmActivity : ComponentActivity() {
    private var requestedSession by mutableStateOf<String?>(null)
    override fun attachBaseContext(newBase: Context) { super.attachBaseContext(AppLanguage.wrap(newBase)) }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); requestedSession = intent.getStringExtra(NotificationAlarmCommands.SESSION) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true); setTurnScreenOn(true)
        requestedSession = intent.getStringExtra(NotificationAlarmCommands.SESSION)
        val app = application as EmergencyApplication
        setContent {
            val state by app.notificationAlarms.state.collectAsStateWithLifecycle()
            val playback by app.notificationAlarms.playback.collectAsStateWithLifecycle()
            LaunchedEffect(state.session, requestedSession) { if (state.session == null || state.session != requestedSession) finish() }
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Scaffold(bottomBar = {
                    if (state.session == requestedSession && state.active.isNotEmpty()) Button(
                        onClick = { state.session?.let { NotificationAlarmCommands.stop(this@NotificationAlarmActivity, it) } },
                        modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp)) { Text(text(R.string.alarm_stop)) }
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).verticalScroll(rememberScrollState()).padding(20.dp)) {
                        if (state.session == requestedSession && state.active.isNotEmpty()) ActiveNotificationAlarmCard(state, playback,
                            { state.session?.let { NotificationAlarmCommands.stop(this@NotificationAlarmActivity, it) } },
                            { state.session?.let { NotificationAlarmCommands.start(this@NotificationAlarmActivity, it, restart = true) } })
                    }
                }
            }
        }
    }
}
