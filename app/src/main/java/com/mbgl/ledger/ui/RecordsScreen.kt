package com.mbgl.ledger.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.Txn
import com.mbgl.ledger.data.TxnType

/** 账单流水：按月、按类型筛选，支持备注搜索，点击编辑。 */
@Composable
fun RecordsScreen(onEdit: (Txn) -> Unit) {
    val store = Store.of()
    val data = store.data
    var month by remember { mutableStateOf(D.currentMonth()) }
    var typeFilter by remember { mutableStateOf<TxnType?>(null) }
    var query by remember { mutableStateOf("") }

    val ledgerIds = store.scopeLedgerIds()
    var list = Calc.monthTxns(data, month, ledgerIds)
    if (typeFilter != null) list = list.filter { it.type == typeFilter }
    if (query.isNotBlank()) {
        list = list.filter {
            it.note.contains(query, true) ||
                Calc.categoryName(data, it.categoryId).contains(query, true)
        }
    }
    val stat = Calc.stat(list)
    val groups = Calc.groupByDay(list)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TopBar(
                title = "账单",
                subtitle = if (data.settings.scopeAll) "全部账本汇总" else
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
                Text(
                    text = "${stat.count} 笔",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary
                )
            }
        }

        item {
            AppCard(padding = 14.dp) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("支出", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            text = Money.format(stat.expense, data.settings.decimals),
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.expense
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("收入", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            text = Money.format(stat.income, data.settings.decimals),
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.income
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("结余", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            text = Money.format(stat.balance, data.settings.decimals),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("全部", typeFilter == null) { typeFilter = null }
                Pill("支出", typeFilter == TxnType.EXPENSE) { typeFilter = TxnType.EXPENSE }
                Pill("收入", typeFilter == TxnType.INCOME) { typeFilter = TxnType.INCOME }
                Pill("转账", typeFilter == TxnType.TRANSFER) { typeFilter = TxnType.TRANSFER }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(20) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索备注或分类", color = AppColors.textTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (groups.isEmpty()) {
            item { EmptyHint("🧾", "这个月没有匹配的流水") }
        }

        items(items = groups, key = { it.dayStart }) { group ->
            Column(modifier = Modifier.fillMaxWidth()) {
                DayHeader(dayStart = group.dayStart, expense = group.expense, income = group.income)
                group.txns.forEach { txn ->
                    TxnRow(
                        data = data,
                        txn = txn,
                        showLedger = data.settings.scopeAll,
                        onClick = { onEdit(txn) }
                    )
                }
                Spacer(Modifier.padding(bottom = 2.dp))
            }
        }

        if (groups.isNotEmpty()) {
            item {
                Text(
                    text = "共 ${stat.count} 笔流水 · 点击任意记录可编辑或删除",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }
        }
    }
}
