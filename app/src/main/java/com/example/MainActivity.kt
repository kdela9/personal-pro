package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.auth.configureAppCheck
import com.example.ui.PersonalProRoot
import com.example.ui.theme.PersonalProTheme
import com.example.util.PersonalProNotifications
import com.example.util.PushNotificationPayload

class MainActivity : ComponentActivity() {
    private var deepLinkInviteToken by mutableStateOf("")
    private var pendingPushPayload by mutableStateOf<PushNotificationPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        extractInviteToken(intent)?.let { token ->
            deepLinkInviteToken = token
        }
        PersonalProNotifications.extractPushPayload(intent)?.let { payload ->
            pendingPushPayload = payload
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            PersonalProTheme {
                PersonalProRoot(
                    deepLinkInviteToken = deepLinkInviteToken,
                    onConsumeDeepLinkToken = { deepLinkInviteToken = "" },
                    pendingPushPayload = pendingPushPayload,
                    onConsumePushPayload = { pendingPushPayload = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteToken(intent)?.let { token ->
            deepLinkInviteToken = token
        }
        PersonalProNotifications.extractPushPayload(intent)?.let { payload ->
            pendingPushPayload = payload
        }
    }

    private fun extractInviteToken(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val scheme = data.scheme?.lowercase().orEmpty()
        val host = data.host?.lowercase().orEmpty()
        val segments = data.pathSegments.orEmpty()

        val queryToken = data.getQueryParameter("token")
            ?: data.getQueryParameter("code")
            ?: data.getQueryParameter("invite")

        val isInviteHost = host == "gen-lang-client-0440452948.web.app" ||
            host == "gen-lang-client-0440452948.firebaseapp.com" ||
            host == "convite.personalpro.app" ||
            host == "personalpro.app"
        val rawToken = when {
            scheme == "personalpro" && host == "invite" -> {
                segments.firstOrNull() ?: queryToken
            }
            (scheme == "https" || scheme == "http") && isInviteHost -> {
                when {
                    !queryToken.isNullOrBlank() -> queryToken
                    segments.size >= 3 && segments[0].equals("p", ignoreCase = true) -> segments[2]
                    segments.size >= 2 && segments[0].equals("p", ignoreCase = true) -> segments[1]
                    segments.size >= 2 && (
                        segments[0].equals("invite", ignoreCase = true) ||
                            segments[0].equals("convite", ignoreCase = true)
                        ) -> segments[1]
                    host == "convite.personalpro.app" && segments.size == 1 -> segments[0]
                    else -> null
                }
            }
            else -> null
        }
        val cleaned = rawToken
            ?.trim()
            ?.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            ?.uppercase()
        return cleaned?.takeIf { it.length >= 4 }
    }
}
