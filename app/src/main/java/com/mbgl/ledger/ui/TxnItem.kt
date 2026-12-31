package com.mbgl.ledger.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mbgl.ledger.data.AppData
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Txn
import com.mbgl.ledger.data.TxnType

/** 单条流水，列表与首页共用。 */
@Composable
fun TxnRow(
    data: AppData,
    txn: Txn,
    showLedger: Boolean = false,
    onClick: () -> Unit
) {
    val category = data.categories.firstOrNull { it.id == txn.categoryId }
    val account = data.accounts.firstOrNull { it.id == txn.accountId }
    val target = data.accounts.firstOrNull { it.id == txn.toAccountId }
    val ledger = data.ledgers.firstOrNull { it.id == txn.ledgerId }

    val title = if (txn.type == TxnType.TRANSFER) {
        "转账 · ${account?.name ?: ""} → ${target?.name ?: ""}"
    } else {
        category?.name ?: "未分类"
    }
    val emoji = if (txn.type == TxnType.TRANSFER) "🔁" else category?.emoji ?: "❓"
    val color = Color(category?.color ?: 0xFF94A3B8.toInt())

    val subtitle = buildString {
        append(D.timeShort(txn.timeMillis))
        if (account != null && txn.type != TxnType.TRANSFER) append(" · ${account.name}")
        if (showLedger && ledger != null) append(" · ${ledger.emoji}${ledger.name}")
        if (txn.note.isNotBlank()) append(" · ${txn.note}")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiBox(emoji = emoji, bg = color, size = 38.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 11.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        AmountText(cents = txn.amount, type = txn.type, fontSize = 15)
    }
}

/** 按天分组的小标题。 */
@Composable
fun DayHeader(dayStart: Long, expense: Long, income: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = D.dayTitle(dayStart),
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.textSecondary
        )
        Spacer(Modifier.weight(1f))
        if (income > 0L) {
            Text(
                text = "收 " + Money.compact(income),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.income
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = "支 " + Money.compact(expense),
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.textTertiary
        )
    }
}
