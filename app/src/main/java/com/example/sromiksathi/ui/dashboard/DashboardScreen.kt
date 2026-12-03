package com.example.sromiksathi.ui.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.data.model.PaymentStatus
import com.example.sromiksathi.ui.components.EmptyStateCard
import com.example.sromiksathi.ui.components.MetricStatCard
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.sromiksathi.ui.components.SectionHeader
import com.example.sromiksathi.ui.reports.BarDatum
import com.example.sromiksathi.ui.reports.MonthlyOverviewBarChart
import com.example.sromiksathi.ui.viewmodel.DashboardSummary
import com.example.sromiksathi.ui.viewmodel.MainDataBundle
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LoanBorrowedOrange
import com.example.ui.theme.LoanLentTeal
import com.example.ui.theme.OvertimeGold
import com.example.ui.theme.ShopCreditBlue

data class RecentFeedItem(
    val title: String,
    val subtitle: String,
    val date: String,
    val amountText: String,
    val color: Color,
    val icon: ImageVector
)

@Composable
fun DashboardScreen(
    bundle: MainDataBundle,
    summary: DashboardSummary,
    strings: AppStrings,
    language: AppLanguage,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSetupProfile: () -> Unit,
    onOpenOvertime: () -> Unit,
    onOpenShopCredit: () -> Unit,
    onOpenLent: () -> Unit,
    onOpenBorrowed: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenSalaryCalculator: () -> Unit,
    isGuest: Boolean,
    onSignIn: () -> Unit
) {
    val recentItems = buildRecentFeed(bundle, language)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isGuest) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth().testTag("dashboard_guest_signin_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.BN) "Overtime BD" else "Overtime BD",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (language == AppLanguage.BN) "আপনার কাজ, আপনার সাথী" else "Your work, your companion",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.BN) "Guest Mode" else "Guest Mode",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (language == AppLanguage.BN) "আগে থেকেই কি আপনার অ্যাকাউন্ট আছে?"
                                else "Already have an account?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (language == AppLanguage.BN)
                                    "আপনার পুরোনো Google Account দিয়ে সাইন ইন করে আগের তথ্য ফিরে পান।"
                                else "Sign in with your existing Google Account to access your saved data.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onSignIn,
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                                    .testTag("dashboard_google_signin_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "G",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (language == AppLanguage.BN) "Google দিয়ে সাইন ইন করুন"
                                    else "Sign in with Google",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (language == AppLanguage.BN)
                                        "✓  নতুন ব্যবহারকারী? Guest হিসেবে ব্যবহার চালিয়ে যান"
                                    else "✓  New here? Continue using Guest Mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            item {
                MonthSelectorBar(
                    monthKey = summary.selectedMonthKey,
                    language = language,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
                )
            }

            if (!summary.profileExistsInDb) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Setup profile",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (language == AppLanguage.BN) "আপনার বেতন ও প্রোফাইল সেটআপ করুন"
                                    else "Set up your worker profile & salary slip",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = if (language == AppLanguage.BN) "সঠিক ওভারটাইম ও বেতন হিসাবের জন্য মূল বেতন যোগ করুন।"
                                    else "Add basic salary for accurate OT & salary estimates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onSetupProfile,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary
                                ),
                                modifier = Modifier.testTag("dashboard_setup_profile_btn")
                            ) {
                                Text(if (language == AppLanguage.BN) "সেটআপ" else "Setup")
                            }
                        }
                    }
                }
            }

            // Hero Salary & Balance Card
            item {
                val paymentStatus = PaymentStatus.safeValueOf(summary.savedSalaryRecord?.paymentStatus)
                val statusBadge = if (paymentStatus == PaymentStatus.PAID) {
                    if (language == AppLanguage.BN) paymentStatus.labelBn else paymentStatus.labelEn
                } else {
                    strings.unpaidSalaryBadge
                }

                val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
                val salaryCardGradient = listOf(
                    Color(0xFF0D47A1),
                    Color(0xFF1565C0),
                    Color(0xFF2196F3)
                )
                val salaryPrimaryText = Color.White
                val salarySecondaryText = Color(0xFFD6E4F5)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(colors = salaryCardGradient))
                        .clickable { onOpenSalaryCalculator() }
                        .padding(22.dp)
                        .testTag("hero_salary_card")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.BN)
                                        "আসসালামু আলাইকুম, ওয়েলকাম"
                                    else "Assalamu Alaikum, Welcome",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = salarySecondaryText
                                )
                                Text(
                                    text = summary.profile?.fullName?.ifBlank { "শ্রমিক" } ?: "শ্রমিক",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = salaryPrimaryText,
                                    softWrap = true
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = salaryPrimaryText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.estimatedSalary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = salarySecondaryText
                        )
                        Text(
                            text = Formatters.formatTaka(summary.estimatedMonthlySalary, language),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = salaryPrimaryText
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.confirmedSalary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = salarySecondaryText
                                )
                                Text(
                                    text = Formatters.formatTaka(summary.confirmedPaidSalary, language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = salaryPrimaryText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.estimatedBalance,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = salarySecondaryText
                                )
                                Text(
                                    text = Formatters.formatTaka(summary.estimatedAvailableBalance, language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = salaryPrimaryText
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions (6 primary actions)
            item {
                SectionHeader(title = strings.quickActions)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionButton(
                            label = strings.actionAddOt,
                            icon = Icons.Default.AccessTimeFilled,
                            color = OvertimeGold,
                            tag = "quick_add_ot",
                            onClick = onOpenOvertime,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = strings.actionShopCredit,
                            icon = Icons.Default.Storefront,
                            color = ShopCreditBlue,
                            tag = "quick_shop_credit",
                            onClick = onOpenShopCredit,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = strings.actionLendMoney,
                            icon = Icons.Default.ArrowUpward,
                            color = LoanLentTeal,
                            tag = "quick_lend_money",
                            onClick = onOpenLent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionButton(
                            label = strings.actionBorrowMoney,
                            icon = Icons.Default.ArrowDownward,
                            color = LoanBorrowedOrange,
                            tag = "quick_borrow_money",
                            onClick = onOpenBorrowed,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = strings.actionAddExpense,
                            icon = Icons.Default.ShoppingCart,
                            color = ExpenseCoral,
                            tag = "quick_add_expense",
                            onClick = onOpenExpenses,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            label = strings.actionAddIncome,
                            icon = Icons.Default.AddCard,
                            color = IncomeEmerald,
                            tag = "quick_add_income",
                            onClick = onOpenIncome,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Key Metrics Grid (OT, Income/Expense, Shop Credit, Loans)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            title = strings.totalOtHours,
                            value = Formatters.formatHoursMinutes(summary.monthOtMinutes, language),
                            subtitle = Formatters.formatTaka(summary.monthOtEarnings, language),
                            icon = Icons.Default.AccessTimeFilled,
                            accentColor = OvertimeGold,
                            onClick = onOpenOvertime,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = strings.totalShopCredit,
                            value = Formatters.formatTaka(summary.totalShopCreditDue, language),
                            icon = Icons.Default.Storefront,
                            accentColor = ShopCreditBlue,
                            onClick = onOpenShopCredit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            title = strings.totalIncome,
                            value = Formatters.formatTaka(summary.monthIncomeTotal, language),
                            icon = Icons.Default.Payments,
                            accentColor = IncomeEmerald,
                            onClick = onOpenIncome,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = strings.totalExpenses,
                            value = Formatters.formatTaka(summary.monthExpenseTotal, language),
                            icon = Icons.Default.AccountBalanceWallet,
                            accentColor = ExpenseCoral,
                            onClick = onOpenExpenses,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            title = strings.totalMoneyLent,
                            value = Formatters.formatTaka(summary.totalMoneyLentOutstanding, language),
                            icon = Icons.Default.VolunteerActivism,
                            accentColor = LoanLentTeal,
                            onClick = onOpenLent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = strings.totalMoneyBorrowed,
                            value = Formatters.formatTaka(summary.totalMoneyBorrowedOutstanding, language),
                            icon = Icons.Default.Calculate,
                            accentColor = LoanBorrowedOrange,
                            onClick = onOpenBorrowed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Monthly Overview Chart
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

            // Recent Transactions
            item {
                SectionHeader(title = strings.recentTransactions)
            }

            if (recentItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        message = strings.noTransactionsYet
                    )
                }
            } else {
                items(recentItems) { item ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(item.color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.color,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.subtitle} • ${item.date}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.amountText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = item.color
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildRecentFeed(bundle: MainDataBundle, language: AppLanguage): List<RecentFeedItem> {
    val list = mutableListOf<Pair<String, RecentFeedItem>>()
    bundle.overtimeRecords.take(4).forEach {
        list.add(
            Formatters.dateToDocId(it.date) to RecentFeedItem(
                title = if (language == AppLanguage.BN) "ওভারটাইম (${Formatters.formatHoursMinutes(it.totalMinutes, language)})" else "Overtime (${Formatters.formatHoursMinutes(it.totalMinutes, language)})",
                subtitle = if (language == AppLanguage.BN) "ওটি আয়" else "OT Earnings",
                date = it.date,
                amountText = "+${Formatters.formatTaka(it.earnings, language)}",
                color = OvertimeGold,
                icon = Icons.Default.AccessTimeFilled
            )
        )
    }
    bundle.shopTransactions.take(4).forEach {
        list.add(
            Formatters.dateToDocId(it.date) to RecentFeedItem(
                title = "${it.shopName}: ${it.productName}",
                subtitle = if (language == AppLanguage.BN) "দোকানের খাতা" else "Shop Credit",
                date = it.date,
                amountText = Formatters.formatTaka(if (it.totalAmount > 0) it.totalAmount else it.paidAmount, language),
                color = ShopCreditBlue,
                icon = Icons.Default.Storefront
            )
        )
    }
    bundle.incomes.take(4).forEach {
        list.add(
            Formatters.dateToDocId(it.date) to RecentFeedItem(
                title = it.title,
                subtitle = if (language == AppLanguage.BN) "আয়" else "Income",
                date = it.date,
                amountText = "+${Formatters.formatTaka(it.amount, language)}",
                color = IncomeEmerald,
                icon = Icons.Default.AddCard
            )
        )
    }
    bundle.expenses.take(4).forEach {
        list.add(
            Formatters.dateToDocId(it.date) to RecentFeedItem(
                title = it.title,
                subtitle = if (language == AppLanguage.BN) "খরচ" else "Expense",
                date = it.date,
                amountText = "-${Formatters.formatTaka(it.amount, language)}",
                color = ExpenseCoral,
                icon = Icons.Default.ShoppingCart
            )
        )
    }
    return list.sortedByDescending { it.first }.take(8).map { it.second }
}
