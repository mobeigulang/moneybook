package com.mbgl.ledger.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Account
import com.mbgl.ledger.data.Calc
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Store

/** 账户管理：现金、微信、支付宝、银行卡等，实时余额。 */
@Composable
fun AccountsScreen(onBack: () -> Unit) {
    val store = Store.of()
    val data = store.data
    var editing by remember { mutableStateOf<Account?>(null) }
    var adding by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TopBar(title = "账户管理", onBack = onBack, subtitle = "余额随流水自动计算")
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("总资产", style = MaterialTheme.typography.bodySmall, color = AppColors.textTertiary)
                        Text(
                            text = "¥ " + Money.format(Calc.totalAssets(data), data.settings.decimals),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Text(
                        text = "${data.accounts.size} 个账户",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.textTertiary
                    )
                }
            }
        }

        items(items = data.accounts, key = { it.id }) { account ->
            val balance = Calc.accountBalance(data, account.id)
            AppCard(padding = 12.dp, onClick = { editing = account }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.cardAlt),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(account.emoji, fontSize = 17.sp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(account.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (account.includeInTotal) "计入总资产" else "不计入总资产",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    Text(
                        text = Money.format(balance, data.settings.decimals),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (balance >= 0) MaterialTheme.colorScheme.onSurface else AppColors.expense
                    )
                }
            }
        }

        item {
            PrimaryButton(
                text = "＋ 新增账户",
                modifier = Modifier.fillMaxWidth(),
                onClick = { adding = true }
            )
        }

        item {
            AppCard(color = AppColors.cardAlt) {
                Text(
                    text = "账户余额 = 初始余额 + 收入 − 支出 + 转入 − 转出，" +
                        "转账不会影响总资产，只改变账户之间的分布。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textSecondary
                )
            }
        }
    }

    if (adding || editing != null) {
        AccountEditDialog(
            initial = editing,
            onDismiss = {
                adding = false
                editing = null
            },
            onSave = { name, emoji, initial, included ->
                val target = editing
                if (target == null) {
                    store.addAccount(name, emoji, initial)
                } else {
                    store.updateAccount(
                        target.copy(
                            name = name,
                            emoji = emoji,
                            initialBalance = initial,
                            includeInTotal = included
                        )
                    )
                }
                adding = false
                editing = null
            },
            onDelete = editing?.let { target ->
                {
                    store.deleteAccount(target.id)
                    editing = null
                    adding = false
                }
            }
        )
    }
}

@Composable
private fun AccountEditDialog(
    initial: Account?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, initial: Long, included: Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var emoji by remember(initial?.id) { mutableStateOf(initial?.emoji ?: "💳") }
    var initialText by remember(initial?.id) {
        mutableStateOf(initial?.let { Money.toInput(it.initialBalance) } ?: "0.00")
    }
    var included by remember(initial?.id) { mutableStateOf(initial?.includeInTotal ?: true) }

    val emojiPresets = listOf("💵", "💬", "🅰️", "💳", "🏦", "📱", "🪙", "🎫")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增账户" else "编辑账户") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(10) },
                    label = { Text("账户名称") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = initialText,
                    onValueChange = {
                        initialText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10)
                    },
                    label = { Text("初始余额") },
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojiPresets.forEach { item ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (emoji == item) MaterialTheme.colorScheme.primaryContainer
                                    else AppColors.cardAlt
                                )
                                .clickable { emoji = item },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item, fontSize = 15.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "计入总资产",
                    desc = "信用卡等负债账户可关闭",
                    checked = included,
                    onChange = { included = it }
                )
                if (onDelete != null) {
                    Text(
                        text = "删除账户（相关流水会一并删除）",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.expense,
                        modifier = Modifier.clickable { onDelete() }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(name.trim(), emoji, Money.parse(initialText), included)
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
