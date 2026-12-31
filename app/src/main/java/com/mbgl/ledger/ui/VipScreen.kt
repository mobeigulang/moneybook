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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.cardkey.CardKey
import com.mbgl.cardkey.CardPlan
import com.mbgl.ledger.data.D
import com.mbgl.ledger.data.Store

/** 会员中心：套餐展示 + 卡密兑换。 */
@Composable
fun VipScreen(onBack: () -> Unit) {
    val store = Store.of()
    val data = store.data
    val vip = data.vip
    val active = store.isVip()
    val accent = MaterialTheme.colorScheme.primary

    var keyInput by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var messageIsError by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TopBar(title = "会员中心", onBack = onBack, subtitle = "一次付费，账本能力全解锁") }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(lerp(accent, Color.Black, 0.05f), lerp(accent, Color.Black, 0.45f))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = if (active) "会员已激活" else "当前为免费版",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (active) vip.planTitle() else "解锁全部高级功能",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (active) {
                            if (vip.isForever()) "永久有效，无需续费" else "有效期至 " + D.fullTime(vip.expireAt)
                        } else {
                            "多账本 · 高级分析 · 导入导出 · 个性主题"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CardPlan.entries.forEach { plan ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AppColors.card)
                            .border(
                                width = if (plan == CardPlan.FOREVER) 1.5.dp else 0.dp,
                                color = if (plan == CardPlan.FOREVER) accent else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                message = "请购买${plan.title}后输入卡密兑换"
                                messageIsError = false
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = AppColors.textSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "¥${plan.priceYuan}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (plan.forever) "一次买断" else "${plan.days} 天",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.textTertiary
                            )
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Text("兑换卡密", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "输入商户端生成的卡密，离线校验后立即生效",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = {
                        keyInput = CardKey.pretty(it).take(19)
                        message = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("MBGL-Y-XXXX-XXXX-XXXX", color = AppColors.textTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = "立即兑换",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = keyInput.isNotBlank(),
                    onClick = {
                        when (val result = store.activateCard(keyInput)) {
                            is Store.ActivateResult.Success -> {
                                messageIsError = false
                                message = if (result.expireAt == Long.MAX_VALUE) {
                                    "兑换成功：${result.plan.title}，已永久解锁全部功能"
                                } else {
                                    "兑换成功：${result.plan.title}，有效期至 " + D.fullTime(result.expireAt)
                                }
                                keyInput = ""
                            }
                            Store.ActivateResult.Invalid -> {
                                messageIsError = true
                                message = "卡密无效，请检查是否输入完整（共 16 位）"
                            }
                            Store.ActivateResult.AlreadyUsed -> {
                                messageIsError = true
                                message = "该卡密已在本机使用过"
                            }
                        }
                    }
                )
                if (message.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (messageIsError) MaterialTheme.colorScheme.error else AppColors.income
                    )
                }
            }
        }

        item {
            AppCard {
                Text("会员权益", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                listOf(
                    "♾️" to "无限账本：生活、生意、旅行各建一本",
                    "📈" to "高级分析：环比同比、消费画像、账户净值",
                    "📤" to "导入导出：JSON 备份与 CSV 表格导出",
                    "🎨" to "个性主题：6 套主题色 + 深色模式",
                    "🔄" to "账本互通：跨账本迁移与复制流水"
                ).forEach { (emoji, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emoji, fontSize = 15.sp)
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "说明：月卡有效期可叠加，永久卡一次买断不再过期；免费版可创建 1 个账本，" +
                    "记账笔数不限。卡密为一机一码的本地授权，换设备需重新兑换。",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.textTertiary,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
