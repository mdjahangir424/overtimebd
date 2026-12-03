package com.example.sromiksathi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sromik_sathi_prefs")

enum class FontSizePreference { SMALL, MEDIUM, LARGE }

data class AppSettings(
    val language: AppLanguage = AppLanguage.BN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyOtReminderEnabled: Boolean = false,
    val salaryReminderEnabled: Boolean = true,
    val shopDueReminderEnabled: Boolean = true,
    val loanDueReminderEnabled: Boolean = true,
    val showAmountsOnLockScreen: Boolean = false,
    val appLockPinHash: String = "",
    val biometricUnlockEnabled: Boolean = false,
    val autoLockTimeoutSeconds: Int = 0,
    val fontSizePreference: FontSizePreference = FontSizePreference.MEDIUM,
    val salaryPaymentDay: Int = 1,
    val financialMonthStartDay: Int = 1,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val emergencyContactName: String = "",
    val emergencyContactRelation: String = "",
    val emergencyContactPhone: String = "",
    val accountActivity: List<String> = emptyList()
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_OT_REMINDER = booleanPreferencesKey("daily_ot_reminder")
        val SALARY_REMINDER = booleanPreferencesKey("salary_reminder")
        val SHOP_DUE_REMINDER = booleanPreferencesKey("shop_due_reminder")
        val LOAN_DUE_REMINDER = booleanPreferencesKey("loan_due_reminder")
        val SHOW_AMOUNTS_LOCK_SCREEN = booleanPreferencesKey("show_amounts_lock_screen")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock_enabled")
        val AUTO_LOCK_TIMEOUT = intPreferencesKey("auto_lock_timeout_seconds")
        val FONT_SIZE = stringPreferencesKey("font_size_preference")
        val SALARY_PAYMENT_DAY = intPreferencesKey("salary_payment_day")
        val FINANCIAL_MONTH_START_DAY = intPreferencesKey("financial_month_start_day")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound_enabled")
        val NOTIFICATION_VIBRATION = booleanPreferencesKey("notification_vibration_enabled")
        val EMERGENCY_CONTACT_NAME = stringPreferencesKey("emergency_contact_name")
        val EMERGENCY_CONTACT_RELATION = stringPreferencesKey("emergency_contact_relation")
        val EMERGENCY_CONTACT_PHONE = stringPreferencesKey("emergency_contact_phone")
        val ACCOUNT_ACTIVITY = stringPreferencesKey("account_activity_log")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val lang = AppLanguage.entries.firstOrNull { it.name == prefs[Keys.LANGUAGE] } ?: AppLanguage.BN
        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM
        val fontSize = FontSizePreference.entries.firstOrNull { it.name == prefs[Keys.FONT_SIZE] }
            ?: FontSizePreference.MEDIUM
        AppSettings(
            language = lang,
            themeMode = theme,
            dailyOtReminderEnabled = prefs[Keys.DAILY_OT_REMINDER] ?: false,
            salaryReminderEnabled = prefs[Keys.SALARY_REMINDER] ?: true,
            shopDueReminderEnabled = prefs[Keys.SHOP_DUE_REMINDER] ?: true,
            loanDueReminderEnabled = prefs[Keys.LOAN_DUE_REMINDER] ?: true,
            showAmountsOnLockScreen = prefs[Keys.SHOW_AMOUNTS_LOCK_SCREEN] ?: false,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK] ?: false,
            autoLockTimeoutSeconds = (prefs[Keys.AUTO_LOCK_TIMEOUT] ?: 0).coerceIn(0, 300),
            fontSizePreference = fontSize,
            salaryPaymentDay = (prefs[Keys.SALARY_PAYMENT_DAY] ?: 1).coerceIn(1, 31),
            financialMonthStartDay = (prefs[Keys.FINANCIAL_MONTH_START_DAY] ?: 1).coerceIn(1, 28),
            notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND] ?: true,
            notificationVibrationEnabled = prefs[Keys.NOTIFICATION_VIBRATION] ?: true,
            emergencyContactName = prefs[Keys.EMERGENCY_CONTACT_NAME] ?: "",
            emergencyContactRelation = prefs[Keys.EMERGENCY_CONTACT_RELATION] ?: "",
            emergencyContactPhone = prefs[Keys.EMERGENCY_CONTACT_PHONE] ?: "",
            accountActivity = prefs[Keys.ACCOUNT_ACTIVITY].orEmpty().lineSequence()
                .filter { it.isNotBlank() }.toList()
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateReminderSettings(
        dailyOt: Boolean,
        salary: Boolean,
        shopDue: Boolean,
        loanDue: Boolean,
        showAmountsOnLockScreen: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_OT_REMINDER] = dailyOt
            prefs[Keys.SALARY_REMINDER] = salary
            prefs[Keys.SHOP_DUE_REMINDER] = shopDue
            prefs[Keys.LOAN_DUE_REMINDER] = loanDue
            prefs[Keys.SHOW_AMOUNTS_LOCK_SCREEN] = showAmountsOnLockScreen
        }
    }

    suspend fun setAppLockPin(pin: String) {
        val trimmed = pin.trim()
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_PIN_HASH] = if (trimmed.isEmpty()) "" else hashPin(trimmed)
            if (trimmed.isEmpty()) prefs[Keys.BIOMETRIC_UNLOCK] = false
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_UNLOCK] = enabled && !prefs[Keys.APP_LOCK_PIN_HASH].isNullOrBlank()
        }
    }

    suspend fun setAutoLockTimeout(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT] = seconds.coerceIn(0, 300) }
    }

    suspend fun setFontSizePreference(size: FontSizePreference) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = size.name }
    }

    suspend fun setFinancialPreferences(salaryPaymentDay: Int, monthStartDay: Int) {
        context.dataStore.edit {
            it[Keys.SALARY_PAYMENT_DAY] = salaryPaymentDay.coerceIn(1, 31)
            it[Keys.FINANCIAL_MONTH_START_DAY] = monthStartDay.coerceIn(1, 28)
        }
    }

    suspend fun setNotificationDeliveryPreferences(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        context.dataStore.edit {
            it[Keys.NOTIFICATION_SOUND] = soundEnabled
            it[Keys.NOTIFICATION_VIBRATION] = vibrationEnabled
        }
    }

    suspend fun saveEmergencyContact(name: String, relation: String, phone: String) {
        context.dataStore.edit {
            it[Keys.EMERGENCY_CONTACT_NAME] = name.trim().take(80)
            it[Keys.EMERGENCY_CONTACT_RELATION] = relation.trim().take(40)
            it[Keys.EMERGENCY_CONTACT_PHONE] = phone.trim().take(20)
        }
    }

    suspend fun appendAccountActivity(event: String) {
        val safeEvent = event.replace("|", "/").replace("\\n", " ").trim().take(120)
        if (safeEvent.isBlank()) return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        context.dataStore.edit { prefs ->
            val previous = prefs[Keys.ACCOUNT_ACTIVITY].orEmpty().lineSequence()
                .filter { it.isNotBlank() }.toList()
            prefs[Keys.ACCOUNT_ACTIVITY] = (listOf("$timestamp | $safeEvent") + previous)
                .take(100).joinToString("\\n")
        }
    }

    companion object {
        private const val PIN_SALT = "sromik_sathi_pin_v1:"

        fun hashPin(pin: String): String {
            val bytes = java.security.MessageDigest.getInstance("SHA-256")
                .digest((PIN_SALT + pin.trim()).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(pin: String, storedHash: String): Boolean {
            if (storedHash.isBlank() || pin.isBlank()) return false
            return hashPin(pin) == storedHash
        }
    }
}
