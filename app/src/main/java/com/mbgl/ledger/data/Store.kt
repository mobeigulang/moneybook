package com.mbgl.ledger.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mbgl.cardkey.CardKey
import com.mbgl.cardkey.CardPlan
import java.io.File

/**
 * 全局数据仓库：单例 + Compose 可观察状态，写入即落盘。
 * 所有修改都通过不可变数据拷贝完成，方便 Compose 精准重组。
 */
class Store private constructor(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    var data: AppData by mutableStateOf(load())
        private set

    // ---------------- 基础读写 ----------------

    private fun load(): AppData {
        if (!file.exists()) {
            val initial = Defaults.create()
            runCatching { file.writeText(Json.encode(initial)) }
            return initial
        }
        return try {
            Json.decode(file.readText())
        } catch (e: Exception) {
            Defaults.create()
        }
    }

    fun persist() {
        runCatching { file.writeText(Json.encode(data)) }
    }

    fun edit(block: (AppData) -> AppData) {
        data = block(data)
        persist()
    }

    // ---------------- 账本 ----------------

    fun currentLedger(): Ledger =
        data.ledgers.firstOrNull { it.id == data.settings.currentLedgerId }
            ?: data.ledgers.firstOrNull()
            ?: Ledger(Defaults.LEDGER_ID, "日常账本", "🏠", PALETTE[2])

    /** 当前查看范围包含的账本 id：总括模式为全部。 */
    fun scopeLedgerIds(): List<String> =
        if (data.settings.scopeAll) data.ledgers.map { it.id }
        else listOf(currentLedger().id)

    fun switchLedger(id: String) = edit {
        it.copy(settings = it.settings.copy(currentLedgerId = id, scopeAll = false))
    }

    fun toggleScopeAll() = edit {
        it.copy(settings = it.settings.copy(scopeAll = !it.settings.scopeAll))
    }

    fun addLedger(name: String, emoji: String, color: Int, remark: String = ""): Ledger {
        val ledger = Ledger(uid("lg"), name, emoji, color, remark)
        edit { it.copy(ledgers = it.ledgers + ledger) }
        return ledger
    }

    fun updateLedger(ledger: Ledger) = edit { d ->
        d.copy(ledgers = d.ledgers.map { if (it.id == ledger.id) ledger else it })
    }

    /** 删除账本；moveTo 不为空时把该账本的流水迁移过去。 */
    fun deleteLedger(id: String, moveTo: String?) = edit { d ->
        if (d.ledgers.size <= 1) return@edit d
        val txns = d.txns
            .filterNot { it.ledgerId == id }
            .plus(
                if (moveTo.isNullOrEmpty()) emptyList()
                else d.txns.filter { it.ledgerId == id }.map { it.copy(ledgerId = moveTo) }
            )
        val ledgers = d.ledgers.filterNot { it.id == id }
        val nextId = if (d.settings.currentLedgerId == id) ledgers.first().id else d.settings.currentLedgerId
        d.copy(
            ledgers = ledgers,
            txns = txns,
            budgets = d.budgets.filterNot { it.ledgerId == id },
            settings = d.settings.copy(currentLedgerId = nextId)
        )
    }

    // ---------------- 流水 ----------------

    fun addTxn(txn: Txn) = edit { it.copy(txns = it.txns + txn) }

    fun updateTxn(txn: Txn) = edit { d ->
        d.copy(txns = d.txns.map { if (it.id == txn.id) txn else it })
    }

    fun deleteTxn(id: String) = edit { d -> d.copy(txns = d.txns.filterNot { it.id == id }) }

    fun deleteTxns(ids: Collection<String>) = edit { d ->
        val set = ids.toSet()
        d.copy(txns = d.txns.filterNot { it.id in set })
    }

    /** 账本数据互通：跨账本复制或移动流水。 */
    fun remapTxns(ids: Collection<String>, targetLedgerId: String, move: Boolean) = edit { d ->
        val set = ids.toSet()
        if (move) {
            d.copy(txns = d.txns.map { if (it.id in set) it.copy(ledgerId = targetLedgerId) else it })
        } else {
            val copies = d.txns.filter { it.id in set }
                .map { it.copy(id = uid("tx"), ledgerId = targetLedgerId) }
            d.copy(txns = d.txns + copies)
        }
    }

    // ---------------- 分类 ----------------

    fun addCategory(name: String, emoji: String, type: TxnType, color: Int): Category {
        val item = Category(uid("c"), name, emoji, type, color, data.categories.size)
        edit { it.copy(categories = it.categories + item) }
        return item
    }

    fun updateCategory(category: Category) = edit { d ->
        d.copy(categories = d.categories.map { if (it.id == category.id) category else it })
    }

    fun deleteCategory(id: String, moveToId: String?) = edit { d ->
        val categories = d.categories.filterNot { it.id == id }
        val txns = d.txns.map { txn ->
            if (txn.categoryId == id) txn.copy(categoryId = moveToId ?: "") else txn
        }
        d.copy(categories = categories, txns = txns)
    }

    // ---------------- 账户 ----------------

    fun addAccount(name: String, emoji: String, initial: Long): Account {
        val item = Account(uid("a"), name, emoji, initial)
        edit { it.copy(accounts = it.accounts + item) }
        return item
    }

    fun updateAccount(account: Account) = edit { d ->
        d.copy(accounts = d.accounts.map { if (it.id == account.id) account else it })
    }

    fun deleteAccount(id: String) = edit { d ->
        d.copy(
            accounts = d.accounts.filterNot { it.id == id },
            txns = d.txns.filterNot { it.accountId == id || it.toAccountId == id }
        )
    }

    // ---------------- 预算 ----------------

    fun budgetOf(month: String, ledgerId: String): Budget =
        data.budgets.firstOrNull { it.month == month && it.ledgerId == ledgerId } ?: Budget(ledgerId, month)

    fun setBudget(month: String, ledgerId: String, total: Long, limits: Map<String, Long>) = edit { d ->
        val item = Budget(ledgerId, month, total, limits)
        val exists = d.budgets.any { it.month == month && it.ledgerId == ledgerId }
        d.copy(
            budgets = if (exists) {
                d.budgets.map { if (it.month == month && it.ledgerId == ledgerId) item else it }
            } else {
                d.budgets + item
            }
        )
    }

    // ---------------- 会员 / 卡密 ----------------

    fun isVip(now: Long = System.currentTimeMillis()): Boolean = data.vip.active(now)

    /** 兑换卡密：离线校验 + 本机去重 + 时长累加（永久卡直接置为永久）。 */
    fun activateCard(raw: String): ActivateResult {
        val plan = CardKey.verify(raw) ?: return ActivateResult.Invalid
        val fingerprint = CardKey.fingerprint(raw)
        if (data.vip.activated.contains(fingerprint)) return ActivateResult.AlreadyUsed

        val now = System.currentTimeMillis()
        val alreadyForever = data.vip.plan == CardPlan.FOREVER.code.toString() && data.vip.active(now)
        val base = if (data.vip.expireAt > now) data.vip.expireAt else now
        val expire = when {
            alreadyForever || plan.forever -> Long.MAX_VALUE
            else -> base + plan.days * DAY_MILLIS
        }
        val nextPlan = if (alreadyForever) CardPlan.FOREVER.code.toString() else plan.code.toString()
        edit { d ->
            d.copy(
                vip = Vip(
                    plan = nextPlan,
                    expireAt = expire,
                    activated = d.vip.activated + fingerprint
                )
            )
        }
        return ActivateResult.Success(plan, expire)
    }

    sealed class ActivateResult {
        data class Success(val plan: CardPlan, val expireAt: Long) : ActivateResult()
        object Invalid : ActivateResult()
        object AlreadyUsed : ActivateResult()
    }

    /** 免费版只能建 1 个账本。 */
    fun canCreateLedger(): Boolean = isVip() || data.ledgers.size < 1

    // ---------------- 设置 ----------------

    fun updateSettings(block: (Settings) -> Settings) = edit { d ->
        d.copy(settings = block(d.settings))
    }

    fun markBackup() = updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) }

    // ---------------- 导入 / 导出 ----------------

    fun exportJson(): String = Json.encode(data)

    fun exportCsv(ledgerIds: List<String>): String {
        val ledgers = data.ledgers.associateBy { it.id }
        val categories = data.categories.associateBy { it.id }
        val accounts = data.accounts.associateBy { it.id }
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("日期,类型,金额,分类,账户,备注,账本\n")
        data.txns
            .filter { ledgerIds.isEmpty() || it.ledgerId in ledgerIds }
            .sortedBy { it.timeMillis }
            .forEach { txn ->
                val row = listOf(
                    D.fullTime(txn.timeMillis),
                    txn.type.label,
                    Money.format(txn.amount, 2),
                    categories[txn.categoryId]?.name ?: "",
                    accounts[txn.accountId]?.name ?: "",
                    txn.note,
                    ledgers[txn.ledgerId]?.name ?: ""
                )
                sb.append(row.joinToString(",") { escapeCsv(it) }).append("\n")
            }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needQuote) "\"$escaped\"" else escaped
    }

    /** 导入备份；merge=true 时按 id 合并，false 时整体覆盖。返回导入的流水条数。 */
    fun importJson(text: String, merge: Boolean): Int {
        val incoming = Json.decode(text)
        return if (!merge) {
            val count = incoming.txns.size
            data = incoming
            persist()
            count
        } else {
            val existingTxnIds = data.txns.map { it.id }.toSet()
            val existingLedgerIds = data.ledgers.map { it.id }.toSet()
            val existingAccountIds = data.accounts.map { it.id }.toSet()
            val existingCategoryIds = data.categories.map { it.id }.toSet()
            val merged = data.copy(
                ledgers = data.ledgers + incoming.ledgers.filterNot { it.id in existingLedgerIds },
                accounts = data.accounts + incoming.accounts.filterNot { it.id in existingAccountIds },
                categories = data.categories + incoming.categories.filterNot { it.id in existingCategoryIds },
                txns = data.txns + incoming.txns.filterNot { it.id in existingTxnIds },
                budgets = data.budgets + incoming.budgets.filterNot { b ->
                    data.budgets.any { it.month == b.month && it.ledgerId == b.ledgerId }
                }
            )
            data = merged
            persist()
            incoming.txns.count { it.id !in existingTxnIds }
        }
    }

    fun resetAll() {
        data = Defaults.create()
        persist()
    }

    companion object {
        private const val FILE_NAME = "moneybook.json"
        private const val DAY_MILLIS = 86_400_000L

        @Volatile
        private var instance: Store? = null

        fun init(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(context).also { instance = it }
        }

        fun of(): Store = instance ?: error("Store 尚未初始化")
    }
}
