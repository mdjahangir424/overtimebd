package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.sromiksathi.OvertimeBDAppRoot
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.firebase.FirebaseBootstrap
import com.example.sromiksathi.core.update.AppUpdate
import com.example.sromiksathi.core.update.UpdateChecker
import com.example.sromiksathi.notifications.ReminderPlanner
import com.example.sromiksathi.notifications.ReminderScheduler
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var availableUpdate by mutableStateOf<AppUpdate?>(null)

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

        lifecycleScope.launch {
            availableUpdate = UpdateChecker.check(this@MainActivity)
        }

        setContent {
            OvertimeBDAppRoot(initialFirebaseState = firebaseInitResult)
            availableUpdate?.let { update ->
                AlertDialog(
                    onDismissRequest = {
                        if (!update.mandatory) availableUpdate = null
                    },
                    title = { Text("নতুন আপডেট পাওয়া গেছে") },
                    text = {
                        androidx.compose.foundation.layout.Column {
                            Text("${update.title}  (v${update.version})")
                            Text(update.notes)
                            if (update.mandatory) {
                                Text("অ্যাপটি ব্যবহার চালিয়ে যেতে আপডেট ইনস্টল করুন।")
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl)))
                            } catch (e: Exception) {
                                Log.e("MainActivity", "Unable to open APK download", e)
                            }
                        }) {
                            Text("আপডেট ডাউনলোড")
                        }
                    },
                    dismissButton = if (update.mandatory) null else ({
                        TextButton(onClick = { availableUpdate = null }) {
                            Text("পরে")
                        }
                    })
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_update", false)) {
            lifecycleScope.launch {
                availableUpdate = UpdateChecker.check(this@MainActivity)
            }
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
