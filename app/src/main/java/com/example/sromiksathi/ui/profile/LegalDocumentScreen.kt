package com.example.sromiksathi.ui.profile

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.sromiksathi.core.localization.AppLanguage

private const val LEGAL_BASE_URL = "https://mdjahangir424.github.io/overtimebd/"

private data class LegalDocument(val titleBn: String, val titleEn: String, val fileName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    document: String,
    language: AppLanguage,
    onBack: () -> Unit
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
    val webView = remember(url) {
        WebView(context).apply {
            // The hosted legal pages use a small local script for the BN/EN
            // switch and localStorage to remember the user's language choice.
            // Keep this WebView restricted to the trusted legal-pages host below.
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val target = request.url

                    // Only allow the four published legal documents and their
                    // landing page to navigate inside this JavaScript-enabled WebView.
                    val trustedLegalPaths = setOf(
                        "/overtimebd/",
                        "/overtimebd/index.html",
                        "/overtimebd/privacy-policy.html",
                        "/overtimebd/terms.html",
                        "/overtimebd/disclaimer.html",
                        "/overtimebd/delete-account.html"
                    )
                    val isTrustedLegalPage =
                        target.scheme == "https" &&
                        target.host == "mdjahangir424.github.io" &&
                        (target.port == -1 || target.port == 443) &&
                        target.userInfo == null &&
                        target.path in trustedLegalPaths

                    if (isTrustedLegalPage) return false

                    if (target.scheme == "mailto") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, target))
                        }
                        return true
                    }

                    // Open external web links outside this WebView. Block every
                    // other scheme (including file:, javascript: and intent:).
                    if (target.scheme == "https" || target.scheme == "http") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, target))
                        }
                    }
                    return true
                }
            }
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            loadUrl(url)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    // The parent Scaffold in AppNavigation already applies the status-bar
    // inset to its content, so this screen must not add it a second time.
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(if (isBn) selected.titleBn else selected.titleEn) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBn) "ফিরে যান" else "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        )
    }
}
