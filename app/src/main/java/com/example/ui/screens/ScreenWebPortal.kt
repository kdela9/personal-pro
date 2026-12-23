package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.data.AppReleaseCatalog
import com.example.data.AppUpdateStatus
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.InviteLinkUtil
import org.json.JSONObject

sealed class WebPortalMode {
    data object PersonalSite : WebPortalMode()
    data class StudentInviteSite(
        val coachCode: String,
        val token: String,
        val trainerName: String
    ) : WebPortalMode()
}

private class PersonalProWebBridge(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun copyText(text: String) {
        mainHandler.post {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("PERSONAL PRO", text))
            HapticFeedback.setComplete(context)
        }
    }
}

/**
 * In-app Aura Liquid Gold browser hosting the two distinct websites:
 * 1) Site Oficial do Personal Trainer (gen-lang-client-0440452948.web.app) — Updates + Direct APK / iPhone PWA.
 * 2) Portal de Convite do Aluno (gen-lang-client-0440452948.web.app/p/{coachCode}/{token}) — Free student download isolated per Personal.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ScreenWebPortal(
    mode: WebPortalMode,
    updateStatus: AppUpdateStatus = AppUpdateStatus(),
    onBack: () -> Unit,
    onOpenInviteInApp: (token: String) -> Unit = {},
    onOpenAppUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    val releaseJson = remember(updateStatus) { AppReleaseCatalog.toWebSyncJson(updateStatus) }

    val assetUrl = remember(mode) {
        when (mode) {
            is WebPortalMode.PersonalSite -> "file:///android_asset/web/personal_site.html"
            is WebPortalMode.StudentInviteSite -> {
                val encodedCoach = Uri.encode(mode.coachCode)
                val encodedToken = Uri.encode(mode.token)
                val encodedTrainer = Uri.encode(mode.trainerName.ifBlank { "Seu Personal Trainer" })
                "file:///android_asset/web/student_invite_site.html?coach=$encodedCoach&token=$encodedToken&trainer=$encodedTrainer"
            }
        }
    }

    val displayUrl = remember(mode) {
        when (mode) {
            is WebPortalMode.PersonalSite -> "gen-lang-client-0440452948.web.app"
            is WebPortalMode.StudentInviteSite -> "gen-lang-client-0440452948.web.app/p/${mode.coachCode}/${mode.token}"
        }
    }

    val portalBadge = when (mode) {
        is WebPortalMode.PersonalSite -> "SITE DO PERSONAL"
        is WebPortalMode.StudentInviteSite -> "SITE DO ALUNO • GRÁTIS"
    }

    val isStudentSite = mode is WebPortalMode.StudentInviteSite

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Aura Liquid Gold Browser Chrome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassLow)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    HapticFeedback.tap(context)
                    onBack()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("web_portal_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar ao app",
                    tint = TextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassMedium)
                    .border(
                        width = 1.dp,
                        brush = if (isStudentSite) VipGoldBorderBrush else SpecularRimBrush,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Conexão segura",
                        tint = EmeraldActive,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = portalBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isStudentSite) EmeraldActive else ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = displayUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = {
                    HapticFeedback.tap(context)
                    webViewRef?.reload()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("web_portal_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Recarregar página",
                    tint = ChampagneGold
                )
            }
        }

        AnimatedVisibility(visible = loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = ImperialGold,
                trackColor = ObsidianCanvas
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("web_portal_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.parseColor("#0B0B0D"))
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        settings.allowFileAccess = true
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false

                        addJavascriptInterface(PersonalProWebBridge(ctx), "PersonalProBridge")

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val quotedJson = JSONObject.quote(releaseJson)
                                view?.evaluateJavascript(
                                    "if (window.applyAppReleaseData) { window.applyAppReleaseData($quotedJson); }",
                                    null
                                )
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                val urlStr = uri.toString()
                                return when {
                                    urlStr.startsWith("personalpro://invite/", ignoreCase = true) -> {
                                        val token = InviteLinkUtil.extractToken(urlStr)
                                        if (token.length >= 4) {
                                            mainHandler.post {
                                                HapticFeedback.setComplete(ctx)
                                                onOpenInviteInApp(token)
                                            }
                                        }
                                        true
                                    }
                                    urlStr.startsWith("personalpro://update-app", ignoreCase = true) -> {
                                        mainHandler.post {
                                            HapticFeedback.tap(ctx)
                                            onOpenAppUpdates()
                                        }
                                        true
                                    }
                                    urlStr.startsWith("personalpro://privacy", ignoreCase = true) -> {
                                        mainHandler.post {
                                            HapticFeedback.tap(ctx)
                                            view?.loadUrl("file:///android_asset/web/privacy_policy.html")
                                        }
                                        true
                                    }
                                    urlStr.startsWith("personalpro://open-trainer", ignoreCase = true) -> {
                                        mainHandler.post {
                                            HapticFeedback.tap(ctx)
                                            onBack()
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            }
                        }

                        loadUrl(assetUrl)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    if (wv.url != assetUrl && wv.originalUrl != assetUrl) {
                        wv.loadUrl(assetUrl)
                    } else {
                        val quotedJson = JSONObject.quote(releaseJson)
                        wv.evaluateJavascript(
                            "if (window.applyAppReleaseData) { window.applyAppReleaseData($quotedJson); }",
                            null
                        )
                    }
                }
            )
        }
    }
}
