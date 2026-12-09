package com.aminx.familydocs.data

import android.content.Context
import com.aminx.familydocs.security.Crypto
import com.aminx.familydocs.widget.ExpiryWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Encrypted on-device storage: one encrypted JSON index plus one encrypted file per page image. */
object Vault {
    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded
    private val mutex = Mutex()

    private fun dir(ctx: Context) = File(ctx.applicationContext.filesDir, "vault").apply { mkdirs() }

    suspend fun load(ctx: Context) = mutex.withLock {
        if (_loaded.value) return@withLock
        withContext(Dispatchers.IO) {
            val f = File(dir(ctx), "db.bin")
            _data.value = if (f.exists()) {
                runCatching { AppData.fromJson(JSONObject(String(Crypto.decrypt(f.readBytes()), Charsets.UTF_8))) }
                    .getOrElse { AppData() }
            } else AppData()
        }
        _loaded.value = true
    }

    fun loadBlocking(ctx: Context): AppData {
        runBlocking { load(ctx) }
        return _data.value
    }

    suspend fun update(ctx: Context, transform: (AppData) -> AppData) {
        if (!_loaded.value) load(ctx)
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val next = transform(_data.value)
                write(ctx, next)
                _data.value = next
            }
        }
        ExpiryWidget.refresh(ctx)
    }

    private fun write(ctx: Context, d: AppData) {
        val dir = dir(ctx)
        val tmp = File(dir, "db.tmp")
        tmp.writeBytes(Crypto.encrypt(d.toJson().toString().toByteArray(Charsets.UTF_8)))
        val target = File(dir, "db.bin")
        if (!tmp.renameTo(target)) {
            target.writeBytes(tmp.readBytes()); tmp.delete()
        }
    }

    fun newId(): String = UUID.randomUUID().toString()

    fun savePage(ctx: Context, jpeg: ByteArray, id: String = newId()): String {
        File(dir(ctx), "p_$id").writeBytes(Crypto.encrypt(jpeg))
        return id
    }

    fun readPage(ctx: Context, id: String): ByteArray = Crypto.decrypt(File(dir(ctx), "p_$id").readBytes())

    fun deletePages(ctx: Context, ids: Collection<String>) {
        ids.forEach { File(dir(ctx), "p_$it").delete() }
    }

    /** Removes page files no longer referenced by any document. */
    fun cleanOrphans(ctx: Context) {
        val used = _data.value.docs.flatMap { it.pages }.toSet()
        dir(ctx).listFiles()?.forEach { f ->
            if (f.name.startsWith("p_") && f.name.removePrefix("p_") !in used) f.delete()
        }
    }
}
