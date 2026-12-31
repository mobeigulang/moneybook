package com.mbgl.ledger.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地 JSON 序列化：整份数据写入 filesDir/moneybook.json，
 * 同时用于导出的 .json 备份文件。
 */
object Json {

    const val VERSION = 2

    // ---------------- 编码 ----------------

    fun encode(data: AppData): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("app", "MoneyBook")

        val ledgers = JSONArray()
        data.ledgers.forEach { ledgers.put(ledgerToJson(it)) }
        root.put("ledgers", ledgers)

        val accounts = JSONArray()
        data.accounts.forEach { accounts.put(accountToJson(it)) }
        root.put("accounts", accounts)

        val categories = JSONArray()
        data.categories.forEach { categories.put(categoryToJson(it)) }
        root.put("categories", categories)

        val txns = JSONArray()
        data.txns.forEach { txns.put(txnToJson(it)) }
        root.put("txns", txns)

        val budgets = JSONArray()
        data.budgets.forEach { budgets.put(budgetToJson(it)) }
        root.put("budgets", budgets)

        root.put("vip", vipToJson(data.vip))
        root.put("settings", settingsToJson(data.settings))
        return root.toString()
    }

    private fun ledgerToJson(item: Ledger) = JSONObject().apply {
        put("id", item.id)
        put("name", item.name)
        put("emoji", item.emoji)
        put("color", item.color)
        put("remark", item.remark)
        put("createdAt", item.createdAt)
    }

    private fun accountToJson(item: Account) = JSONObject().apply {
        put("id", item.id)
        put("name", item.name)
        put("emoji", item.emoji)
        put("initialBalance", item.initialBalance)
        put("includeInTotal", item.includeInTotal)
    }

    private fun categoryToJson(item: Category) = JSONObject().apply {
        put("id", item.id)
        put("name", item.name)
        put("emoji", item.emoji)
        put("type", item.type.name)
        put("color", item.color)
        put("sort", item.sort)
    }

    private fun txnToJson(item: Txn) = JSONObject().apply {
        put("id", item.id)
        put("ledgerId", item.ledgerId)
        put("type", item.type.name)
        put("amount", item.amount)
        put("categoryId", item.categoryId)
        put("accountId", item.accountId)
        put("toAccountId", item.toAccountId)
        put("time", item.timeMillis)
        put("note", item.note)
        val tags = JSONArray()
        item.tags.forEach { tags.put(it) }
        put("tags", tags)
    }

    private fun budgetToJson(item: Budget) = JSONObject().apply {
        put("ledgerId", item.ledgerId)
        put("month", item.month)
        put("total", item.total)
        val limits = JSONObject()
        item.limits.forEach { (key, value) -> limits.put(key, value) }
        put("limits", limits)
    }

    private fun vipToJson(item: Vip) = JSONObject().apply {
        put("plan", item.plan)
        put("expireAt", item.expireAt)
        val keys = JSONArray()
        item.activated.forEach { keys.put(it) }
        put("activated", keys)
    }

    private fun settingsToJson(item: Settings) = JSONObject().apply {
        put("themeIndex", item.themeIndex)
        put("darkMode", item.darkMode)
        put("currentLedgerId", item.currentLedgerId)
        put("scopeAll", item.scopeAll)
        put("showBudget", item.showBudget)
        put("showTrend", item.showTrend)
        put("showQuickAdd", item.showQuickAdd)
        put("decimals", item.decimals)
        put("weekStartMonday", item.weekStartMonday)
        put("lastBackupAt", item.lastBackupAt)
    }

    // ---------------- 解码 ----------------

    fun decode(text: String): AppData {
        val root = JSONObject(text)

        val ledgers = ArrayList<Ledger>()
        root.optJSONArray("ledgers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                ledgers.add(
                    Ledger(
                        id = o.optString("id"),
                        name = o.optString("name", "未命名账本"),
                        emoji = o.optString("emoji", "📒"),
                        color = o.optInt("color", PALETTE[2]),
                        remark = o.optString("remark", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val accounts = ArrayList<Account>()
        root.optJSONArray("accounts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                accounts.add(
                    Account(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        emoji = o.optString("emoji", "💳"),
                        initialBalance = o.optLong("initialBalance", 0L),
                        includeInTotal = o.optBoolean("includeInTotal", true)
                    )
                )
            }
        }

        val categories = ArrayList<Category>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                categories.add(
                    Category(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        emoji = o.optString("emoji", "📦"),
                        type = typeOf(o.optString("type", "EXPENSE")),
                        color = o.optInt("color", PALETTE[7]),
                        sort = o.optInt("sort", i)
                    )
                )
            }
        }

        val txns = ArrayList<Txn>()
        root.optJSONArray("txns")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tags = ArrayList<String>()
                o.optJSONArray("tags")?.let { t ->
                    for (j in 0 until t.length()) tags.add(t.optString(j))
                }
                txns.add(
                    Txn(
                        id = o.optString("id"),
                        ledgerId = o.optString("ledgerId", Defaults.LEDGER_ID),
                        type = typeOf(o.optString("type", "EXPENSE")),
                        amount = o.optLong("amount", 0L),
                        categoryId = o.optString("categoryId", ""),
                        accountId = o.optString("accountId", ""),
                        toAccountId = o.optString("toAccountId", ""),
                        timeMillis = o.optLong("time", System.currentTimeMillis()),
                        note = o.optString("note", ""),
                        tags = tags
                    )
                )
            }
        }

        val budgets = ArrayList<Budget>()
        root.optJSONArray("budgets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val limits = LinkedHashMap<String, Long>()
                o.optJSONObject("limits")?.let { obj ->
                    obj.keys().forEach { key -> limits[key] = obj.optLong(key, 0L) }
                }
                budgets.add(
                    Budget(
                        ledgerId = o.optString("ledgerId", ""),
                        month = o.optString("month", D.currentMonth()),
                        total = o.optLong("total", 0L),
                        limits = limits
                    )
                )
            }
        }

        val vipObj = root.optJSONObject("vip")
        val activated = ArrayList<String>()
        vipObj?.optJSONArray("activated")?.let { arr ->
            for (i in 0 until arr.length()) activated.add(arr.optString(i))
        }
        val vip = Vip(
            plan = vipObj?.optString("plan", "") ?: "",
            expireAt = vipObj?.optLong("expireAt", 0L) ?: 0L,
            activated = activated
        )

        val s = root.optJSONObject("settings")
        val settings = Settings(
            themeIndex = s?.optInt("themeIndex", 0) ?: 0,
            darkMode = s?.optInt("darkMode", 0) ?: 0,
            currentLedgerId = s?.optString("currentLedgerId", "").orEmpty(),
            scopeAll = s?.optBoolean("scopeAll", false) ?: false,
            showBudget = s?.optBoolean("showBudget", true) ?: true,
            showTrend = s?.optBoolean("showTrend", true) ?: true,
            showQuickAdd = s?.optBoolean("showQuickAdd", true) ?: true,
            decimals = s?.optInt("decimals", 2) ?: 2,
            weekStartMonday = s?.optBoolean("weekStartMonday", true) ?: true,
            lastBackupAt = s?.optLong("lastBackupAt", 0L) ?: 0L
        )

        return AppData(
            ledgers = ledgers,
            accounts = accounts,
            categories = categories,
            txns = txns,
            budgets = budgets,
            vip = vip,
            settings = settings
        )
    }

    private fun typeOf(raw: String): TxnType = when (raw) {
        "INCOME" -> TxnType.INCOME
        "TRANSFER" -> TxnType.TRANSFER
        else -> TxnType.EXPENSE
    }
}
