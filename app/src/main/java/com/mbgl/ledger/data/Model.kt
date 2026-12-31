package com.mbgl.ledger.data

import java.util.UUID

/** 交易类型。 */
enum class TxnType(val label: String) {
    EXPENSE("支出"),
    INCOME("收入"),
    TRANSFER("转账")
}

/** 账本。 */
data class Ledger(
    val id: String,
    val name: String,
    val emoji: String,
    val color: Int,
    val remark: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** 资金账户（现金 / 微信 / 支付宝 / 银行卡 …）。 */
data class Account(
    val id: String,
    val name: String,
    val emoji: String,
    val initialBalance: Long = 0L,
    val includeInTotal: Boolean = true
)

/** 分类（收入、支出各一套）。 */
data class Category(
    val id: String,
    val name: String,
    val emoji: String,
    val type: TxnType,
    val color: Int,
    val sort: Int = 0
)

/** 一笔流水。金额统一以「分」为单位存储，避免浮点误差。 */
data class Txn(
    val id: String,
    val ledgerId: String,
    val type: TxnType,
    val amount: Long,
    val categoryId: String,
    val accountId: String,
    val toAccountId: String = "",
    val timeMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val tags: List<String> = emptyList()
)

/** 月度预算，ledgerId 为空表示「全部账本」共用一份预算。 */
data class Budget(
    val ledgerId: String,
    val month: String,
    val total: Long = 0L,
    val limits: Map<String, Long> = emptyMap()
)

/** 会员状态：离线卡密兑换后写入本地。 */
data class Vip(
    val plan: String = "",
    val expireAt: Long = 0L,
    val activated: List<String> = emptyList()
) {
    fun active(now: Long = System.currentTimeMillis()): Boolean = expireAt > now

    /** 永久卡（到期时间为 Long.MAX_VALUE）。 */
    fun isForever(): Boolean = plan == "F" && active()

    fun planTitle(): String = when (plan) {
        "M" -> "月卡"
        "F" -> "永久卡"
        else -> "免费版"
    }

    /** 到期文案：永久卡直接显示永久有效。 */
    fun expireLabel(): String = if (isForever()) "永久有效" else D.fullTime(expireAt)
}

/** 个性化与全局设置。 */
data class Settings(
    val themeIndex: Int = 0,
    val darkMode: Int = 0,          // 0 跟随系统 / 1 浅色 / 2 深色
    val currentLedgerId: String = "",
    val scopeAll: Boolean = false,  // 首页与统计是否总括多账本
    val showBudget: Boolean = true,
    val showTrend: Boolean = true,
    val showQuickAdd: Boolean = true,
    val decimals: Int = 2,
    val weekStartMonday: Boolean = true,
    val lastBackupAt: Long = 0L
)

/** 全部本地数据。 */
data class AppData(
    val ledgers: List<Ledger> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val txns: List<Txn> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val vip: Vip = Vip(),
    val settings: Settings = Settings()
)

fun uid(prefix: String): String = prefix + "_" + UUID.randomUUID().toString().replace("-", "").take(10)

/** 分类色板，也用于新账本随机取色。 */
val PALETTE: List<Int> = listOf(
    0xFFF26D4D.toInt(), 0xFFF5A623.toInt(), 0xFF12B886.toInt(), 0xFF3B82F6.toInt(),
    0xFF8B5CF6.toInt(), 0xFFEC4899.toInt(), 0xFF14B8A6.toInt(), 0xFF64748B.toInt(),
    0xFFEF4444.toInt(), 0xFF0EA5E9.toInt(), 0xFF84CC16.toInt(), 0xFFA855F7.toInt()
)

/** 首次启动的默认数据：1 个账本、常用分类、4 个账户。 */
object Defaults {

    const val LEDGER_ID = "lg_default"

    fun create(): AppData {
        val ledger = Ledger(
            id = LEDGER_ID,
            name = "日常账本",
            emoji = "🏠",
            color = PALETTE[2],
            remark = "吃穿住行，日常收支"
        )

        val expense = listOf(
            Triple("餐饮", "🍚", PALETTE[0]),
            Triple("买菜", "🥬", PALETTE[10]),
            Triple("交通", "🚌", PALETTE[3]),
            Triple("购物", "🛍️", PALETTE[5]),
            Triple("居住", "🏠", PALETTE[1]),
            Triple("水电", "💡", PALETTE[9]),
            Triple("通讯", "📱", PALETTE[7]),
            Triple("娱乐", "🎮", PALETTE[4]),
            Triple("医疗", "💊", PALETTE[8]),
            Triple("学习", "📚", PALETTE[6]),
            Triple("人情", "🎁", PALETTE[11]),
            Triple("其他", "📦", PALETTE[7])
        )
        val income = listOf(
            Triple("工资", "💰", PALETTE[2]),
            Triple("奖金", "🎉", PALETTE[1]),
            Triple("理财", "📈", PALETTE[3]),
            Triple("兼职", "💼", PALETTE[6]),
            Triple("红包", "🧧", PALETTE[8]),
            Triple("其他", "🪙", PALETTE[7])
        )

        val categories = ArrayList<Category>()
        expense.forEachIndexed { index, item ->
            categories.add(
                Category(
                    id = "c_e_$index",
                    name = item.first,
                    emoji = item.second,
                    type = TxnType.EXPENSE,
                    color = item.third,
                    sort = index
                )
            )
        }
        income.forEachIndexed { index, item ->
            categories.add(
                Category(
                    id = "c_i_$index",
                    name = item.first,
                    emoji = item.second,
                    type = TxnType.INCOME,
                    color = item.third,
                    sort = index
                )
            )
        }

        val accounts = listOf(
            Account("a_cash", "现金", "💵", 0L),
            Account("a_wechat", "微信", "💬", 0L),
            Account("a_alipay", "支付宝", "🅰️", 0L),
            Account("a_bank", "银行卡", "💳", 0L)
        )

        return AppData(
            ledgers = listOf(ledger),
            accounts = accounts,
            categories = categories,
            settings = Settings(currentLedgerId = LEDGER_ID)
        )
    }
}
