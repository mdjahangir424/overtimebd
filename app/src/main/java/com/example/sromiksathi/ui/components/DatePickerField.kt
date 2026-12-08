package com.example.sromiksathi.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.Formatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Read-only DD-MM-YYYY field that opens the Material 3 calendar.
 * The selected value is returned in the app's existing storage format.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String,
    onDateSelected: (String) -> Unit,
    label: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = if (language == AppLanguage.BN) Formatters.toBanglaDigits(value) else value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = if (language == AppLanguage.BN) "ক্যালেন্ডার খুলুন" else "Open calendar",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = ddMmYyyyToUtcMillis(value)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(utcMillisToDdMmYyyy(millis))
                        }
                        showPicker = false
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) {
                    Text(if (language == AppLanguage.BN) "নির্বাচন করুন" else "Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(if (language == AppLanguage.BN) "বাতিল" else "Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun ddMmYyyyToUtcMillis(value: String): Long? {
    if (!Formatters.isValidDdMmYyyy(value)) return null
    val parts = value.split("-")
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US)
    calendar.clear()
    calendar.set(
        parts[2].toInt(),
        parts[1].toInt() - 1,
        parts[0].toInt(),
        0,
        0,
        0
    )
    return calendar.timeInMillis
}

private fun utcMillisToDdMmYyyy(millis: Long): String {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US)
    calendar.timeInMillis = millis
    return String.format(
        Locale.US,
        "%02d-%02d-%04d",
        calendar.get(Calendar.DAY_OF_MONTH),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.YEAR)
    )
}
