package com.example.sromiksathi.ui.profile

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.sromiksathi.core.datastore.AppSettings
import com.example.sromiksathi.core.datastore.FontSizePreference
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.WageStructureSpec
import com.example.sromiksathi.data.model.AttendanceRecord
import com.example.sromiksathi.data.model.AttendanceStatus
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.data.model.WorkerProfile
import com.example.sromiksathi.notifications.ReminderScheduler
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: WorkerProfile?,
    profileExistsInDb: Boolean,
    wageStructures: List<WageStructureSpec>,
    settings: AppSettings,
    strings: AppStrings,
    onSaveProfile: (WorkerProfile, Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateReminders: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSetAppLockPin: (String) -> Unit,
    onSetBiometricUnlock: (Boolean) -> Unit,
    onSetAutoLockTimeout: (Int) -> Unit,
    onSetFontSize: (FontSizePreference) -> Unit,
    onSetFinancialPreferences: (Int, Int) -> Unit,
    onSetNotificationDelivery: (Boolean, Boolean) -> Unit,
    onSaveEmergencyContact: (String, String, String) -> Unit,
    onOpenOvertime: () -> Unit,
    onOpenBackupExport: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    showSettingsSections: Boolean = true,
    overtimeRecords: List<OvertimeRecord> = emptyList(),
    attendanceRecords: List<AttendanceRecord> = emptyList()
) {
    val context = LocalContext.current
    val language = settings.language
    val isBn = language == AppLanguage.BN
    val p = profile ?: WorkerProfile()

    var showSalaryInfo by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showWageStructures by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEmergencyContactDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var emergencyName by remember(settings.emergencyContactName) { mutableStateOf(settings.emergencyContactName) }
    var emergencyRelation by remember(settings.emergencyContactRelation) { mutableStateOf(settings.emergencyContactRelation) }
    var emergencyPhone by remember(settings.emergencyContactPhone) { mutableStateOf(settings.emergencyContactPhone) }
    var salaryDayText by remember(settings.salaryPaymentDay) { mutableStateOf(settings.salaryPaymentDay.toString()) }
    var monthStartText by remember(settings.financialMonthStartDay) { mutableStateOf(settings.financialMonthStartDay.toString()) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.showNotificationNow(
                context = context,
                notificationId = 2001,
                title = strings.appName,
                body = if (isBn) "রিমাইন্ডার নোটিফিকেশন চালু হয়েছে।" else "Reminder notifications enabled."
            )
            onShowMessage(if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে।" else "Test notification sent.")
        } else {
            onShowMessage(if (isBn) "নোটিফিকেশন অনুমতি প্রয়োজন।" else "Notification permission is required.")
        }
    }

    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile page heading
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.profileTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isBn) {
                            if (showSettingsSections) "আপনার ব্যক্তিগত তথ্য, পছন্দ ও নিরাপত্তা এক জায়গায়" else "আপনার কর্মজীবন ও ব্যক্তিগত প্রোফাইল"
                        } else {
                            if (showSettingsSections) "Manage your personal details, preferences and security" else "Your work profile and personal details"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Worker Identity & Salary Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showProfileEditor = true }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = computeInitials(p.fullName),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.fullName.ifBlank { if (isBn) "নাম যোগ করুন" else "Add Your Name" },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val role = p.designation.ifBlank { if (isBn) "গার্মেন্টস কর্মী" else "RMG Worker" }
                                val factory = p.factoryName.ifBlank { if (isBn) "কারখানা যুক্ত করুন" else "Add Factory" }
                                Text(
                                    text = "$role • $factory",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { showProfileEditor = true },
                                modifier = Modifier.testTag("edit_profile_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = strings.editProfile,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val filled = listOf(p.fullName, p.phoneNumber, p.factoryName, p.factoryLocation, p.designation, p.employeeId, p.joiningDate)
                        val percent = filled.count { it.isNotBlank() } * 100 / filled.size
                        val percentText = if (isBn) Formatters.toBanglaDigits(percent.toString()) else percent.toString()
                        Text(
                            text = if (isBn) "প্রোফাইল $percentText% সম্পূর্ণ" else "Profile $percentText% complete",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Text(
                                        text = if (isBn) "গ্রেড" else "Grade",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = localizeSalaryGrade(p.salaryGrade, language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Text(
                                        text = if (isBn) "মূল বেতন" else "Basic Salary",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (profileExistsInDb) Formatters.formatTaka(p.basicSalary, language) else if (isBn) "যোগ করুন" else "Not set",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showSalaryInfo = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("salary_info_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "বেতন তথ্য" else "Salary Info",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenOvertime,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_overtime_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "ওভারটাইম" else "Overtime",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                val monthOt = overtimeRecords.filter { it.monthKey == monthKey }
                val minutes = monthOt.sumOf { it.totalMinutes }
                val presentDays = attendanceRecords.count { it.monthKey == monthKey && it.status == AttendanceStatus.PRESENT.name }
                fun digits(value: String) = if (isBn) Formatters.toBanglaDigits(value) else value
                val hoursText = digits("%d:%02d".format(Locale.US, minutes / 60, minutes % 60))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MonthStat(hoursText, if (isBn) "এই মাসের OT" else "OT this month", Modifier.weight(1f))
                    MonthStat(Formatters.formatTaka(monthOt.sumOf { it.earnings }, language), if (isBn) "OT আয়" else "OT pay", Modifier.weight(1f))
                    MonthStat(digits(presentDays.toString()), if (isBn) "হাজিরা (দিন)" else "Days present", Modifier.weight(1f))
                }
            }

            if (profileExistsInDb) {
                item {
                    val other = p.medicalAllowance + p.conveyanceAllowance + p.foodAllowance + p.dearnessAllowance + p.otherAllowance
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = cardBorder
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel(if (isBn) "বেতনের বিবরণ" else "Salary breakdown")
                            SalaryLine(if (isBn) "মূল বেতন" else "Basic", Formatters.formatTaka(p.basicSalary, language))
                            SalaryLine(if (isBn) "বাড়ি ভাড়া" else "House rent", Formatters.formatTaka(p.houseRentAllowance, language))
                            SalaryLine(if (isBn) "অন্যান্য ভাতা" else "Other allowances", Formatters.formatTaka(other, language))
                            HorizontalDivider()
                            SalaryLine(if (isBn) "মোট" else "Total", Formatters.formatTaka(p.basicSalary + p.houseRentAllowance + other, language), FontWeight.Bold)
                        }
                    }
                }
            }

            if (showSettingsSections) {
            // 2. Preferences Card (Language & Theme)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel(if (isBn) "পছন্দ" else "Preferences")

                        Text(
                            text = if (isBn) "ভাষা" else "Language",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SegmentedSelector(
                            options = AppLanguage.entries,
                            selected = settings.language,
                            labelProvider = { it.displayName },
                            tagPrefix = "lang_pill",
                            onSelect = onSetLanguage
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = if (isBn) "থিম" else "Theme",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SegmentedSelector(
                            options = ThemeMode.entries,
                            selected = settings.themeMode,
                            labelProvider = { mode ->
                                if (isBn) {
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "সিস্টেম"
                                        ThemeMode.LIGHT -> "লাইট"
                                        ThemeMode.DARK -> "ডার্ক"
                                    }
                                } else {
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                }
                            },
                            tagPrefix = "theme_pill",
                            onSelect = onSetThemeMode
                        )
                    }
                }
            }

            // 3. Reminders & Notifications Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionLabel(strings.remindersTitle)

                        SettingsSwitchRow(
                            title = if (isBn) "দৈনিক ওভারটাইম রিমাইন্ডার" else "Daily Overtime Reminder",
                            subtitle = if (isBn) "প্রতিদিন রাত ৮:০০টায় মনে করিয়ে দেবে" else "Reminds daily at 8:00 PM",
                            checked = settings.dailyOtReminderEnabled,
                            tag = "switch_daily_ot",
                            onCheckedChange = {
                                onUpdateReminders(
                                    it,
                                    settings.salaryReminderEnabled,
                                    settings.shopDueReminderEnabled,
                                    settings.loanDueReminderEnabled,
                                    settings.showAmountsOnLockScreen
                                )
                            }
                        )

                        SettingsSwitchRow(
                            title = if (isBn) "মাসিক বেতন রিমাইন্ডার" else "Monthly Salary Reminder",
                            subtitle = if (isBn) "প্রতি মাসে আপনার বেতনের দিনে সকালে জানাবে" else "Notifies in the morning on your salary day each month",
                            checked = settings.salaryReminderEnabled,
                            tag = "switch_salary_reminder",
                            onCheckedChange = {
                                onUpdateReminders(
                                    settings.dailyOtReminderEnabled,
                                    it,
                                    settings.shopDueReminderEnabled,
                                    settings.loanDueReminderEnabled,
                                    settings.showAmountsOnLockScreen
                                )
                            }
                        )

                        SettingsSwitchRow(
                            title = if (isBn) "দোকানের বাকি ও ধার রিমাইন্ডার" else "Shop & Loan Due Reminders",
                            subtitle = if (isBn) "প্রতি শুক্রবার সকালে মনে করিয়ে দেবে" else "Reminds every Friday morning",
                            checked = settings.shopDueReminderEnabled,
                            tag = "switch_due_reminder",
                            onCheckedChange = {
                                onUpdateReminders(
                                    settings.dailyOtReminderEnabled,
                                    settings.salaryReminderEnabled,
                                    it,
                                    it,
                                    settings.showAmountsOnLockScreen
                                )
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        ReminderScheduler.showNotificationNow(
                                            context = context,
                                            notificationId = 2002,
                                            title = strings.appName,
                                            body = if (settings.showAmountsOnLockScreen) {
                                                if (isBn) "দোকানের বাকি ও ওভারটাইম হিসাব আপডেট করুন।" else "Update your shop credit & overtime ledger."
                                            } else {
                                                if (isBn) "আপনার একটি হিসাব রিমাইন্ডার রয়েছে।" else "You have an accounting reminder."
                                            }
                                        )
                                        onShowMessage(if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে।" else "Test notification sent.")
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                .testTag("test_notification_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isBn) "টেস্ট নোটিফিকেশন পাঠান" else "Send Test Notification",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 4. Privacy & Security Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel(if (isBn) "গোপনীয়তা ও নিরাপত্তা" else "Privacy & Security")

                        SettingsSwitchRow(
                            title = if (isBn) "লক স্ক্রিনে টাকার অঙ্ক দেখান" else "Show Amounts on Lock Screen",
                            subtitle = if (isBn) "বন্ধ থাকলে অঙ্ক লুকানো থাকবে" else "When off, financial amounts stay hidden",
                            checked = settings.showAmountsOnLockScreen,
                            tag = "switch_lock_screen_amounts",
                            onCheckedChange = {
                                onUpdateReminders(
                                    settings.dailyOtReminderEnabled,
                                    settings.salaryReminderEnabled,
                                    settings.shopDueReminderEnabled,
                                    settings.loanDueReminderEnabled,
                                    it
                                )
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        val pinEnabled = settings.appLockPinHash.isNotBlank()
                        SettingsNavigationRow(
                            icon = Icons.Outlined.Lock,
                            title = if (isBn) "অ্যাপ লক" else "App Lock",
                            subtitle = if (pinEnabled) {
                                if (isBn) "পিন সুরক্ষা চালু আছে • পরিবর্তন করুন" else "PIN protection enabled • Manage"
                            } else {
                                if (isBn) "পিন দিয়ে সুরক্ষিত করুন" else "Protect with a 4-digit PIN"
                            },
                            tag = "row_app_lock",
                            onClick = { showAppLockDialog = true }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        SettingsSwitchRow(
                            title = if (isBn) "ফিঙ্গারপ্রিন্ট আনলক" else "Biometric unlock",
                            subtitle = if (isBn) "পিন সেট করার পর বায়োমেট্রিক চালু করুন" else "Enable after setting an app PIN",
                            checked = settings.biometricUnlockEnabled,
                            tag = "switch_biometric_unlock",
                            onCheckedChange = { enabled ->
                                onSetBiometricUnlock(enabled)
                            }
                        )
                        Text(if (isBn) "অটো-লক সময়" else "Auto-lock timeout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        SegmentedSelector(
                            options = listOf(0, 15, 30, 60, 120, 300),
                            selected = settings.autoLockTimeoutSeconds,
                            labelProvider = { seconds -> when (seconds) {
                                0 -> if (isBn) "তাৎক্ষণিক" else "Instant"
                                else -> if (isBn) "${seconds / 60} মিনিট" else "${seconds / 60} min"
                            } },
                            tagPrefix = "auto_lock_timeout",
                            onSelect = onSetAutoLockTimeout
                        )

                        SettingsNavigationRow(
                            icon = Icons.Outlined.Download,
                            title = if (isBn) "ব্যাকআপ ও এক্সপোর্ট" else "Backup & Export",
                            subtitle = if (isBn) "PDF বা JSON ফাইলে সংরক্ষণ করুন" else "Save as PDF or JSON file",
                            tag = "row_backup_export",
                            onClick = onOpenBackupExport
                        )
                    }
                }
            }

            // 5. Additional Profile & Settings
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel(if (isBn) "অতিরিক্ত সেটিংস" else "Additional Settings")
                        Text(if (isBn) "লেখার আকার" else "Font size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        SegmentedSelector(
                            options = FontSizePreference.entries,
                            selected = settings.fontSizePreference,
                            labelProvider = {
                                when (it) {
                                    FontSizePreference.SMALL -> if (isBn) "ছোট" else "Small"
                                    FontSizePreference.MEDIUM -> if (isBn) "মাঝারি" else "Medium"
                                    FontSizePreference.LARGE -> if (isBn) "বড়" else "Large"
                                }
                            },
                            tagPrefix = "font_size",
                            onSelect = onSetFontSize
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        SettingsSwitchRow(
                            title = if (isBn) "নোটিফিকেশন সাউন্ড" else "Notification sound",
                            subtitle = if (isBn) "রিমাইন্ডারে শব্দ ব্যবহার করুন" else "Play sound for reminders",
                            checked = settings.notificationSoundEnabled,
                            tag = "switch_notification_sound",
                            onCheckedChange = { onSetNotificationDelivery(it, settings.notificationVibrationEnabled) }
                        )
                        SettingsSwitchRow(
                            title = if (isBn) "ভাইব্রেশন" else "Vibration",
                            subtitle = if (isBn) "নোটিফিকেশনে ভাইব্রেশন ব্যবহার করুন" else "Vibrate for reminders",
                            checked = settings.notificationVibrationEnabled,
                            tag = "switch_notification_vibration",
                            onCheckedChange = { onSetNotificationDelivery(settings.notificationSoundEnabled, it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Text(if (isBn) "আর্থিক পছন্দ" else "Financial preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = salaryDayText, onValueChange = { salaryDayText = it.filter(Char::isDigit).take(2) },
                                label = { Text(if (isBn) "বেতন প্রদানের দিন" else "Salary day") },
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            OutlinedTextField(
                                value = monthStartText, onValueChange = { monthStartText = it.filter(Char::isDigit).take(2) },
                                label = { Text(if (isBn) "মাস শুরুর দিন" else "Month starts") },
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                        }
                        Button(onClick = {
                            val salaryDay = salaryDayText.toIntOrNull()
                            val monthDay = monthStartText.toIntOrNull()
                            if (salaryDay in 1..31 && monthDay in 1..28) {
                                onSetFinancialPreferences(salaryDay!!, monthDay!!)
                                onShowMessage(if (isBn) "আর্থিক পছন্দ সংরক্ষিত হয়েছে।" else "Financial preferences saved.")
                            } else onShowMessage(if (isBn) "বেতন দিন ১-৩১ এবং মাস শুরুর দিন ১-২৮ হতে হবে।" else "Enter salary day 1-31 and month start day 1-28.")
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (isBn) "আর্থিক পছন্দ সংরক্ষণ" else "Save financial preferences") }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        SettingsNavigationRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = if (isBn) "জরুরি যোগাযোগ" else "Emergency contact",
                            subtitle = settings.emergencyContactPhone.ifBlank { if (isBn) "যোগাযোগের তথ্য যোগ করুন" else "Add contact details" },
                            tag = "row_emergency_contact",
                            onClick = { showEmergencyContactDialog = true }
                        )
                        SettingsNavigationRow(
                            icon = Icons.Outlined.Schedule,
                            title = if (isBn) "অ্যাকাউন্ট কার্যক্রম" else "Account activity",
                            subtitle = if (isBn) "${settings.accountActivity.size}টি সাম্প্রতিক কার্যক্রম" else "${settings.accountActivity.size} recent activities",
                            tag = "row_account_activity",
                            onClick = { showActivityDialog = true }
                        )
                    }
                }
            }

            // 6. Help Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel(if (isBn) "সাহায্য" else "Help")

                        SettingsNavigationRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            title = if (isBn) "সাহায্য ও যোগাযোগ" else "Help & Contact",
                            subtitle = null,
                            tag = "row_help_contact",
                            onClick = { showHelpDialog = true }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        SettingsNavigationRow(
                            icon = Icons.Outlined.StarOutline,
                            title = if (isBn) "অ্যাপ রেটিং দিন" else "Rate App",
                            subtitle = null,
                            tag = "row_rate_app",
                            onClick = {
                                if (!launchPlayStoreRating(context)) {
                                    onShowMessage(if (isBn) "প্লে স্টোর পাওয়া যায়নি।" else "Play Store not available.")
                                }
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        SettingsNavigationRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = if (isBn) "মতামত জানান" else "Send Feedback",
                            subtitle = null,
                            tag = "row_send_feedback",
                            onClick = { showFeedbackDialog = true }
                        )
                    }
                }
            }

            }

            if (showSettingsSections) {
            // 6. Sign Out, Links, Version, Delete Account
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(20.dp),
                        border = cardBorder,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = strings.signOut,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.signOut,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showPrivacyDialog = true }
                                .padding(horizontal = 8.dp)
                                .testTag("privacy_policy_link")
                        ) {
                            Text(
                                text = strings.privacyPolicy,
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTermsDialog = true }
                                .padding(horizontal = 8.dp)
                                .testTag("terms_link")
                        ) {
                            Text(
                                text = strings.termsConditions,
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val versionText = if (isBn) {
                        "সংস্করণ ${Formatters.toBanglaDigits(BuildConfig.VERSION_NAME)}"
                    } else {
                        "Version ${BuildConfig.VERSION_NAME}"
                    }
                    Text(
                        text = versionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_account_btn")
                    ) {
                        Text(
                            text = strings.deleteAccount,
                            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showSalaryInfo) {
        SalaryInfoDialog(
            profile = p,
            language = language,
            strings = strings,
            onDismiss = { showSalaryInfo = false },
            onEditProfile = { showProfileEditor = true },
            onViewWageStructures = { showWageStructures = true }
        )
    }

    if (showProfileEditor) {
        ProfileEditorDialog(
            initial = p,
            strings = strings,
            language = language,
            onDismiss = { showProfileEditor = false },
            onSave = { updated ->
                onSaveProfile(updated, profileExistsInDb)
                showProfileEditor = false
            }
        )
    }

    if (showWageStructures) {
        WageStructuresDialog(
            structures = wageStructures,
            language = language,
            onDismiss = { showWageStructures = false }
        )
    }

    if (showAppLockDialog) {
        AppLockPinDialog(
            hasExistingPin = settings.appLockPinHash.isNotBlank(),
            storedPinHash = settings.appLockPinHash,
            language = language,
            onDismiss = { showAppLockDialog = false },
            onSavePin = onSetAppLockPin
        )
    }

    if (showEmergencyContactDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyContactDialog = false },
            title = { Text(if (isBn) "জরুরি যোগাযোগ" else "Emergency contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = emergencyName, onValueChange = { emergencyName = it }, label = { Text(if (isBn) "নাম" else "Name") }, singleLine = true)
                    OutlinedTextField(value = emergencyRelation, onValueChange = { emergencyRelation = it }, label = { Text(if (isBn) "সম্পর্ক" else "Relationship") }, singleLine = true)
                    OutlinedTextField(value = emergencyPhone, onValueChange = { emergencyPhone = it }, label = { Text(if (isBn) "ফোন নম্বর" else "Phone number") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (emergencyName.isNotBlank() && emergencyPhone.length >= 7) {
                    onSaveEmergencyContact(emergencyName, emergencyRelation, emergencyPhone)
                    showEmergencyContactDialog = false
                } else onShowMessage(if (isBn) "নাম ও সঠিক ফোন নম্বর দিন।" else "Enter a name and valid phone number.")
            }) { Text(if (isBn) "সংরক্ষণ" else "Save") } },
            dismissButton = { TextButton(onClick = { showEmergencyContactDialog = false }) { Text(if (isBn) "বাতিল" else "Cancel") } }
        )
    }

    if (showActivityDialog) {
        AlertDialog(
            onDismissRequest = { showActivityDialog = false },
            title = { Text(if (isBn) "অ্যাকাউন্ট কার্যক্রম" else "Account activity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (settings.accountActivity.isEmpty()) {
                        Text(if (isBn) "এখনো কোনো কার্যক্রম রেকর্ড হয়নি।" else "No activity has been recorded yet.")
                    } else settings.accountActivity.take(20).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { showActivityDialog = false }) { Text(if (isBn) "বন্ধ করুন" else "Close") } }
        )
    }

    if (showHelpDialog) {
        HelpSupportDialog(
            context = context,
            language = language,
            onDismiss = { showHelpDialog = false }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            context = context,
            language = language,
            onDismiss = { showFeedbackDialog = false },
            onSentMessage = onShowMessage
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Text(
                    "Overtime BD আপনার বেতন, ওভারটাইম, হাজিরা, দোকানের বাকি ও ধার-দেনার তথ্য শুধুমাত্র আপনার ব্যক্তিগত গুগল অ্যাকাউন্টের অধীনে নিরাপদ ফায়ারবেস ডেটাবেসে সংরক্ষণ করে। কোনো ব্যবহারকারীর আর্থিক তথ্য অন্য কোনো ব্যবহারকারীর সাথে শেয়ার করা হয় না। আপনি যেকোনো সময় সম্পূর্ণ ডেটা ব্যাকআপ নিতে বা অ্যাকাউন্ট মুছে ফেলতে পারেন।"
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(if (isBn) "ঠিক আছে" else "OK") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(strings.termsConditions) },
            text = {
                Text(
                    "এই অ্যাপটি বাংলাদেশ সরকার, ন্যূনতম মজুরি বোর্ড বা বিজিএমইএ-এর সাথে সরকারিভাবে যুক্ত নয়। ২০২৬ সালের ঘোষিত মজুরি কাঠামো সরকারি গেজেট প্রকাশ না হওয়া পর্যন্ত ঘোষিত/যাচাইয়ের অপেক্ষায় হিসেবে দেখানো হয়েছে। সব হিসাব আপনার প্রদত্ত স্যালারি স্লিপ অনুযায়ী গণনা করা হয়।"
                )
            },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text(if (isBn) "ঠিক আছে" else "OK") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccount) },
            text = { Text("আপনার অ্যাকাউন্ট ও সকল আর্থিক রেকর্ড স্থায়ীভাবে মুছে ফেলা হবে। এই কাজটি আর ফেরানো যাবে না।") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDeleteAccount() }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun MonthStat(value: String, label: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SalaryLine(label: String, value: String, weight: FontWeight = FontWeight.Normal) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun <T> SegmentedSelector(
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    tagPrefix: String,
    onSelect: (T) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, item ->
                val isSelected = item == selected
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(item) }
                        .testTag("${tagPrefix}_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = labelProvider(item),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun computeInitials(fullName: String): String {
    val words = fullName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words.first().first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        words.size == 1 -> words.first().take(2).uppercase()
        else -> "?"
    }
}
