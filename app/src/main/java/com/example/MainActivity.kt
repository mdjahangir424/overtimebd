package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.sromiksathi.OvertimeBDAppRoot
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.firebase.FirebaseBootstrap
import com.example.sromiksathi.core.update.ApkDownloadWorker
import com.example.sromiksathi.core.update.AppUpdate
import com.example.sromiksathi.core.update.UpdateChecker
import com.example.sromiksathi.notifications.ReminderPlanner
import com.example.sromiksathi.notifications.ReminderScheduler
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : FragmentActivity() {

    private var availableUpdate by mutableStateOf<AppUpdate?>(null)
    private var isCheckingUpdates by mutableStateOf(false)
    private var updateCheckMessage by mutableStateOf<String?>(null)
    private var isDownloadingUpdate by mutableStateOf(false)
    private var downloadProgress by mutableStateOf(0)
    private var downloadError by mutableStateOf<String?>(null)
    private var downloadedApk by mutableStateOf<File?>(null)
    private var pendingInstallerFile: File? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* permission state is checked when needed */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseBootstrap.installCrashLogger(applicationContext)
        try {
            ReminderScheduler.ensureChannel(this)
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to create notification channel", e)
        }
        keepRemindersInSync()
        val firebaseInitResult = FirebaseBootstrap.ensureInitialized(applicationContext)
        enableEdgeToEdge()

        // Topic subscription is anonymous; no user account or personal data is sent.
        try {
            FirebaseMessaging.getInstance().subscribeToTopic("overtimebd_updates")
                .addOnFailureListener { error ->
                    Log.w("MainActivity", "Could not subscribe to update notifications", error)
                }
        } catch (e: Exception) {
            Log.w("MainActivity", "Firebase Messaging is not ready", e)
        }

        checkForUpdates(manual = false)

        setContent {
            OvertimeBDAppRoot(
                initialFirebaseState = firebaseInitResult,
                onCheckForUpdates = { checkForUpdates(manual = true) },
                isCheckingForUpdates = isCheckingUpdates
            )
            availableUpdate?.let { update ->
                AlertDialog(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(0.92f),
                    onDismissRequest = {
                        if (!update.mandatory && !isDownloadingUpdate) availableUpdate = null
                    },
                    title = {
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                            Text("নতুন আপডেট পাওয়া গেছে")
                            Text(
                                "${update.title}  (v${update.version})",
                                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    text = {
                        Column(
                            modifier = androidx.compose.ui.Modifier.heightIn(max = 360.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "এই সংস্করণে যা যা পরিবর্তন হয়েছে",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                            )
                            Column(
                                modifier = androidx.compose.ui.Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 190.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    update.notes,
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (update.mandatory) {
                                Text(
                                    "অ্যাপটি ব্যবহার চালিয়ে যেতে আপডেট ইনস্টল করুন।",
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.error
                                )
                            }
                            if (isDownloadingUpdate) {
                                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                                    ) {
                                        Text("আপডেট ডাউনলোড হচ্ছে")
                                        Text("$downloadProgress%")
                                    }
                                    LinearProgressIndicator(
                                        progress = { downloadProgress / 100f },
                                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                                    )
                                }
                            } else if (downloadError != null) {
                                Text(
                                    downloadError ?: "",
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.error
                                )
                            } else if (downloadedApk != null) {
                                Text(
                                    "ডাউনলোড সম্পন্ন। এখন ইনস্টল করুন।",
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !isDownloadingUpdate,
                            onClick = {
                                val apk = downloadedApk
                                if (apk != null && apk.exists() && apk.length() > 0L) {
                                    installDownloadedApk(apk)
                                } else {
                                    downloadError = null
                                    downloadUpdate(update)
                                }
                            }
                        ) {
                            Text(
                                when {
                                    isDownloadingUpdate -> "ডাউনলোড হচ্ছে"
                                    downloadedApk != null -> "এখন ইনস্টল করুন"
                                    else -> "আপডেট ডাউনলোড"
                                }
                            )
                        }
                    },
                    dismissButton = if (update.mandatory) null else ({
                        TextButton(
                            enabled = !isDownloadingUpdate,
                            onClick = { availableUpdate = null }
                        ) {
                            Text("পরে")
                        }
                    })
                )
            }
            updateCheckMessage?.let { message ->
                AlertDialog(
                    onDismissRequest = { updateCheckMessage = null },
                    title = { Text("আপডেট চেক") },
                    text = { Text(message) },
                    confirmButton = {
                        TextButton(onClick = { updateCheckMessage = null }) {
                            Text("ঠিক আছে")
                        }
                    }
                )
            }
        }

        // Android 13+ requires runtime permission before visible FCM notifications can appear.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkForUpdates(manual: Boolean) {
        if (isCheckingUpdates) return
        lifecycleScope.launch {
            isCheckingUpdates = true
            if (manual) updateCheckMessage = null
            try {
                when (val result = UpdateChecker.checkDetailed(this@MainActivity)) {
                    is com.example.sromiksathi.core.update.UpdateCheckResult.Available -> {
                        availableUpdate = result.update
                        updateCheckMessage = null
                    }
                    com.example.sromiksathi.core.update.UpdateCheckResult.UpToDate -> {
                        if (manual) updateCheckMessage = "আপনি সর্বশেষ ভার্সন ব্যবহার করছেন।"
                    }
                    com.example.sromiksathi.core.update.UpdateCheckResult.Failed -> {
                        if (manual) updateCheckMessage = "আপডেট চেক করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                    }
                }
            } finally {
                isCheckingUpdates = false
            }
        }
    }

    private fun downloadUpdate(update: AppUpdate) {
        if (isDownloadingUpdate) return

        lifecycleScope.launch {
            isDownloadingUpdate = true
            downloadProgress = 0
            downloadError = null
            downloadedApk = null

            try {
                val file = withContext(Dispatchers.IO) {
                    val directory = getExternalFilesDir("updates")
                        ?: throw IOException("ডাউনলোডের জন্য স্টোরেজ পাওয়া যায়নি।")
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IOException("ডাউনলোড ফোল্ডার তৈরি করা যায়নি।")
                    }

                    val safeVersion = update.version.replace(Regex("[^0-9.]"), "_")
                    val target = File(directory, "overtimebd-$safeVersion.apk")
                    val temporary = File(directory, "overtimebd-$safeVersion.apk.part")
                    temporary.delete()

                    var connection: HttpURLConnection? = null
                    try {
                        connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 20_000
                            readTimeout = 60_000
                            instanceFollowRedirects = true
                            setRequestProperty("Accept", "application/vnd.android.package-archive")
                        }
                        if (connection.responseCode !in 200..299) {
                            throw IOException("সার্ভার ডাউনলোড গ্রহণ করেনি (HTTP ${connection.responseCode})।")
                        }

                        val totalBytes = connection.contentLengthLong
                        var downloadedBytes = 0L
                        connection.inputStream.use { input ->
                            temporary.outputStream().buffered().use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    downloadedBytes += count

                                    val percent = if (totalBytes > 0L) {
                                        ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                    } else {
                                        0
                                    }
                                    withContext(Dispatchers.Main) {
                                        downloadProgress = percent
                                    }
                                }
                            }
                        }

                        if (downloadedBytes <= 0L ||
                            (totalBytes > 0L && downloadedBytes != totalBytes)
                        ) {
                            throw IOException("APK ফাইলটি সম্পূর্ণ ডাউনলোড হয়নি।")
                        }
                        if (target.exists() && !target.delete()) {
                            throw IOException("আগের APK ফাইল সরানো যায়নি।")
                        }
                        if (!temporary.renameTo(target)) {
                            throw IOException("ডাউনলোড করা APK সংরক্ষণ করা যায়নি।")
                        }
                        target
                    } catch (error: Exception) {
                        temporary.delete()
                        throw error
                    } finally {
                        connection?.disconnect()
                    }
                }

                if (!file.exists() || file.length() <= 0L) {
                    throw IOException("ডাউনলোড করা APK ফাইলটি পাওয়া যায়নি।")
                }
                downloadedApk = file
                downloadProgress = 100
            } catch (e: Exception) {
                Log.e("MainActivity", "APK download failed", e)
                downloadError = e.message ?: "ডাউনলোড করা যায়নি। আবার চেষ্টা করুন।"
            } finally {
                isDownloadingUpdate = false
            }
        }
    }

    private fun installDownloadedApk(file: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !packageManager.canRequestPackageInstalls()
            ) {
                pendingInstallerFile = file
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                )
                return
            }

            val apkUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(installIntent)
        } catch (e: Exception) {
            Log.e("MainActivity", "Unable to start APK installer", e)
            downloadError = "ইনস্টলার চালু করা যায়নি। আবার চেষ্টা করুন।"
        }
    }

    override fun onResume() {
        super.onResume()
        pendingInstallerFile?.let { file ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                packageManager.canRequestPackageInstalls()
            ) {
                pendingInstallerFile = null
                if (file.exists()) installDownloadedApk(file)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_update", false)) {
            checkForUpdates(manual = true)
        }
    }

    private fun keepRemindersInSync() {
        val repository = SettingsRepository(applicationContext)
        lifecycleScope.launch {
            var previouslyEnabled: Boolean? = null
            repository.settingsFlow
                .map { s ->
                    ReminderState(
                        dailyOt = s.dailyOtReminderEnabled,
                        salary = s.salaryReminderEnabled,
                        dues = s.shopDueReminderEnabled || s.loanDueReminderEnabled,
                        salaryDay = s.salaryPaymentDay,
                        language = s.language
                    ) to s
                }
                .distinctUntilChanged { old, new -> old.first == new.first }
                .collect { (state, settings) ->
                    try {
                        ReminderPlanner.sync(applicationContext, settings)
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Failed to schedule reminders", e)
                    }
                    val anyEnabled = state.dailyOt || state.salary || state.dues
                    val wasEnabled = previouslyEnabled
                    previouslyEnabled = anyEnabled
                    if (wasEnabled == false && anyEnabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderScheduler.hasNotificationPermission(this@MainActivity)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
        }
    }

    private data class ReminderState(
        val dailyOt: Boolean,
        val salary: Boolean,
        val dues: Boolean,
        val salaryDay: Int,
        val language: com.example.sromiksathi.core.localization.AppLanguage
    )
}
