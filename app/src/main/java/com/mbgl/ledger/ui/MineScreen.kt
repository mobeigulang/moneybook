package com.mbgl.ledger.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Store

/** 我的：会员、个性化、数据管理、导入导出。 */
@Composable
fun MineScreen(
    onOpenLedgers: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenAdvanced: () -> Unit
) {
    val store = Store.of()
    val data = store.data
    val settings = data.settings
    val context = LocalContext.current
    val vip = store.isVip()
    val accent = MaterialTheme.colorScheme.primary

    var tip by remember { mutableStateOf("") }
    var askReset by remember { mutableStateOf(false) }

    val createJson = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(store.exportJson().toByteArray(Charsets.UTF_8))
                } ?: error("无法写入")
            }.isSuccess
            if (ok) {
                store.markBackup()
                tip = "JSON 备份已导出"
            } else {
                tip = "导出失败，请重试"
            }
        }
    }

    val createCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(store.exportCsv(data.ledgers.map { ledger -> ledger.id }).toByteArray(Charsets.UTF_8))
                } ?: error("无法写入")
            }.isSuccess
            tip = if (ok) "CSV 账单已导出" else "导出失败，请重试"
        }
    }

    val openJson = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                tip = "读取文件失败"
            } else {
                val count = runCatching { store.importJson(text, merge = true) }.getOrNull()
                tip = if (count == null) "文件格式不正确，导入失败" else "导入成功，新增 $count 笔流水"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TopBar(title = "我的", subtitle = "个性化 · 数据 · 会员") }

        item {
            AppCard(onClick = onOpenVip) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (vip) data.vip.planTitle() else "免费版",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (vip) {
                                Spacer(Modifier.size(6.dp))
                                Badge("已激活")
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (vip) {
                                if (data.vip.isForever()) "永久有效" else "有效期至 " + D.fullTime(data.vip.expireAt)
                            } else {
                                "使用卡密解锁多账本、高级分析与导入导出"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.textTertiary
                        )
                    }
                    Text(
                        text = if (vip) "会员中心 ›" else "去开通 ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
            }
        }

        item {
            AppCard {
                Text("个性化", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Text("主题色", style = MaterialTheme.typography.labelMedium, color = AppColors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENTS.forEachIndexed { index, palette ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(palette.primary))
                                .border(
                                    width = if (settings.themeIndex == index) 3.dp else 0.dp,
                                    color = if (settings.themeIndex == index) MaterialTheme.colorScheme.onSurface
                                    else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (vip || index == 0) {
                                        store.updateSettings { it.copy(themeIndex = index) }
                                    } else {
                                        onOpenVip()
                                    }
                                }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("显示模式", style = MaterialTheme.typography.labelMedium, color = AppColors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("跟随系统", "浅色", "深色").forEachIndexed { index, label ->
                        Pill(label, settings.darkMode == index) {
                            store.updateSettings { it.copy(darkMode = index) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("金额小数位", style = MaterialTheme.typography.labelMedium, color = AppColors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 0).forEach { value ->
                        Pill(if (value == 2) "保留两位" else "取整显示", settings.decimals == value) {
                            store.updateSettings { it.copy(decimals = value) }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                HairLine()
                ToggleRow(
                    title = "首页显示月预算",
                    desc = "关闭后首页更清爽",
                    checked = settings.showBudget,
                    onChange = { value -> store.updateSettings { it.copy(showBudget = value) } }
                )
                ToggleRow(
                    title = "首页显示趋势图",
                    desc = "近 6 个月收支对比",
                    checked = settings.showTrend,
                    onChange = { value -> store.updateSettings { it.copy(showTrend = value) } }
                )
                ToggleRow(
                    title = "首页显示快捷入口",
                    desc = "记支出 / 记收入 / 统计 / 会员",
                    checked = settings.showQuickAdd,
                    onChange = { value -> store.updateSettings { it.copy(showQuickAdd = value) } }
                )
            }
        }

        item {
            AppCard(padding = 6.dp) {
                MenuRow("📚", "账本管理", "多账本与账本互通") { onOpenLedgers() }
                MenuRow("🏷️", "分类管理", "自定义图标与颜色") { onOpenCategories() }
                MenuRow("💳", "账户管理", "余额自动计算") { onOpenAccounts() }
                MenuRow("🎯", "月预算", "总额与分类预算") { onOpenBudget() }
                MenuRow("🔍", "高级分析", if (vip) "深度数据洞察" else "会员功能") {
                    if (vip) onOpenAdvanced() else onOpenVip()
                }
            }
        }

        item {
            AppCard(padding = 6.dp) {
                MenuRow("📤", "导出 JSON 备份", "完整数据，可再导入", trailing = if (vip) "导出" else "会员") {
                    if (vip) createJson.launch("moneybook-backup-" + D.currentMonth() + ".json") else onOpenVip()
                }
                MenuRow("📊", "导出 CSV 账单", "Excel / Numbers 可直接打开", trailing = if (vip) "导出" else "会员") {
                    if (vip) createCsv.launch("moneybook-" + D.currentMonth() + ".csv") else onOpenVip()
                }
                MenuRow("📥", "导入 JSON 备份", "按 id 合并，不覆盖现有数据", trailing = if (vip) "导入" else "会员") {
                    if (vip) openJson.launch(arrayOf("application/json", "text/plain", "*/*")) else onOpenVip()
                }
            }
        }

        item {
            AppCard(padding = 6.dp) {
                MenuRow("🧹", "清空所有数据", "恢复到初始账本") { askReset = true }
                MenuRow("ℹ️", "关于账本管家", "版本 1.0.0 · 数据仅存本机") { tip = "所有数据保存在应用私有目录，不联网、不上传。" }
            }
        }

        item {
            Text(
                text = "最近备份：" + if (settings.lastBackupAt > 0L) D.fullTime(settings.lastBackupAt) else "尚未备份",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.textTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }

    if (tip.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { tip = "" },
            title = { Text("提示") },
            text = { Text(tip) },
            confirmButton = { TextButton(onClick = { tip = "" }) { Text("好") } }
        )
    }

    if (askReset) {
        AlertDialog(
            onDismissRequest = { askReset = false },
            title = { Text("清空所有数据") },
            text = { Text("将删除全部账本、流水、预算与会员状态，且无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    store.resetAll()
                    askReset = false
                    tip = "已恢复到初始状态"
                }) { Text("确认清空", color = AppColors.expense) }
            },
            dismissButton = { TextButton(onClick = { askReset = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun MenuRow(
    emoji: String,
    title: String,
    subtitle: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.textTertiary
            )
        }
        Text(
            text = trailing ?: "›",
            style = MaterialTheme.typography.labelLarge,
            color = if (trailing == null) AppColors.textTertiary else MaterialTheme.colorScheme.primary
        )
    }
}
