package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.sromiksathi.SromikSathiAppRoot
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.firebase.FirebaseBootstrap
import com.example.sromiksathi.notifications.ReminderPlanner
import com.example.sromiksathi.notifications.ReminderScheduler
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* result handled by ReminderScheduler */ }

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
        setContent {
            SromikSathiAppRoot(initialFirebaseState = firebaseInitResult)
        }
    }

    /**
     * Re-plans the reminder alarms whenever a reminder-related setting changes, and asks for the
     * notification permission (Android 13+) the moment the user switches a reminder on.
     */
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
                    // Ask only when the user turns reminders on, not on every app start.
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
