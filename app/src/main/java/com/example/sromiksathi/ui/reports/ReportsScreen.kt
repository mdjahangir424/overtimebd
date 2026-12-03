package com.example.sromiksathi.ui.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.data.model.ExpenseCategory
import com.example.sromiksathi.reports.ReportType
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.sromiksathi.ui.viewmodel.DashboardSummary
import com.example.sromiksathi.ui.viewmodel.MainDataBundle
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.OvertimeGold
import com.example.ui.theme.ShopCreditBlue
import java.io.File

@Composable
fun ReportsScreen(
    bundle: MainDataBundle,
    summary: DashboardSummary,
    strings: AppStrings,
    language: AppLanguage,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGeneratePdf: (ReportType, (File) -> Unit) -> Unit,
    onExportBackup: ((File) -> Unit) -> Unit,
    onImportBackup: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val src = pendingSaveFile
        if (uri != null && src != null && src.exists()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                }
                onMessage(if (language == AppLanguage.BN) "পিডিএফ সেভ সম্পন্ন হয়েছে।" else "PDF saved successfully.")
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "Failed to save PDF")
            }
        }
        pendingSaveFile = null
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val src = pendingSaveFile
        if (uri != null && src != null && src.exists()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                }
                onMessage(if (language == AppLanguage.BN) "ব্যাকআপ ফাইল সেভ হয়েছে।" else "Backup saved successfully.")
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "Failed to save backup")
            }
        }
        pendingSaveFile = null
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!jsonText.isNullOrBlank()) {
                    onImportBackup(jsonText)
                } else {
                    onMessage(if (language == AppLanguage.BN) "খালি ফাইল নির্বাচন করা হয়েছে।" else "Selected file is empty.")
                }
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "Failed to read backup file")
            }
        }
    }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, strings.sharePdf))
    }

    val monthExpenses = bundle.expenses.filter { it.monthKey == summary.selectedMonthKey }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.reportsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                MonthSelectorBar(
                    monthKey = summary.selectedMonthKey,
                    language = language,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
                )
            }

            item {
                MonthlyOverviewBarChart(
                    title = strings.monthlyOverview,
                    data = listOf(
                        BarDatum(strings.totalIncome, summary.monthIncomeTotal, IncomeEmerald),
                        BarDatum(strings.totalOtEarnings, summary.monthOtEarnings, OvertimeGold),
                        BarDatum(strings.totalExpenses, summary.monthExpenseTotal, ExpenseCoral),
                        BarDatum(strings.totalShopCredit, summary.totalShopCreditDue, ShopCreditBlue)
                    ),
                    language = language
                )
            }

            item {
                val slices = ExpenseCategory.entries.mapIndexed { idx, cat ->
                    BarDatum(
                        label = if (language == AppLanguage.BN) cat.labelBn else cat.labelEn,
                        value = monthExpenses.filter { ExpenseCategory.safeValueOf(it.category) == cat }.sumOf { it.amount },
                        color = chartColorPalette[idx % chartColorPalette.size]
                    )
                }
                ExpenseBreakdownDonutChart(
                    title = if (language == AppLanguage.BN) "খরচের খাতসমূহ" else "Expense Categories",
                    slices = slices,
                    language = language
                )
            }

            item {
                Text(
                    text = if (language == AppLanguage.BN) "বাংলা পিডিএফ বিবরণী (PDF)" else "Bengali PDF Statements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(ReportType.entries) { reportType ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = reportType.titleBn,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (language == AppLanguage.BN) reportType.titleBn else reportType.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onGeneratePdf(reportType) { file ->
                                        pendingSaveFile = file
                                        savePdfLauncher.launch(file.name)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_pdf_${reportType.name}")
                            ) {
                                Icon(Icons.Default.SaveAlt, contentDescription = strings.savePdf, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.savePdf)
                            }
                            Button(
                                onClick = {
                                    onGeneratePdf(reportType) { file ->
                                        shareFile(file, "application/pdf")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_pdf_${reportType.name}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = strings.sharePdf, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.sharePdf)
                            }
                        }
                    }
                }
            }

            // Full JSON Backup & Restore Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = strings.exportBackupJson,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (language == AppLanguage.BN) "আপনার সব হিসাব নিরাপদে সংরক্ষণ ও পুনরুদ্ধার করুন" else "Export or restore a complete JSON backup of all your ledgers",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    restoreJsonLauncher.launch(arrayOf("application/json", "text/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_json_backup_btn")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = strings.importBackupJson, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.importBackupJson)
                            }
                            Button(
                                onClick = {
                                    onExportBackup { file ->
                                        pendingSaveFile = file
                                        saveJsonLauncher.launch(file.name)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_json_backup_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = strings.exportBackupJson, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (language == AppLanguage.BN) "ব্যাকআপ" else "Export")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
