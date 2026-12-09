package com.aminx.familydocs.backup

import android.content.Context
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.security.Crypto
import org.json.JSONObject
import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.IvParameterSpec

class WrongPasswordException : Exception()

/**
 * Backup file (.fdbak): "FDBAK2" + salt(16) + iv(16) + AES-256-CBC( zip{ FDBAK_OK, data.json, pages/<id> } ).
 * Key = PBKDF2-SHA256(password, salt). Independent of the phone, so it restores anywhere with the password.
 */
object Backup {
    private val MAGIC = "FDBAK2".toByteArray()

    fun create(ctx: Context, data: AppData, password: String, out: OutputStream) {
        val salt = Crypto.random(16)
        val iv = Crypto.random(16)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, Crypto.aesKey(password, salt), IvParameterSpec(iv))
        out.write(MAGIC); out.write(salt); out.write(iv)
        val cos = CipherOutputStream(out, cipher)
        ZipOutputStream(cos).use { z ->
            z.putNextEntry(ZipEntry("FDBAK_OK")); z.write("ok".toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("data.json")); z.write(data.toJson().toString().toByteArray(Charsets.UTF_8)); z.closeEntry()
            data.docs.flatMap { it.pages }.distinct().forEach { pid ->
                val bytes = runCatching { Vault.readPage(ctx, pid) }.getOrNull() ?: return@forEach
                z.putNextEntry(ZipEntry("pages/$pid")); z.write(bytes); z.closeEntry()
            }
        }
    }

    /** Restores pages into the vault and returns the restored data (caller saves it). */
    fun restore(ctx: Context, input: InputStream, password: String): AppData {
        val din = DataInputStream(input)
        val magic = ByteArray(MAGIC.size); din.readFully(magic)
        if (!magic.contentEquals(MAGIC)) throw IllegalArgumentException("not a backup")
        val salt = ByteArray(16); din.readFully(salt)
        val iv = ByteArray(16); din.readFully(iv)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, Crypto.aesKey(password, salt), IvParameterSpec(iv))
        var data: AppData? = null
        try {
            ZipInputStream(CipherInputStream(din, cipher)).use { z ->
                val first = z.nextEntry
                if (first == null || first.name != "FDBAK_OK") throw WrongPasswordException()
                while (true) {
                    val e = z.nextEntry ?: break
                    val bytes = z.readBytes()
                    when {
                        e.name == "data.json" -> data = AppData.fromJson(JSONObject(String(bytes, Charsets.UTF_8)))
                        e.name.startsWith("pages/") -> {
                            val id = e.name.removePrefix("pages/")
                            if (id.matches(Regex("[A-Za-z0-9\\-]+"))) Vault.savePage(ctx, bytes, id)
                        }
                    }
                }
            }
        } catch (e: WrongPasswordException) {
            throw e
        } catch (e: Exception) {
            if (data == null) throw WrongPasswordException()
        }
        return data ?: throw WrongPasswordException()
    }
}
