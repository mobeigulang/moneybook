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
import com.mbgl.ledger.data.Category
import com.mbgl.ledger.data.PALETTE
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.TxnType

/** 分类管理：自定义图标、名称、颜色。 */
@Composable
fun CategoriesScreen(onBack: () -> Unit) {
    val store = Store.of()
    val data = store.data
    var type by remember { mutableStateOf(TxnType.EXPENSE) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }

    val list = data.categories.filter { it.type == type }.sortedBy { it.sort }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TopBar(title = "分类管理", onBack = onBack, subtitle = "记账时的分类与图标")
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("支出分类", type == TxnType.EXPENSE) { type = TxnType.EXPENSE }
                Pill("收入分类", type == TxnType.INCOME) { type = TxnType.INCOME }
            }
        }

        items(items = list, key = { it.id }) { category ->
            val used = data.txns.count { it.categoryId == category.id }
            AppCard(padding = 12.dp, onClick = { editing = category }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBox(category.emoji, Color(category.color), 38.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(category.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "已被 $used 笔流水使用",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    Text("编辑", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            PrimaryButton(
                text = "＋ 新增" + (if (type == TxnType.EXPENSE) "支出" else "收入") + "分类",
                modifier = Modifier.fillMaxWidth(),
                onClick = { adding = true }
            )
        }
    }

    if (adding || editing != null) {
        CategoryEditDialog(
            initial = editing,
            type = type,
            onDismiss = {
                adding = false
                editing = null
            },
            onSave = { name, emoji, color ->
                val target = editing
                if (target == null) {
                    store.addCategory(name, emoji, type, color)
                } else {
                    store.updateCategory(target.copy(name = name, emoji = emoji, color = color))
                }
                adding = false
                editing = null
            },
            onDelete = editing?.let { target ->
                {
                    val fallback = data.categories
                        .firstOrNull { it.id != target.id && it.type == target.type }?.id
                    store.deleteCategory(target.id, fallback)
                    editing = null
                    adding = false
                }
            }
        )
    }
}

@Composable
private fun CategoryEditDialog(
    initial: Category?,
    type: TxnType,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, color: Int) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var emoji by remember(initial?.id) { mutableStateOf(initial?.emoji ?: "📦") }
    var color by remember(initial?.id) { mutableStateOf(initial?.color ?: PALETTE[7]) }

    val emojiPresets = listOf(
        "🍚", "🚌", "🛍️", "🏠", "🎮", "💊", "📚", "🎁",
        "💰", "📈", "🧧", "📦", "☕", "🐱", "✈️", "🏋️"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增分类" else "编辑分类") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(8) },
                    label = { Text("分类名称") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(4) },
                    label = { Text("图标（可输入任意 emoji）") },
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Text("常用图标", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojiPresets.chunked(8).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowItems.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (emoji == item) MaterialTheme.colorScheme.primaryContainer
                                            else AppColors.cardAlt
                                        )
                                        .clickable { emoji = item },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("颜色", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PALETTE.forEach { item ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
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
                if (onDelete != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "删除该分类（流水会转移到同类其他分类）",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.expense,
                        modifier = Modifier.clickable { onDelete() }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onSave(name.trim(), emoji, color)
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
