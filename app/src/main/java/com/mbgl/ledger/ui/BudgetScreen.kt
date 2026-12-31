package com.mbgl.ledger.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.TxnType

/** 月预算：总额 + 分类预算，实时预警。 */
@Composable
fun BudgetScreen(onBack: () -> Unit, onOpenVip: () -> Unit) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    var month by remember { mutableStateOf(D.currentMonth()) }
    val ledgerIds = store.scopeLedgerIds()
    val budgetKey = if (settings.scopeAll) "" else store.currentLedger().id
    val usage = Calc.budgetUsage(data, month, budgetKey, ledgerIds)

    var editing by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }

    val expenseCategories = data.categories
        .filter { it.type == TxnType.EXPENSE }
        .sortedBy { it.sort }
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TopBar(
                title = "月预算",
                onBack = onBack,
                subtitle = if (settings.scopeAll) "全部账本共用" else store.currentLedger().name
            )
        }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("本月总预算", style = MaterialTheme.typography.bodySmall, color = AppColors.textTertiary)
                        Text(
                            text = if (usage.total <= 0L) "未设置" else "¥ " + Money.format(usage.total, settings.decimals),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clickable {
                                editing = ""
                                input = if (usage.total > 0L) Money.toInput(usage.total) else ""
                            }
                    ) {
                        Text("设置", style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                }

                if (usage.total > 0L) {
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(
                        percent = usage.percent,
                        color = if (usage.percent >= 1f) AppColors.expense else accent,
                        height = 12.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "已用 " + Money.format(usage.used, settings.decimals),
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
                            color = if (usage.remain >= 0) AppColors.income else AppColors.expense
                        )
                    }
                    if (usage.remain < 0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "本月已超出预算，建议查看统计页找出超支分类",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.expense
                        )
                    }
                }
            }
        }

        item { SectionTitle("分类预算") }

        items(items = expenseCategories, key = { it.id }) { category ->
            val limit = usage.budget.limits[category.id] ?: 0L
            val used = Calc.monthTxns(data, month, ledgerIds)
                .filter { it.type == TxnType.EXPENSE && it.categoryId == category.id }
                .sumOf { it.amount }
            AppCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBox(category.emoji, Color(category.color), 34.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(category.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (limit <= 0L) "未设预算 · 已用 " + Money.format(used, settings.decimals)
                            else "已用 ${Money.format(used, settings.decimals)} / ${Money.format(limit, settings.decimals)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    Text(
                        text = if (limit <= 0L) "设置" else "修改",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.clickable {
                            editing = category.id
                            input = if (limit > 0L) Money.toInput(limit) else ""
                        }
                    )
                }
                if (limit > 0L) {
                    Spacer(Modifier.height(9.dp))
                    val percent = (used.toFloat() / limit).coerceIn(0f, 1f)
                    ProgressBar(
                        percent = percent,
                        color = if (used > limit) AppColors.expense else Color(category.color),
                        height = 6.dp
                    )
                }
            }
        }

        item {
            AppCard(color = AppColors.cardAlt) {
                Text(
                    text = "小提示",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "预算按月保存，可分别为每个账本设置；开启「汇总全部账本」后使用全局预算。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textSecondary
                )
            }
        }
    }

    val target = editing
    if (target != null) {
        val isTotal = target.isEmpty()
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (isTotal) "设置本月总预算" else "设置分类预算") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() || ch == '.' }.take(9) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    placeholder = { Text("0.00") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = Money.parse(input)
                    val limits = usage.budget.limits.toMutableMap()
                    if (isTotal) {
                        store.setBudget(month, budgetKey, value, limits)
                    } else {
                        if (value <= 0L) limits.remove(target) else limits[target] = value
                        store.setBudget(month, budgetKey, usage.budget.total, limits)
                    }
                    editing = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("取消") }
            }
        )
    }
}
