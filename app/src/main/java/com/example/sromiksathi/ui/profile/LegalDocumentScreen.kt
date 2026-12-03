package com.example.sromiksathi.ui.profile

import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContactSupport
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private const val LEGAL_BASE_URL = "https://mdjahangir424.github.io/overtimebd/"
private data class LegalDocument(val titleBn: String, val titleEn: String, val fileName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    document: String,
    language: AppLanguage,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val documents = mapOf(
        "privacy" to LegalDocument("গোপনীয়তা নীতি", "Privacy Policy", "privacy-policy.html"),
        "delete-account" to LegalDocument("অ্যাকাউন্ট ও ডেটা মুছে ফেলুন", "Delete Account & Data", "delete-account.html"),
        "terms" to LegalDocument("ব্যবহারের শর্তাবলি", "Terms & Conditions", "terms.html"),
        "disclaimer" to LegalDocument("দায়বদ্ধতা-সীমা ও সতর্কীকরণ", "Disclaimer", "disclaimer.html")
    )
    val selected = documents[document] ?: documents.getValue("privacy")
    val url = remember(selected.fileName) { LEGAL_BASE_URL + selected.fileName }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val dark = themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    var latestThemeScript by remember { mutableStateOf("") }
    val webView = remember(url) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, finishedUrl: String?) {
                    super.onPageFinished(view, finishedUrl)
                    if (latestThemeScript.isNotBlank()) view.evaluateJavascript(latestThemeScript, null)
                }
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val target = request.url
                    val allowedPaths = setOf(
                        "/overtimebd/", "/overtimebd/index.html",
                        "/overtimebd/privacy-policy.html", "/overtimebd/terms.html",
                        "/overtimebd/disclaimer.html", "/overtimebd/delete-account.html"
                    )
                    val trusted = target.scheme == "https" &&
                        target.host == "mdjahangir424.github.io" &&
                        (target.port == -1 || target.port == 443) &&
                        target.userInfo == null && target.path in allowedPaths
                    if (trusted) return false
                    if (target.scheme == "mailto") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, target)) }
                        return true
                    }
                    if (target.scheme == "https" || target.scheme == "http") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target)) }
                    }
                    return true
                }
            }
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            loadUrl(url)
        }
    }
    val syncWebPage = {
        val lang = if (isBn) "bn" else "en"
        val background = if (dark) "#0E1420" else "#F4F7FB"
        val card = if (dark) "#161E2D" else "#FFFFFF"
        val ink = if (dark) "#E5E9F0" else "#111827"
        val muted = if (dark) "#9AA6B8" else "#5B6678"
        val line = if (dark) "#263247" else "#E2E8F0"
        val primary = if (dark) "#8AB4FF" else "#2563EB"
        val tint = if (dark) "#1B2740" else "#EEF4FF"
        val script = "document.documentElement.setAttribute('data-lang','" + lang + "');" +
            "var s=document.getElementById('native-overtime-theme');" +
            "if(!s){s=document.createElement('style');s.id='native-overtime-theme';document.head.appendChild(s);}" +
            "s.textContent='.site-header,.page-nav,.site-footer{display:none!important;}body{background:" + background + "!important;color:" + ink + "!important;}main{padding-top:8px!important;}.wrap{max-width:780px;margin:0 auto;padding:0 16px;}section,.toc{background:" + card + "!important;color:" + ink + "!important;border-color:" + line + "!important;box-shadow:none!important;}h2,a{color:" + primary + "!important;}p,li,h3{color:" + ink + "!important;}.muted{color:" + muted + "!important;}.summary{background:" + tint + "!important;border-color:" + line + "!important;}'"
        latestThemeScript = script
        webView.post { webView.evaluateJavascript(script, null) }
    }
    LaunchedEffect(webView, language, themeMode) { syncWebPage() }
    DisposableEffect(webView) {
        onDispose { webView.stopLoading(); webView.destroy() }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp)) {
                    Text("Overtime BD", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text(if (isBn) "প্রয়োজনীয় তথ্য ও নীতিমালা" else "Information and policies", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                NavigationDrawerItem(label = { Text(if (isBn) "হোম" else "Home") }, selected = false, icon = { Icon(Icons.Default.Home, null) }, onClick = { scope.launch { drawerState.close(); onOpenHome() } })
                NavigationDrawerItem(label = { Text(if (isBn) "যোগাযোগ" else "Contact Us") }, selected = false, icon = { Icon(Icons.Default.ContactSupport, null) }, onClick = { scope.launch { drawerState.close(); onOpenContact() } })
                Divider(Modifier.padding(vertical = 8.dp))
                listOf(
                    Triple("privacy", if (isBn) "গোপনীয়তা নীতি" else "Privacy Policy", Icons.Default.Policy),
                    Triple("terms", if (isBn) "ব্যবহারের শর্তাবলি" else "Terms & Conditions", Icons.Default.Description),
                    Triple("disclaimer", if (isBn) "দায়বদ্ধতা-সীমা" else "Disclaimer", Icons.Default.Warning),
                    Triple("delete-account", if (isBn) "অ্যাকাউন্ট মুছুন" else "Delete Account", Icons.Default.Delete)
                ).forEach { item ->
                    NavigationDrawerItem(label = { Text(item.second) }, selected = document == item.first, icon = { Icon(item.third, null) }, onClick = { scope.launch { drawerState.close(); onOpenDocument(item.first) } })
                }
                Divider(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Language, null); Text(if (isBn) "ভাষা" else "Language", Modifier.padding(start = 12.dp)) }
                    TextButton(onClick = { onSetLanguage(if (isBn) AppLanguage.EN else AppLanguage.BN) }) { Text(if (isBn) "English" else "বাংলা") }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (dark) Icons.Default.DarkMode else Icons.Default.LightMode, null); Text(if (isBn) "থিম" else "Theme", Modifier.padding(start = 12.dp)) }
                    TextButton(onClick = { onSetThemeMode(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) }) { Text(if (dark) (if (isBn) "লাইট" else "Light") else (if (isBn) "ডার্ক" else "Dark")) }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (isBn) selected.titleBn else selected.titleEn) },
                    navigationIcon = { IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, contentDescription = if (isBn) "মেনু খুলুন" else "Open menu") } },
                    actions = { IconButton(onClick = { onSetThemeMode(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) }) { Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = if (dark) "Light theme" else "Dark theme") } }
                )
            },
            bottomBar = {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("© 2026 Overtime BD. All Rights Reserved.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) { innerPadding ->
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize().padding(innerPadding), update = { syncWebPage() })
        }
    }
}
