package com.mbgl.ledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Ledger
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.PALETTE
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.TxnType

/** 多账本管理：切换、汇总、迁移流水、增删改。 */
@Composable
fun LedgersScreen(onBack: () -> Unit, onOpenVip: () -> Unit) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    val month = D.currentMonth()
    val allIds = data.ledgers.map { it.id }

    var selected by remember { mutableStateOf<Ledger?>(null) }
    var editing by remember { mutableStateOf<Ledger?>(null) }
    var creating by remember { mutableStateOf(false) }
    var migrating by remember { mutableStateOf<Ledger?>(null) }
    var deleting by remember { mutableStateOf<Ledger?>(null) }

    val totalStat = Calc.monthStat(data, month, allIds)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TopBar(
                title = "我的账本",
                onBack = onBack,
                subtitle = "共 ${data.ledgers.size} 个账本 · " + D.monthTitle(month)
            )
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("总括多账本", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (settings.scopeAll) MaterialTheme.colorScheme.primary
                                else AppColors.cardAlt
                            )
                            .clickable { store.toggleScopeAll() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (settings.scopeAll) "汇总中" else "只看单个",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.scopeAll) MaterialTheme.colorScheme.onPrimary
                            else AppColors.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("合计支出", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            Money.format(totalStat.expense, settings.decimals),
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.expense
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("合计收入", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            Money.format(totalStat.income, settings.decimals),
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.income
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("总资产", style = MaterialTheme.typography.labelSmall, color = AppColors.textTertiary)
                        Text(
                            Money.format(Calc.totalAssets(data), settings.decimals),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        items(items = data.ledgers, key = { it.id }) { ledger ->
            val stat = Calc.monthStat(data, month, listOf(ledger.id))
            val count = data.txns.count { it.ledgerId == ledger.id }
            val current = ledger.id == settings.currentLedgerId && !settings.scopeAll
            AppCard(
                padding = 14.dp,
                onClick = {
                    store.switchLedger(ledger.id)
                    selected = ledger
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(ledger.color).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ledger.emoji, fontSize = 20.sp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ledger.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (current) {
                                Spacer(Modifier.width(6.dp))
                                Badge("当前")
                            }
                        }
                        Text(
                            text = ledger.remark.ifBlank { "共 $count 笔流水" },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "支 " + Money.format(stat.expense, settings.decimals),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.expense
                        )
                        Text(
                            text = "收 " + Money.format(stat.income, settings.decimals),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.income
                        )
                    }
                }
            }
        }

        item {
            PrimaryButton(
                text = if (store.canCreateLedger()) "＋ 新建账本" else "＋ 新建账本（会员不限）",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (store.canCreateLedger()) creating = true else onOpenVip()
                }
            )
        }

        item {
            AppCard(color = AppColors.cardAlt) {
                Text("账本互通", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "在同一台设备上，账本之间可以互相迁移或复制流水；" +
                        "开启「总括多账本」后，首页、账单与统计会展示全部账本合并的结果。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textSecondary
                )
            }
        }
    }

    // 账本操作
    val action = selected
    if (action != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(action.emoji + " " + action.name) },
            text = {
                Column {
                    ActionRow("设为当前账本") {
                        store.switchLedger(action.id)
                        selected = null
                    }
                    ActionRow("编辑名称与封面") {
                        selected = null
                        editing = action
                    }
                    ActionRow("迁移 / 复制流水") {
                        selected = null
                        migrating = action
                    }
                    if (data.ledgers.size > 1) {
                        ActionRow("删除账本", danger = true) {
                            selected = null
                            deleting = action
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("关闭") } }
        )
    }

    if (creating || editing != null) {
        LedgerEditDialog(
            initial = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, emoji, color, remark ->
                val target = editing
                if (target == null) {
                    if (store.canCreateLedger()) {
                        val ledger = store.addLedger(name, emoji, color, remark)
                        store.switchLedger(ledger.id)
                    } else {
                        onOpenVip()
                    }
                } else {
                    store.updateLedger(target.copy(name = name, emoji = emoji, color = color, remark = remark))
                }
                creating = false
                editing = null
            }
        )
    }

    val migrateSource = migrating
    if (migrateSource != null) {
        val targets = data.ledgers.filter { it.id != migrateSource.id }
        val movedCount = data.txns.count { it.ledgerId == migrateSource.id }
        AlertDialog(
            onDismissRequest = { migrating = null },
            title = { Text("迁移流水") },
            text = {
                Column {
                    Text(
                        text = "「${migrateSource.name}」共有 $movedCount 笔流水，选择目标账本：",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (targets.isEmpty()) {
                        Text("请先创建另一个账本", style = MaterialTheme.typography.bodySmall)
                    }
                    targets.forEach { target ->
                        ActionRow("迁移到 ${target.emoji} ${target.name}") {
                            val ids = data.txns.filter { it.ledgerId == migrateSource.id }.map { it.id }
                            store.remapTxns(ids, target.id, move = true)
                            migrating = null
                        }
                        ActionRow("复制到 ${target.emoji} ${target.name}") {
                            val ids = data.txns.filter { it.ledgerId == migrateSource.id }.map { it.id }
                            store.remapTxns(ids, target.id, move = false)
                            migrating = null
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { migrating = null }) { Text("取消") } }
        )
    }

    val deleteTarget = deleting
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除账本") },
            text = {
                Text(
                    text = "删除「${deleteTarget.name}」会同时删除它名下的所有流水，操作不可恢复。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteLedger(deleteTarget.id, null)
                    deleting = null
                }) { Text("删除", color = AppColors.expense) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun ActionRow(text: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (danger) AppColors.expense else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 11.dp)
    )
}

@Composable
private fun LedgerEditDialog(
    initial: Ledger?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, color: Int, remark: String) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var emoji by remember(initial?.id) { mutableStateOf(initial?.emoji ?: "📒") }
    var remark by remember(initial?.id) { mutableStateOf(initial?.remark ?: "") }
    var color by remember(initial?.id) { mutableStateOf(initial?.color ?: PALETTE[2]) }

    val emojiPresets = listOf("🏠", "🍜", "✈️", "💼", "🎓", "🐱", "💳", "🎯")
    val colorPresets = PALETTE.take(6)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建账本" else "编辑账本") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(12) },
                    label = { Text("账本名称") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it.take(20) },
                    label = { Text("备注（可选）") },
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Text("封面图标", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojiPresets.forEach { item ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (emoji == item) MaterialTheme.colorScheme.primaryContainer else AppColors.cardAlt)
                                .clickable { emoji = item },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item, fontSize = 17.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("主题色", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colorPresets.forEach { item ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(item))
                                .border(
                                    width = if (color == item) 3.dp else 0.dp,
                                    color = if (color == item) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { color = item }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onSave(name.trim(), emoji, color, remark.trim())
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
