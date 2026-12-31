package com.mbgl.ledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.Txn
import com.mbgl.ledger.data.TxnType

/** 首页：本月概览 + 预算 + 趋势 + 构成 + 最近流水。 */
@Composable
fun HomeScreen(
    onAdd: (TxnType) -> Unit,
    onEdit: (Txn) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenLedgers: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRecords: () -> Unit
) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    val ledgerIds = store.scopeLedgerIds()
    val month = D.currentMonth()

    val stat = Calc.monthStat(data, month, ledgerIds)
    val monthTxns = Calc.monthTxns(data, month, ledgerIds)
    val expenseSlices = Calc.slices(data, monthTxns, TxnType.EXPENSE)
    val budgetKey = if (settings.scopeAll) "" else store.currentLedger().id
    val usage = Calc.budgetUsage(data, month, budgetKey, ledgerIds)
    val recent = Calc.sortedTxns(monthTxns).take(6)
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = D.monthTitle(month),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.textTertiary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onOpenLedgers() }
                    ) {
                        Text(
                            text = if (settings.scopeAll) "📚 全部账本" else
                                "${store.currentLedger().emoji} ${store.currentLedger().name}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "  ⌄",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.textTertiary
                        )
                    }
                }
                if (store.isVip()) {
                    Badge(text = data.vip.planTitle())
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.cardAlt)
                        .clickable { store.toggleScopeAll() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (settings.scopeAll) "汇总中" else "仅当前",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.textSecondary
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(lerp(accent, Color.White, 0.16f), lerp(accent, Color.Black, 0.22f))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "本月支出",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "¥ " + Money.format(stat.expense, settings.decimals),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        SummaryCell(
                            label = "本月收入",
                            value = Money.format(stat.income, settings.decimals),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCell(
                            label = "本月结余",
                            value = Money.format(stat.balance, settings.decimals),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCell(
                            label = "总资产",
                            value = Money.format(Calc.totalAssets(data), settings.decimals),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (settings.showBudget) {
            item {
                AppCard(onClick = onOpenBudget) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "月预算",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.weight(1f))
                        if (usage.total <= 0L) {
                            Text(
                                text = "去设置 ›",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        } else {
                            Text(
                                text = "${(usage.percent * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (usage.percent >= 1f) AppColors.expense else accent
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (usage.total <= 0L) {
                        Text(
                            text = "还没有设置本月预算，设置后可实时预警超支",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    } else {
                        ProgressBar(
                            percent = usage.percent,
                            color = if (usage.percent >= 1f) AppColors.expense else accent,
                            height = 10.dp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Text(
                                text = "已用 " + Money.format(usage.used, settings.decimals),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.textSecondary
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = if (usage.remain >= 0) {
                                    "剩余 " + Money.format(usage.remain, settings.decimals)
                                } else {
                                    "已超支 " + Money.format(-usage.remain, settings.decimals)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (usage.remain >= 0) AppColors.textSecondary else AppColors.expense
                            )
                        }
                    }
                }
            }
        }

        if (settings.showQuickAdd) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAction("✏️", "记支出", Modifier.weight(1f)) { onAdd(TxnType.EXPENSE) }
                    QuickAction("💰", "记收入", Modifier.weight(1f)) { onAdd(TxnType.INCOME) }
                    QuickAction("📊", "统计", Modifier.weight(1f)) { onOpenStats() }
                    QuickAction("🎟️", "会员", Modifier.weight(1f)) { onOpenVip() }
                }
            }
        }

        if (settings.showTrend) {
            item {
                val trend = Calc.trend(data, ledgerIds, 6)
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("近 6 月收支", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "统计 ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            modifier = Modifier.clickable { onOpenStats() }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    GroupedBarChart(
                        groups = trend.size,
                        values = { group, series ->
                            val st = trend[group].second
                            if (series == 0) st.expense else st.income
                        },
                        labels = trend.map { item ->
                            val monthNumber = item.first.substringAfter("-").trimStart('0')
                            "${monthNumber}月"
                        },
                        colors = listOf(AppColors.expense, AppColors.income),
                        chartHeight = 116.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    ChartLegend(
                        items = listOf(
                            "支出" to AppColors.expense,
                            "收入" to AppColors.income
                        )
                    )
                }
            }
        }

        if (expenseSlices.isNotEmpty()) {
            item {
                AppCard {
                    Text("本月支出构成", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(
                            slices = expenseSlices,
                            modifier = Modifier.size(104.dp),
                            strokeWidth = 13.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "共 ${stat.count} 笔",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppColors.textTertiary
                                )
                                Text(
                                    text = Money.compact(stat.expense),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        DonutLegend(
                            slices = expenseSlices,
                            modifier = Modifier.weight(1f),
                            maxItems = 4,
                            decimals = settings.decimals
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("最近流水", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "全部 ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.clickable { onOpenRecords() }
                )
            }
        }

        if (recent.isEmpty()) {
            item { EmptyHint("🪄", "本月还没有记账，点右上角或下方 + 记一笔") }
        } else {
            items(items = recent, key = { it.id }) { txn ->
                AppCard(padding = 12.dp, onClick = { onEdit(txn) }) {
                    TxnRow(data = data, txn = txn, showLedger = settings.scopeAll, onClick = { onEdit(txn) })
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
    }
}

@Composable
private fun QuickAction(
    emoji: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.card)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 19.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.textSecondary
        )
    }
}
