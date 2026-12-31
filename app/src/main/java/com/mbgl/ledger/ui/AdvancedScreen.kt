package com.mbgl.ledger.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.TxnType

/** 高级数据分析（会员功能）。 */
@Composable
fun AdvancedScreen(onBack: () -> Unit) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    var month by remember { mutableStateOf(D.currentMonth()) }
    val ledgerIds = store.scopeLedgerIds()

    val (current, previous) = Calc.monthOverMonth(data, month, ledgerIds)
    val avgDaily = Calc.averageDaily(data, month, ledgerIds)
    val largest = Calc.largestExpense(data, month, ledgerIds)
    val activeDays = Calc.dailyStats(data, month, ledgerIds).count { it.expense > 0 }
    val yearStat = Calc.yearStat(data, D.yearOf(month), ledgerIds)
    val trend = Calc.trend(data, ledgerIds, 12)
    val slices = Calc.slices(data, Calc.monthTxns(data, month, ledgerIds), TxnType.EXPENSE)
    val changeRate = if (previous.expense > 0L) {
        (current.expense - previous.expense) * 100.0 / previous.expense
    } else {
        0.0
    }
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TopBar(title = "高级分析", onBack = onBack, subtitle = "会员专属数据洞察") }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthSelector(
                    month = month,
                    onPrev = { month = D.shiftMonth(month, -1) },
                    onNext = { month = D.shiftMonth(month, 1) }
                )
            }
        }

        item {
            AppCard {
                Text("环比上月", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("本月支出", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            Money.format(current.expense, settings.decimals),
                            style = MaterialTheme.typography.titleLarge,
                            color = AppColors.expense
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("上月支出", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            Money.format(previous.expense, settings.decimals),
                            style = MaterialTheme.typography.titleLarge,
                            color = AppColors.textSecondary
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("变化", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            text = if (previous.expense <= 0L) "—" else
                                (if (changeRate >= 0) "+" else "") +
                                    String.format(java.util.Locale.ROOT, "%.1f%%", changeRate),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (changeRate > 0) AppColors.expense else AppColors.income
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when {
                        previous.expense <= 0L -> "上月没有支出记录，暂无对比基准"
                        changeRate > 0 -> "本月花得比上月多，注意控制非必要开销"
                        changeRate < 0 -> "本月比上月更省，继续保持"
                        else -> "与上月持平"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary
                )
            }
        }

        item {
            AppCard {
                Text("消费画像", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                InfoRow("日均支出", Money.format(avgDaily, settings.decimals))
                InfoRow("记账笔数", "${current.count} 笔")
                InfoRow("活跃天数", "${activeDays} 天")
                InfoRow(
                    label = "最大单笔",
                    value = if (largest == null) "—" else {
                        Calc.categoryName(data, largest.categoryId) + " " +
                            Money.format(largest.amount, settings.decimals)
                    }
                )
                InfoRow(
                    label = "笔均支出",
                    value = Money.format(
                        if (current.count == 0) 0L else current.expense / current.count,
                        settings.decimals
                    )
                )
            }
        }

        item {
            AppCard {
                Text(
                    text = D.yearOf(month).toString() + " 年度汇总",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                InfoRow("全年支出", Money.format(yearStat.expense, settings.decimals), AppColors.expense)
                InfoRow("全年收入", Money.format(yearStat.income, settings.decimals), AppColors.income)
                InfoRow("全年结余", Money.format(yearStat.balance, settings.decimals), bold = true)
                InfoRow("全年笔数", "${yearStat.count} 笔")
            }
        }

        item {
            AppCard {
                Text("近 12 月趋势", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                GroupedBarChart(
                    groups = trend.size,
                    values = { group, series ->
                        val item = trend[group].second
                        if (series == 0) item.expense else item.income
                    },
                    labels = trend.map { it.first.substringAfter("-").trimStart('0') },
                    colors = listOf(AppColors.expense, AppColors.income),
                    chartHeight = 120.dp
                )
                Spacer(Modifier.height(8.dp))
                ChartLegend(
                    items = listOf("支出" to AppColors.expense, "收入" to AppColors.income)
                )
            }
        }

        item {
            AppCard {
                Text("账户净值", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (data.accounts.isEmpty()) {
                    EmptyHint("💳", "还没有添加账户")
                } else {
                    data.accounts.forEach { account ->
                        val balance = Calc.accountBalance(data, account.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(account.emoji)
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = Money.format(balance, settings.decimals),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (balance >= 0) MaterialTheme.colorScheme.onSurface else AppColors.expense
                            )
                        }
                    }
                    HairLine()
                    Spacer(Modifier.height(6.dp))
                    InfoRow(
                        label = "净资产合计",
                        value = Money.format(Calc.totalAssets(data), settings.decimals),
                        valueColor = accent,
                        bold = true
                    )
                }
            }
        }

        item {
            AppCard {
                Text("分类支出占比 TOP10", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (slices.isEmpty()) {
                    EmptyHint("📊", "本月暂无支出")
                } else {
                    val maxAmount = slices.first().amount.coerceAtLeast(1L)
                    slices.take(10).forEachIndexed { index, slice ->
                        RankRow(
                            rank = index + 1,
                            emoji = slice.emoji,
                            name = slice.name,
                            amountLabel = Money.format(slice.amount, settings.decimals),
                            percent = slice.amount.toFloat() / maxAmount,
                            color = Color(slice.color)
                        )
                    }
                }
            }
        }
    }
}
