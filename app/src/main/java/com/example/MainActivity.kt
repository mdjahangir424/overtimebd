package com.example

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.example.sromiksathi.core.update.AppUpdate
import com.example.sromiksathi.core.update.UpdateChecker
import com.example.sromiksathi.notifications.ReminderPlanner
import com.example.sromiksathi.notifications.ReminderScheduler
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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
                    onDismissRequest = {
                        if (!update.mandatory && !isDownloadingUpdate) availableUpdate = null
                    },
                    title = { Text("নতুন আপডেট পাওয়া গেছে") },
                    text = {
                        Column {
                            Text("${update.title}  (v${update.version})")
                            Text(update.notes)
                            if (update.mandatory) {
                                Text("অ্যাপটি ব্যবহার চালিয়ে যেতে আপডেট ইনস্টল করুন।")
                            }
                            Spacer(modifier = androidx.compose.ui.Modifier.height(12.dp))
                            when {
                                isDownloadingUpdate -> {
                                    LinearProgressIndicator(
                                        progress = { downloadProgress / 100f },
                                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                                    )
                                    Text("ডাউনলোড হচ্ছে… $downloadProgress%")
                                }
                                downloadError != null -> Text(downloadError ?: "")
                                downloadedApk != null -> Text("ডাউনলোড সম্পন্ন। এখন ইনস্টল করুন।")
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
            try {
                isDownloadingUpdate = true
                downloadProgress = 0
                downloadError = null
                downloadedApk = null

                val apkFile = withContext(Dispatchers.IO) {
                    val directory = getExternalFilesDir("updates")
                        ?: throw IllegalStateException("ডাউনলোডের জন্য স্টোরেজ পাওয়া যায়নি।")
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IllegalStateException("ডাউনলোড ফোল্ডার তৈরি করা যায়নি।")
                    }
                    val safeVersion = update.version.replace(Regex("[^0-9.]"), "_")
                    val fileName = "overtimebd-$safeVersion.apk"
                    val targetFile = File(directory, fileName)
                    if (targetFile.exists()) targetFile.delete()

                    val request = DownloadManager.Request(Uri.parse(update.apkUrl))
                        .setTitle("Overtime BD v${update.version}")
                        .setDescription("অ্যাপ আপডেট ডাউনলোড হচ্ছে")
                        .setMimeType("application/vnd.android.package-archive")
                        .setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        .setAllowedOverMetered(true)
                        .setAllowedOverRoaming(false)
                        .setDestinationInExternalFilesDir(
                            this@MainActivity,
                            "updates",
                            fileName
                        )

                    val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val id = manager.enqueue(request)

                    while (true) {
                        val query = DownloadManager.Query().setFilterById(id)
                        val cursor = manager.query(query)
                        if (cursor == null) {
                            throw IllegalStateException("ডাউনলোডের অবস্থা যাচাই করা যায়নি।")
                        }
                        var status = -1
                        var progress = 0
                        var reason = 0
                        cursor.use {
                            if (!it.moveToFirst()) {
                                throw IllegalStateException("ডাউনলোড পাওয়া যায়নি।")
                            }
                            status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                            val downloaded = it.getLong(
                                it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                            )
                            val total = it.getLong(
                                it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            )
                            if (total > 0L) progress = ((downloaded * 100L) / total).toInt()
                            reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        }
                        withContext(Dispatchers.Main) { downloadProgress = progress.coerceIn(0, 100) }

                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                if (!targetFile.exists() || targetFile.length() <= 0L) {
                                    throw IllegalStateException("ডাউনলোড করা APK ফাইলটি পাওয়া যায়নি।")
                                }
                                return@withContext targetFile
                            }
                            DownloadManager.STATUS_FAILED -> {
                                throw IllegalStateException("ডাউনলোড ব্যর্থ হয়েছে (কোড: $reason)। আবার চেষ্টা করুন।")
                            }
                            DownloadManager.STATUS_PAUSED,
                            DownloadManager.STATUS_PENDING,
                            DownloadManager.STATUS_RUNNING -> delay(600)
                            else -> throw IllegalStateException("ডাউনলোড বন্ধ হয়ে গেছে।")
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    targetFile
                }

                downloadedApk = apkFile
                downloadProgress = 100
            } catch (e: Exception) {
                Log.e("MainActivity", "In-app APK download failed", e)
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
