package com.mbgl.ledger.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 金额工具：内部一律用「分」存储。 */
object Money {

    fun format(cents: Long, decimals: Int = 2): String {
        val negative = cents < 0
        val abs = if (cents == Long.MIN_VALUE) Long.MAX_VALUE else Math.abs(cents)
        val sign = if (negative) "-" else ""
        return if (decimals <= 0) {
            sign + group((abs + 50) / 100)
        } else {
            val intPart = abs / 100
            val frac = (abs % 100).toInt().toString().padStart(2, '0')
            "$sign${group(intPart)}.$frac"
        }
    }

    /** 带正负号，用于列表展示。 */
    fun signed(cents: Long, type: TxnType, decimals: Int = 2): String = when (type) {
        TxnType.INCOME -> "+" + format(Math.abs(cents), decimals)
        TxnType.EXPENSE -> "-" + format(Math.abs(cents), decimals)
        TxnType.TRANSFER -> format(Math.abs(cents), decimals)
    }

    /** 图表轴标签用的紧凑写法。 */
    fun compact(cents: Long): String {
        val yuan = Math.abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        return when {
            yuan >= 100000000 -> sign + String.format(Locale.ROOT, "%.1f亿", yuan / 100000000)
            yuan >= 10000 -> sign + String.format(Locale.ROOT, "%.1f万", yuan / 10000)
            yuan >= 1000 -> sign + String.format(Locale.ROOT, "%.0f", yuan)
            yuan == 0.0 -> "0"
            else -> sign + String.format(Locale.ROOT, "%.0f", yuan)
        }
    }

    /** 把 "12.34" 解析为 1234 分。 */
    fun parse(text: String): Long {
        val clean = text.trim()
        if (clean.isEmpty()) return 0L
        var intPart = ""
        var fracPart = ""
        var seenDot = false
        for (ch in clean) {
            when {
                ch.isDigit() -> if (seenDot) fracPart += ch else intPart += ch
                ch == '.' || ch == '。' -> seenDot = true
            }
        }
        if (intPart.isEmpty() && fracPart.isEmpty()) return 0L
        val intValue = intPart.toLongOrNull() ?: 0L
        val frac = (fracPart + "00").take(2).toLongOrNull() ?: 0L
        return intValue * 100 + frac
    }

    /** 回显到输入框，例如 1250 -> "12.50"。 */
    fun toInput(cents: Long): String {
        val abs = Math.abs(cents)
        val frac = (abs % 100).toInt().toString().padStart(2, '0')
        return "${abs / 100}.$frac"
    }

    private fun group(value: Long): String {
        val raw = value.toString()
        val sb = StringBuilder()
        for (i in raw.indices) {
            if (i > 0 && (raw.length - i) % 3 == 0) sb.append(',')
            sb.append(raw[i])
        }
        return sb.toString()
    }
}

/** 日期工具（不用 java.time，保证 minSdk 24 可直接运行）。 */
object D {

    private val sdfMonth = SimpleDateFormat("yyyy-MM", Locale.ROOT)
    private val sdfFull = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)

    fun monthKey(millis: Long): String = sdfMonth.format(Date(millis))

    fun currentMonth(): String = monthKey(System.currentTimeMillis())

    fun monthTitle(key: String): String {
        val parts = key.split("-")
        if (parts.size != 2) return key
        val month = parts[1].toIntOrNull() ?: return key
        return "${parts[0]}年${month}月"
    }

    fun shiftMonth(key: String, delta: Int): String {
        val cal = Calendar.getInstance()
        cal.time = parseMonth(key)
        cal.add(Calendar.MONTH, delta)
        return sdfMonth.format(cal.time)
    }

    fun monthStart(key: String): Long = parseMonth(key).time

    fun daysInMonth(key: String): Int {
        val cal = Calendar.getInstance()
        cal.time = parseMonth(key)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfMonth(millis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    /** 1 = 周一 … 7 = 周日。 */
    fun weekdayOf(millis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val raw = cal.get(Calendar.DAY_OF_WEEK)
        return if (raw == Calendar.SUNDAY) 7 else raw - 1
    }

    fun dayTitle(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "${month}月${day}日 ${weekdayName(weekdayOf(millis))}"
    }

    fun fullTime(millis: Long): String = sdfFull.format(Date(millis))

    fun timeShort(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val m = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "$h:$m"
    }

    fun weekdayName(weekday: Int): String = when (weekday) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    fun monthKeyOf(year: Int, month: Int): String =
        "%04d-%02d".format(Locale.ROOT, year, month)

    fun yearOf(monthKey: String): Int = monthKey.substringBefore("-").toIntOrNull() ?: 1970

    fun dayStart(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun parseMonth(key: String): Date {
        return try {
            sdfMonth.parse(key) ?: Date()
        } catch (e: Exception) {
            Date()
        }
    }
}
