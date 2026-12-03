package com.example.sromiksathi.ui.hisab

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.ui.viewmodel.DashboardSummary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LoanBorrowedOrange
import com.example.ui.theme.LoanLentTeal
import com.example.ui.theme.OvertimeGold
import com.example.ui.theme.ShopCreditBlue

private data class HisabMenuItem(
    val title: String,
    val subtitle: String,
    val badgeValue: String,
    val icon: ImageVector,
    val color: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HisabHubScreen(
    summary: DashboardSummary,
    strings: AppStrings,
    language: AppLanguage,
    onOpenOvertime: () -> Unit,
    onOpenSalaryCalculator: () -> Unit,
    onOpenShopCredit: () -> Unit,
    onOpenLent: () -> Unit,
    onOpenBorrowed: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenExpenses: () -> Unit
) {
    val menuItems = listOf(
        HisabMenuItem(
            title = strings.overtimeTitle,
            subtitle = if (language == AppLanguage.BN) "দৈনিক, সাপ্তাহিক ও মাসিক ওটি হিসাব" else "Daily, weekly & monthly OT tracking",
            badgeValue = Formatters.formatTaka(summary.monthOtEarnings, language),
            icon = Icons.Default.AccessTimeFilled,
            color = OvertimeGold,
            tag = "hisab_overtime_card",
            onClick = onOpenOvertime
        ),
        HisabMenuItem(
            title = strings.salaryCalcTitle,
            subtitle = if (language == AppLanguage.BN) "মূল বেতন, ভাতা, ওটি ও বোনাস হিসাব" else "Basic, allowances, OT & bonus",
            badgeValue = Formatters.formatTaka(summary.estimatedMonthlySalary, language),
            icon = Icons.Default.Calculate,
            color = MaterialTheme.colorScheme.secondary,
            tag = "hisab_salary_card",
            onClick = onOpenSalaryCalculator
        ),
        HisabMenuItem(
            title = strings.shopCreditTitle,
            subtitle = if (language == AppLanguage.BN) "মুদি দোকানের বাকি ও জমা হিসাব" else "Local shop purchases & balances",
            badgeValue = Formatters.formatTaka(summary.totalShopCreditDue, language),
            icon = Icons.Default.Storefront,
            color = ShopCreditBlue,
            tag = "hisab_shop_credit_card",
            onClick = onOpenShopCredit
        ),
        HisabMenuItem(
            title = strings.lentTitle,
            subtitle = if (language == AppLanguage.BN) "অন্যকে ধার দেওয়া টাকা ও আদায়" else "Receivables & repayments",
            badgeValue = Formatters.formatTaka(summary.totalMoneyLentOutstanding, language),
            icon = Icons.Default.ArrowUpward,
            color = LoanLentTeal,
            tag = "hisab_lent_card",
            onClick = onOpenLent
        ),
        HisabMenuItem(
            title = strings.borrowedTitle,
            subtitle = if (language == AppLanguage.BN) "অন্যের কাছ থেকে নেওয়া ধার ও পরিশোধ" else "Liabilities & repayments",
            badgeValue = Formatters.formatTaka(summary.totalMoneyBorrowedOutstanding, language),
            icon = Icons.Default.ArrowDownward,
            color = LoanBorrowedOrange,
            tag = "hisab_borrowed_card",
            onClick = onOpenBorrowed
        ),
        HisabMenuItem(
            title = strings.incomeTitle,
            subtitle = if (language == AppLanguage.BN) "বেতন, ওটি, বোনাস ও অন্যান্য আয়" else "Salary, OT, bonus & other income",
            badgeValue = Formatters.formatTaka(summary.monthIncomeTotal, language),
            icon = Icons.Default.AddCard,
            color = IncomeEmerald,
            tag = "hisab_income_card",
            onClick = onOpenIncome
        ),
        HisabMenuItem(
            title = strings.expenseTitle,
            subtitle = if (language == AppLanguage.BN) "খাবার, বাড়ি ভাড়া, যাতায়াত ও পরিবার" else "Food, rent, transport & family",
            badgeValue = Formatters.formatTaka(summary.monthExpenseTotal, language),
            icon = Icons.Default.ShoppingCart,
            color = ExpenseCoral,
            tag = "hisab_expense_card",
            onClick = onOpenExpenses
        )
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = strings.hisabTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.hisabSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(menuItems) { item ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { item.onClick() }
                        .testTag(item.tag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(item.color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.color,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = item.badgeValue,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = item.color
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = item.title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
