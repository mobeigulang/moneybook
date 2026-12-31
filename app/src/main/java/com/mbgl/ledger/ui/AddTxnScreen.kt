package com.mbgl.ledger.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Category
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.Txn
import com.mbgl.ledger.data.TxnType
import com.mbgl.ledger.data.uid
import java.util.Calendar

/**
 * 记一笔 / 编辑流水。
 * 支持支出、收入、账户间转账，自定义数字键盘，日期备注与账本归属。
 */
@Composable
fun AddTxnScreen(
    existing: Txn?,
    defaultType: TxnType,
    onClose: () -> Unit
) {
    val store = Store.of()
    val data = store.data
    val context = LocalContext.current

    var type by remember { mutableStateOf(existing?.type ?: defaultType) }
    var amountText by remember { mutableStateOf(existing?.let { Money.toInput(it.amount) } ?: "") }
    var categoryId by remember {
        mutableStateOf(
            existing?.categoryId
                ?: data.categories.firstOrNull { it.type == (existing?.type ?: defaultType) }?.id
                ?: ""
        )
    }
    var accountId by remember {
        mutableStateOf(existing?.accountId ?: data.accounts.firstOrNull()?.id ?: "")
    }
    var toAccountId by remember {
        mutableStateOf(existing?.toAccountId ?: data.accounts.getOrNull(1)?.id ?: "")
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var timeMillis by remember { mutableStateOf(existing?.timeMillis ?: System.currentTimeMillis()) }
    var ledgerId by remember { mutableStateOf(existing?.ledgerId ?: store.currentLedger().id) }
    var error by remember { mutableStateOf("") }
    var askDelete by remember { mutableStateOf(false) }

    val amount = Money.parse(amountText)
    val accent = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = if (existing == null) "记一笔" else "编辑流水",
            onBack = onClose,
            actions = {
                if (existing != null) {
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .clickable { askDelete = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            listOf(TxnType.EXPENSE, TxnType.INCOME, TxnType.TRANSFER).forEach { item ->
                val selected = type == item
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent else AppColors.cardAlt)
                        .clickable {
                            type = item
                            error = ""
                            if (item != TxnType.TRANSFER) {
                                val list = data.categories.filter { it.type == item }
                                if (list.none { it.id == categoryId }) categoryId = list.firstOrNull()?.id ?: ""
                            }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else AppColors.textSecondary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // 金额展示
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (amountText.isEmpty()) "0.00" else amountText,
                    fontSize = 40.sp,
                    color = if (amountText.isEmpty()) AppColors.textTertiary else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = D.fullTime(timeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary
                )
            }

            if (type != TxnType.TRANSFER) {
                SectionTitle("分类")
                val list = data.categories.filter { it.type == type }.sortedBy { it.sort }
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    list.chunked(5).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { category ->
                                CategoryCell(
                                    category = category,
                                    selected = category.id == categoryId,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        categoryId = category.id
                                        error = ""
                                    }
                                )
                            }
                            repeat(5 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            if (type == TxnType.TRANSFER) {
                SectionTitle("转出账户")
                AccountChips(
                    selected = accountId,
                    currentData = data,
                    onSelect = { accountId = it }
                )
                SectionTitle("转入账户")
                AccountChips(
                    selected = toAccountId,
                    currentData = data,
                    onSelect = { toAccountId = it }
                )
            } else {
                SectionTitle("账户")
                AccountChips(
                    selected = accountId,
                    currentData = data,
                    onSelect = { accountId = it }
                )
            }

            SectionTitle("账本")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                data.ledgers.forEach { ledger ->
                    Pill(
                        text = "${ledger.emoji} ${ledger.name}",
                        selected = ledger.id == ledgerId,
                        onClick = { ledgerId = ledger.id }
                    )
                }
            }

            SectionTitle("更多")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GhostButton(
                    text = "📅 " + D.dayTitle(timeMillis),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = timeMillis
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val picked = Calendar.getInstance()
                                picked.timeInMillis = timeMillis
                                picked.set(Calendar.YEAR, year)
                                picked.set(Calendar.MONTH, month)
                                picked.set(Calendar.DAY_OF_MONTH, day)
                                timeMillis = picked.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                )
                GhostButton(
                    text = "🕒 " + D.timeShort(timeMillis),
                    modifier = Modifier.width(110.dp),
                    onClick = {
                        val now = Calendar.getInstance()
                        now.timeInMillis = timeMillis
                        now.set(Calendar.HOUR_OF_DAY, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                        now.set(Calendar.MINUTE, Calendar.getInstance().get(Calendar.MINUTE))
                        timeMillis = now.timeInMillis
                    }
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(60) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                placeholder = { Text("备注（可选）", color = AppColors.textTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (error.isNotEmpty()) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        NumberPad(
            onInput = { key -> amountText = appendAmount(amountText, key) },
            onDelete = { amountText = amountText.dropLast(1) },
            onDone = {
                when {
                    amount <= 0L -> error = "请输入有效金额"
                    type != TxnType.TRANSFER && categoryId.isEmpty() -> error = "请选择一个分类"
                    accountId.isEmpty() -> error = "请选择一个账户"
                    type == TxnType.TRANSFER && toAccountId == accountId -> error = "转出与转入账户不能相同"
                    else -> {
                        val txn = Txn(
                            id = existing?.id ?: uid("tx"),
                            ledgerId = ledgerId,
                            type = type,
                            amount = amount,
                            categoryId = if (type == TxnType.TRANSFER) "" else categoryId,
                            accountId = accountId,
                            toAccountId = if (type == TxnType.TRANSFER) toAccountId else "",
                            timeMillis = timeMillis,
                            note = note
                        )
                        if (existing == null) store.addTxn(txn) else store.updateTxn(txn)
                        onClose()
                    }
                }
            },
            doneLabel = if (existing == null) "保存" else "保存修改",
            accent = accent
        )
    }

    if (askDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("删除这笔流水") },
            text = { Text("删除后无法恢复，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteTxn(existing.id)
                    askDelete = false
                    onClose()
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { askDelete = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CategoryCell(
    category: Category,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.10f) else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) accent else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = category.emoji, fontSize = 20.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else AppColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountChips(
    selected: String,
    currentData: com.mbgl.ledger.data.AppData,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        currentData.accounts.forEach { account ->
            Pill(
                text = "${account.emoji} ${account.name}",
                selected = account.id == selected,
                onClick = { onSelect(account.id) }
            )
        }
    }
}

/** 数字键盘，避免系统键盘遮挡金额区。 */
@Composable
fun NumberPad(
    onInput: (String) -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
    doneLabel: String = "保存",
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "⌫")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.card)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        keys.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(3.dp)
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.cardAlt)
                            .clickable {
                                if (key == "⌫") onDelete() else onInput(key)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accent)
                .clickable { onDone() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = doneLabel,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun appendAmount(current: String, key: String): String {
    if (key == ".") {
        if (current.contains(".")) return current
        return if (current.isEmpty()) "0." else "$current."
    }
    if (current.contains(".") && current.substringAfter(".").length >= 2) return current
    if (current.replace(".", "").length >= 8) return current
    if (current == "0") return key
    return current + key
}
