package com.mbgl.ledger.data

/** 一个月的收支汇总。 */
data class MonthStat(val expense: Long, val income: Long, val count: Int) {
    val balance: Long get() = income - expense
}

/** 某一天的收支。 */
data class DayStat(val day: Int, val expense: Long, val income: Long)

/** 分类占比切片。 */
data class Slice(
    val name: String,
    val emoji: String,
    val color: Int,
    val amount: Long
)

/** 分类预算使用情况。 */
data class CategoryUsage(val category: Category, val limit: Long, val used: Long)

/** 预算总览。 */
data class BudgetUsage(
    val budget: Budget,
    val used: Long,
    val total: Long,
    val categories: List<CategoryUsage>
) {
    val remain: Long get() = total - used
    val percent: Float get() = if (total <= 0L) 0f else (used.toFloat() / total).coerceIn(0f, 2f)
}

/** 统计计算：全部为纯函数，方便各页面复用。 */
object Calc {

    fun txnsOf(d: AppData, ledgerIds: List<String>): List<Txn> =
        d.txns.filter { it.ledgerId in ledgerIds }

    fun monthTxns(d: AppData, month: String, ledgerIds: List<String>): List<Txn> =
        txnsOf(d, ledgerIds).filter { D.monthKey(it.timeMillis) == month }

    fun stat(list: List<Txn>): MonthStat {
        var expense = 0L
        var income = 0L
        var count = 0
        list.forEach { txn ->
            when (txn.type) {
                TxnType.EXPENSE -> expense += txn.amount
                TxnType.INCOME -> income += txn.amount
                TxnType.TRANSFER -> Unit
            }
            count++
        }
        return MonthStat(expense, income, count)
    }

    fun monthStat(d: AppData, month: String, ledgerIds: List<String>): MonthStat =
        stat(monthTxns(d, month, ledgerIds))

    fun yearStat(d: AppData, year: Int, ledgerIds: List<String>): MonthStat {
        val list = txnsOf(d, ledgerIds).filter { D.yearOf(D.monthKey(it.timeMillis)) == year }
        return stat(list)
    }

    fun categoryOf(d: AppData, id: String): Category? = d.categories.firstOrNull { it.id == id }

    fun accountOf(d: AppData, id: String): Account? = d.accounts.firstOrNull { it.id == id }

    fun ledgerOf(d: AppData, id: String): Ledger? = d.ledgers.firstOrNull { it.id == id }

    fun categoryName(d: AppData, id: String): String = categoryOf(d, id)?.name ?: "未分类"

    fun slices(d: AppData, list: List<Txn>, type: TxnType): List<Slice> {
        val grouped = LinkedHashMap<String, Long>()
        list.filter { it.type == type }.forEach { txn ->
            grouped[txn.categoryId] = (grouped[txn.categoryId] ?: 0L) + txn.amount
        }
        return grouped.entries
            .map { entry ->
                val category = categoryOf(d, entry.key)
                Slice(
                    name = category?.name ?: "未分类",
                    emoji = category?.emoji ?: "❓",
                    color = category?.color ?: PALETTE[7],
                    amount = entry.value
                )
            }
            .sortedByDescending { it.amount }
    }

    fun dailyStats(d: AppData, month: String, ledgerIds: List<String>): List<DayStat> {
        val days = D.daysInMonth(month)
        val expense = LongArray(days)
        val income = LongArray(days)
        monthTxns(d, month, ledgerIds).forEach { txn ->
            val index = D.dayOfMonth(txn.timeMillis) - 1
            if (index in 0 until days) {
                when (txn.type) {
                    TxnType.EXPENSE -> expense[index] += txn.amount
                    TxnType.INCOME -> income[index] += txn.amount
                    TxnType.TRANSFER -> Unit
                }
            }
        }
        return (0 until days).map { DayStat(it + 1, expense[it], income[it]) }
    }

    /** 近 months 个月（含当月）的收支趋势。 */
    fun trend(d: AppData, ledgerIds: List<String>, months: Int): List<Pair<String, MonthStat>> {
        val current = D.currentMonth()
        val result = ArrayList<Pair<String, MonthStat>>(months)
        for (i in months - 1 downTo 0) {
            val key = D.shiftMonth(current, -i)
            result.add(key to monthStat(d, key, ledgerIds))
        }
        return result
    }

    fun weekdayStats(d: AppData, month: String, ledgerIds: List<String>): List<Long> {
        val result = LongArray(7)
        monthTxns(d, month, ledgerIds).forEach { txn ->
            if (txn.type == TxnType.EXPENSE) {
                result[D.weekdayOf(txn.timeMillis) - 1] += txn.amount
            }
        }
        return result.toList()
    }

    fun accountBalance(d: AppData, accountId: String): Long {
        val account = accountOf(d, accountId) ?: return 0L
        var balance = account.initialBalance
        d.txns.forEach { txn ->
            when (txn.type) {
                TxnType.EXPENSE -> if (txn.accountId == accountId) balance -= txn.amount
                TxnType.INCOME -> if (txn.accountId == accountId) balance += txn.amount
                TxnType.TRANSFER -> {
                    if (txn.accountId == accountId) balance -= txn.amount
                    if (txn.toAccountId == accountId) balance += txn.amount
                }
            }
        }
        return balance
    }

    fun totalAssets(d: AppData): Long =
        d.accounts.filter { it.includeInTotal }.sumOf { accountBalance(d, it.id) }

    fun budgetUsage(d: AppData, month: String, ledgerId: String, ledgerIds: List<String>): BudgetUsage {
        val budget = d.budgets.firstOrNull { it.month == month && it.ledgerId == ledgerId }
            ?: Budget(ledgerId, month)
        val list = monthTxns(d, month, ledgerIds)
        val used = list.filter { it.type == TxnType.EXPENSE }.sumOf { it.amount }
        val usage = budget.limits.map { (categoryId, limit) ->
            val category = categoryOf(d, categoryId)
            val catUsed = list
                .filter { it.type == TxnType.EXPENSE && it.categoryId == categoryId }
                .sumOf { it.amount }
            CategoryUsage(
                category = category ?: Category(categoryId, "已删除分类", "❓", TxnType.EXPENSE, PALETTE[7]),
                limit = limit,
                used = catUsed
            )
        }.sortedByDescending { it.used }
        return BudgetUsage(budget, used, budget.total, usage)
    }

    fun largestExpense(d: AppData, month: String, ledgerIds: List<String>): Txn? =
        monthTxns(d, month, ledgerIds)
            .filter { it.type == TxnType.EXPENSE }
            .maxByOrNull { it.amount }

    fun averageDaily(d: AppData, month: String, ledgerIds: List<String>): Long {
        val stat = monthStat(d, month, ledgerIds)
        val days = D.daysInMonth(month)
        return if (days == 0) 0L else stat.expense / days
    }

    /** 环比：本月 vs 上月支出。 */
    fun monthOverMonth(d: AppData, month: String, ledgerIds: List<String>): Pair<MonthStat, MonthStat> {
        val previous = D.shiftMonth(month, -1)
        return monthStat(d, month, ledgerIds) to monthStat(d, previous, ledgerIds)
    }

    /** 排序后的流水（按时间倒序）。 */
    fun sortedTxns(list: List<Txn>): List<Txn> = list.sortedByDescending { it.timeMillis }

    /** 按天分组，返回 (日期分组标题时间戳, 当日流水, 当日支出, 当日收入)。 */
    fun groupByDay(list: List<Txn>): List<DayGroup> {
        val map = LinkedHashMap<Long, MutableList<Txn>>()
        sortedTxns(list).forEach { txn ->
            val key = D.dayStart(txn.timeMillis)
            map.getOrPut(key) { ArrayList() }.add(txn)
        }
        return map.map { (key, txns) ->
            DayGroup(
                dayStart = key,
                txns = txns,
                expense = txns.filter { it.type == TxnType.EXPENSE }.sumOf { it.amount },
                income = txns.filter { it.type == TxnType.INCOME }.sumOf { it.amount }
            )
        }
    }
}

data class DayGroup(
    val dayStart: Long,
    val txns: List<Txn>,
    val expense: Long,
    val income: Long
)
