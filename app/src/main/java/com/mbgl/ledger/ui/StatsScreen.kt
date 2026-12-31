package com.mbgl.ledger.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.mbgl.ledger.data.Slice
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.TxnType

/** 图像化统计：占比环图、每日柱状、星期分布、分类排行。 */
@Composable
fun StatsScreen(onOpenAdvanced: () -> Unit, onOpenVip: () -> Unit) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    var month by remember { mutableStateOf(D.currentMonth()) }
    var type by remember { mutableStateOf(TxnType.EXPENSE) }

    val ledgerIds = store.scopeLedgerIds()
    val monthTxns = Calc.monthTxns(data, month, ledgerIds)
    val stat = Calc.stat(monthTxns)
    val slices: List<Slice> = Calc.slices(data, monthTxns, type)
    val total = slices.sumOf { it.amount }
    val daily = Calc.dailyStats(data, month, ledgerIds)
    val weekday = Calc.weekdayStats(data, month, ledgerIds)
    val maxWeekday = weekday.maxOrNull() ?: 0L
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TopBar(
                title = "统计",
                subtitle = if (settings.scopeAll) "全部账本汇总" else
                    store.currentLedger().emoji + " " + store.currentLedger().name
            )
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthSelector(
                    month = month,
                    onPrev = { month = D.shiftMonth(month, -1) },
                    onNext = { month = D.shiftMonth(month, 1) }
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("支出", type == TxnType.EXPENSE) { type = TxnType.EXPENSE }
                    Pill("收入", type == TxnType.INCOME) { type = TxnType.INCOME }
                }
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (type == TxnType.EXPENSE) "本月支出" else "本月收入",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                        Text(
                            text = "¥ " + Money.format(total, settings.decimals),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "共 ${slices.size} 个分类 · ${stat.count} 笔流水",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    DonutChart(
                        slices = slices,
                        modifier = Modifier.size(96.dp),
                        strokeWidth = 12.dp
                    ) {
                        Text(
                            text = if (type == TxnType.EXPENSE) "支出" else "收入",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.textTertiary
                        )
                    }
                }

                if (slices.isEmpty()) {
                    EmptyHint("📉", "本月暂无数据")
                } else {
                    Spacer(Modifier.height(14.dp))
                    HairLine()
                    Spacer(Modifier.height(12.dp))
                    DonutLegend(slices = slices, maxItems = 8, decimals = settings.decimals)
                }
            }
        }

        item {
            AppCard {
                Text("每日支出", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                GroupedBarChart(
                    groups = daily.size,
                    values = { group, _ -> daily[group].expense },
                    labels = emptyList(),
                    colors = listOf(accent),
                    chartHeight = 104.dp,
                    showLabels = false
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("1日", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${daily.size}日",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.textTertiary
                    )
                }
            }
        }

        item {
            AppCard {
                Text("星期分布", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                GroupedBarChart(
                    groups = 7,
                    values = { group, _ -> weekday[group] },
                    labels = listOf("一", "二", "三", "四", "五", "六", "日"),
                    colors = listOf(Color(0xFF8B5CF6)),
                    chartHeight = 96.dp
                )
                Spacer(Modifier.height(8.dp))
                val peakIndex = weekday.indexOf(maxWeekday)
                if (maxWeekday > 0L) {
                    Text(
                        text = "花钱最多的是每" + D.weekdayName(peakIndex + 1) +
                            " · " + Money.format(maxWeekday, settings.decimals),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.textTertiary
                    )
                }
            }
        }

        if (slices.isNotEmpty()) {
            item {
                AppCard {
                    Text("分类排行", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    val maxAmount = slices.first().amount.coerceAtLeast(1L)
                    slices.take(8).forEachIndexed { index, slice ->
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

        item {
            if (store.isVip()) {
                AppCard(onClick = onOpenAdvanced) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔍", style = MaterialTheme.typography.titleLarge)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text("高级数据分析", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "环比同比、消费画像、账户余额、年度汇总",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.textTertiary
                            )
                        }
                        Text("›", style = MaterialTheme.typography.titleLarge, color = AppColors.textTertiary)
                        Spacer(Modifier.width(2.dp))
                    }
                }
            } else {
                LockCard(
                    title = "高级数据分析",
                    desc = "月份对比、消费画像、账户净值等深度指标",
                    onUnlock = onOpenVip
                )
            }
        }
    }
}
