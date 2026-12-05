package com.apnakarobar.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable encrypted backup. Format: AKB1 | 16-byte salt | 12-byte IV | AES-GCM ciphertext.
 * No network calls are made; the caller chooses the destination through Android's document picker.
 */
object BackupManager {
    private val random = SecureRandom()
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private val MAGIC = byteArrayOf(0x41, 0x4b, 0x42, 0x31) // AKB1

    fun export(context: Context, database: ShopDatabase, destination: Uri, password: CharArray) {
        require(password.size >= 8) { "Password kam az kam 8 characters ka hona chahiye." }
        val plain = database.exportJson().toByteArray(Charsets.UTF_8)
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(MAGIC)
        val encrypted = cipher.doFinal(plain)
        val output = ByteArrayOutputStream().apply {
            write(MAGIC)
            write(salt)
            write(iv)
            write(encrypted)
        }.toByteArray()
        context.contentResolver.openOutputStream(destination, "wt")?.use { it.write(output) }
            ?: error("Backup file create nahi ho saki.")
    }

    fun restore(context: Context, database: ShopDatabase, source: Uri, password: CharArray) {
        val bytes = context.contentResolver.openInputStream(source)?.use { it.readBytes() }
            ?: error("Backup file read nahi ho saki.")
        val headerSize = MAGIC.size + SALT_BYTES + IV_BYTES
        require(bytes.size > headerSize + 16) { "Backup file invalid ya incomplete hai." }
        require(bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) { "Ye Apna Karobar backup file nahi hai." }
        val saltStart = MAGIC.size
        val ivStart = saltStart + SALT_BYTES
        val salt = bytes.copyOfRange(saltStart, ivStart)
        val iv = bytes.copyOfRange(ivStart, headerSize)
        val encrypted = bytes.copyOfRange(headerSize, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        cipher.updateAAD(MAGIC)
        val plain = cipher.doFinal(encrypted)
        database.restoreJson(String(plain, Charsets.UTF_8))
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
