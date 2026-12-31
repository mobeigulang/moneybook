package com.mbgl.cardkey

import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 卡密套餐：月卡 ¥15 / 永久卡 ¥99。
 * code 会写入卡密本体，主端与商户端共用同一套定义。
 * days = 0 表示永久有效。
 */
enum class CardPlan(val code: Char, val title: String, val priceYuan: String, val days: Int) {
    MONTH('M', "月卡", "15", 30),
    FOREVER('F', "永久卡", "99", 0);

    /** 是否永久有效。 */
    val forever: Boolean get() = days <= 0

    companion object {
        fun byCode(code: Char): CardPlan? = entries.firstOrNull { it.code == code }
    }
}

/**
 * 离线卡密算法（记账端与商户端共用）。
 *
 * 卡密结构（共 16 位有效字符，展示为 4 组）：
 *   MBGL + 套餐位 + 序列号(7) + 签名(4)
 *   例：MBGL-F-7K3D-9QZP-Q2XB
 *
 * 签名 = Base32(HMAC-SHA256(SECRET, 套餐位 + 序列号)) 取前 4 位，
 * 因此卡密无法被用户猜测或随意编造，但校验完全离线、无需服务器。
 */
object CardKey {

    /** 商户端登录账号（管理端 APK 内使用）。 */
    const val ADMIN_USER = "admin"
    const val ADMIN_PASSWORD = "adminmbgl1234"

    const val PREFIX = "MBGL"

    /** 签名密钥：主端与商户端必须完全一致，请勿外传。 */
    private const val SECRET = "MBGL@2026#cardkey#core#v1#a7f3c9"

    /** 去掉了容易混淆的 0 O 1 I。 */
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    private const val SERIAL_LEN = 7
    private const val SIG_LEN = 4

    /** 去掉分隔符后的有效长度。 */
    const val RAW_LEN = PREFIX.length + 1 + SERIAL_LEN + SIG_LEN

    private val random = SecureRandom()

    /** 生成一张卡密，返回带分隔符的展示形态。 */
    fun generate(plan: CardPlan): String {
        val serial = buildString {
            repeat(SERIAL_LEN) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return pretty(PREFIX + plan.code + serial + signature(plan.code, serial))
    }

    /** 批量生成。 */
    fun generate(plan: CardPlan, count: Int): List<String> {
        val list = ArrayList<String>(count)
        repeat(count) { list.add(generate(plan)) }
        return list
    }

    /** 每 4 位加一个分隔符，方便抄写与朗读。 */
    fun pretty(raw: String): String = compact(raw).chunked(4).joinToString("-")

    /** 归一化：转大写并只保留字母数字。 */
    fun compact(key: String): String =
        key.trim().uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    /** 校验卡密，合法返回套餐，非法返回 null。 */
    fun verify(key: String): CardPlan? {
        val raw = compact(key)
        if (raw.length != RAW_LEN) return null
        if (!raw.startsWith(PREFIX)) return null

        val planCode = raw[PREFIX.length]
        val plan = CardPlan.byCode(planCode) ?: return null

        val serialStart = PREFIX.length + 1
        val serial = raw.substring(serialStart, serialStart + SERIAL_LEN)
        val sig = raw.substring(serialStart + SERIAL_LEN)
        if (serial.any { ALPHABET.indexOf(it) < 0 }) return null

        return if (signature(planCode, serial) == sig) plan else null
    }

    /** 卡密指纹（用于本机去重，不泄露卡密明文）。 */
    fun fingerprint(key: String): String {
        val raw = compact(key)
        return base32(raw.toByteArray(Charsets.UTF_8), 8)
    }

    private fun signature(planCode: Char, serial: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SECRET.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return base32(mac.doFinal(("$planCode$serial").toByteArray(Charsets.UTF_8)), SIG_LEN)
    }

    private fun base32(data: ByteArray, len: Int): String {
        val sb = StringBuilder(len)
        var buffer = 0
        var bits = 0
        for (byte in data) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                sb.append(ALPHABET[(buffer shr bits) and 31])
                if (sb.length == len) return sb.toString()
            }
        }
        return sb.toString().padEnd(len, ALPHABET[0])
    }
}
