package com.backrooms.cardjourney

import java.security.MessageDigest
import java.util.Properties
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** 管理员口令只保存 PBKDF2 加盐哈希；外部配置缺失时管理员入口保持关闭。 */
object AdminAuth {
    data class Config(val salt: String, val hash: String, val iterations: Int)

    fun parse(text: String?): Config? {
        if (text.isNullOrBlank()) return null
        val p = Properties()
        text.reader().use { p.load(it) }
        val salt = p.getProperty("salt")?.takeIf { it.isNotBlank() } ?: return null
        val hash = p.getProperty("hash")?.takeIf { it.isNotBlank() } ?: return null
        val iterations = p.getProperty("iterations", "120000").toIntOrNull()?.coerceIn(10000, 500000) ?: 120000
        return Config(salt, hash, iterations)
    }

    fun verify(input: String, text: String?): Boolean {
        val c = parse(text) ?: return false
        return try {
            val spec = PBEKeySpec(input.toCharArray(), c.salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), c.iterations, 256)
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            MessageDigest.isEqual(bytes, c.hash.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
        } catch (e: Exception) { false }
    }
}
