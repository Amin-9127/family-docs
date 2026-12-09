package com.aminx.familydocs.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aminx.familydocs.App
import com.aminx.familydocs.R
import com.aminx.familydocs.backup.Backup
import com.aminx.familydocs.backup.WrongPasswordException
import com.aminx.familydocs.data.CustomType
import com.aminx.familydocs.data.Doc
import com.aminx.familydocs.data.Person
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.reminders.ReminderWorker
import com.aminx.familydocs.scan.Images
import com.aminx.familydocs.scan.Ocr
import com.aminx.familydocs.share.Exporter
import com.aminx.familydocs.share.ShareFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    val prefs = App.prefs

    var locked by mutableStateOf(prefs.onboarded && prefs.enabledMethods().isNotEmpty())
    var busy by mutableStateOf(false)
    var pendingPages by mutableStateOf<List<ByteArray>>(emptyList())

    /** True while another app (scanner, share sheet, file picker) is in front, so we don't auto-lock. */
    var externalActivity = false
    private var backgroundAt = 0L

    init {
        viewModelScope.launch { Vault.load(ctx) }
    }

    fun toast(res: Int) = Toast.makeText(ctx, res, Toast.LENGTH_SHORT).show()

    // ---------- Lock ----------
    fun onBackground() { backgroundAt = SystemClock.elapsedRealtime() }

    fun onForeground() {
        if (backgroundAt > 0 && prefs.onboarded && prefs.enabledMethods().isNotEmpty()) {
            val away = SystemClock.elapsedRealtime() - backgroundAt
            if (away >= prefs.autoLockMinutes * 60_000L) locked = true
        }
        backgroundAt = 0
    }

    fun lockNow() { if (prefs.enabledMethods().isNotEmpty()) locked = true }
    fun unlock() { locked = false }

    // ---------- Pending scan ----------
    fun loadPendingFromUris(uris: List<Uri>, append: Boolean, then: () -> Unit) = viewModelScope.launch {
        busy = true
        val new = withContext(Dispatchers.IO) { uris.mapNotNull { Images.readUri(ctx, it) } }
        pendingPages = if (append) pendingPages + new else new
        busy = false
        if (new.isNotEmpty()) then()
    }

    fun removePending(index: Int) {
        pendingPages = pendingPages.filterIndexed { i, _ -> i != index }
    }

    /** Moves a page to position 1, the page auto-read uses. */
    fun movePendingFirst(index: Int) {
        val p = pendingPages.getOrNull(index) ?: return
        pendingPages = listOf(p) + pendingPages.filterIndexed { i, _ -> i != index }
    }

    fun loadPendingFromPhotos(uris: List<Uri>, append: Boolean, then: () -> Unit) = viewModelScope.launch {
        busy = true
        val new = withContext(Dispatchers.IO) { uris.mapNotNull { runCatching { Images.normalizePhoto(ctx, it) }.getOrNull() } }
        pendingPages = if (append) pendingPages + new else new
        busy = false
        if (new.isNotEmpty()) then() else toast(R.string.err_import_photo)
    }

    fun startManual() { pendingPages = emptyList() }

    fun loadPendingFromPdf(uri: Uri, append: Boolean, then: () -> Unit) = viewModelScope.launch {
        busy = true
        val new = withContext(Dispatchers.IO) { runCatching { Images.pdfToJpegs(ctx, uri) }.getOrDefault(emptyList()) }
        pendingPages = if (append) pendingPages + new else new
        busy = false
        if (new.isNotEmpty()) then() else toast(R.string.err_import)
    }

    suspend fun ocr(pages: List<ByteArray>): Ocr.Suggestion? =
        withContext(Dispatchers.Default) { runCatching { Ocr.analyze(pages) }.getOrNull() }

    // ---------- People ----------
    fun addPerson(name: String, relation: String, country: String, onDone: (String) -> Unit = {}) = viewModelScope.launch {
        val id = Vault.newId()
        Vault.update(ctx) { d ->
            d.copy(persons = d.persons + Person(id, name.trim(), relation.trim(), d.persons.size % 8, System.currentTimeMillis(), country))
        }
        onDone(id)
    }

    fun updatePerson(id: String, name: String, relation: String, country: String) = viewModelScope.launch {
        Vault.update(ctx) { d ->
            d.copy(persons = d.persons.map {
                if (it.id == id) it.copy(fullName = name.trim(), relation = relation.trim(), primaryCountry = country) else it
            })
        }
    }

    fun setPrimaryCountry(id: String, country: String) = viewModelScope.launch {
        Vault.update(ctx) { d -> d.copy(persons = d.persons.map { if (it.id == id) it.copy(primaryCountry = country) else it }) }
    }

    fun deletePerson(id: String) = viewModelScope.launch {
        val pages = Vault.data.value.docs.filter { it.personId == id }.flatMap { it.pages }
        Vault.update(ctx) { d -> d.copy(persons = d.persons.filter { it.id != id }, docs = d.docs.filter { it.personId != id }) }
        withContext(Dispatchers.IO) { Vault.deletePages(ctx, pages) }
    }

    // ---------- Documents ----------
    fun saveNewDoc(
        personId: String, type: String, number: String, expiry: LocalDate?, reminders: List<Int>,
        renewOf: String?, country: String, onDone: (String) -> Unit
    ) = viewModelScope.launch {
        busy = true
        val pages = pendingPages
        val ids = withContext(Dispatchers.IO) { pages.map { Vault.savePage(ctx, it) } }
        val id = Vault.newId()
        val now = System.currentTimeMillis()
        Vault.update(ctx) { d ->
            val docs = d.docs.map { if (it.id == renewOf) it.copy(archived = true, archivedAt = now) else it } +
                Doc(
                    id = id, personId = personId, type = type, number = number.trim(), expiry = expiry,
                    pages = ids, reminderDays = reminders.distinct().sortedDescending(),
                    renewedFromId = renewOf, createdAt = now, country = country
                )
            d.copy(docs = docs)
        }
        pendingPages = emptyList()
        busy = false
        ReminderWorker.runNow(ctx)
        onDone(id)
    }

    fun updateDoc(id: String, personId: String, type: String, number: String, expiry: LocalDate?, country: String) = viewModelScope.launch {
        Vault.update(ctx) { d ->
            d.copy(docs = d.docs.map {
                if (it.id != id) it else it.copy(
                    personId = personId, type = type, number = number.trim(), expiry = expiry, country = country,
                    notified = if (it.expiry != expiry) emptySet() else it.notified
                )
            })
        }
        ReminderWorker.runNow(ctx)
    }

    fun setReminders(id: String, days: List<Int>) = viewModelScope.launch {
        Vault.update(ctx) { d ->
            d.copy(docs = d.docs.map {
                if (it.id != id) it else it.copy(
                    reminderDays = days.distinct().sortedDescending(),
                    notified = it.notified.filter { k -> k == "expired" || k.removePrefix("d").toIntOrNull()?.let { n -> n in days } == true }.toSet()
                )
            })
        }
        ReminderWorker.runNow(ctx)
    }

    fun appendPendingPages(docId: String) = viewModelScope.launch {
        val pages = pendingPages
        val ids = withContext(Dispatchers.IO) { pages.map { Vault.savePage(ctx, it) } }
        Vault.update(ctx) { d -> d.copy(docs = d.docs.map { if (it.id == docId) it.copy(pages = it.pages + ids) else it }) }
        pendingPages = emptyList()
    }

    fun deletePage(docId: String, pageId: String) = viewModelScope.launch {
        Vault.update(ctx) { d -> d.copy(docs = d.docs.map { if (it.id == docId) it.copy(pages = it.pages - pageId) else it }) }
        withContext(Dispatchers.IO) { Vault.deletePages(ctx, listOf(pageId)) }
    }

    fun deleteDoc(id: String) = viewModelScope.launch {
        val data = Vault.data.value
        val doc = data.doc(id) ?: return@launch
        val chain = listOf(doc) + data.history(doc)
        val ids = chain.map { it.id }.toSet()
        Vault.update(ctx) { d -> d.copy(docs = d.docs.filter { it.id !in ids }) }
        withContext(Dispatchers.IO) { Vault.deletePages(ctx, chain.flatMap { it.pages }) }
    }

    // ---------- Types ----------
    fun addType(name: String) = viewModelScope.launch {
        Vault.update(ctx) { d -> d.copy(customTypes = d.customTypes + CustomType("c_" + Vault.newId().take(8), name.trim())) }
    }

    fun renameType(key: String, name: String) = viewModelScope.launch {
        Vault.update(ctx) { d ->
            if (d.customTypes.any { it.key == key })
                d.copy(customTypes = d.customTypes.map { if (it.key == key) it.copy(name = name.trim()) else it })
            else d.copy(renamedTypes = if (name.isBlank()) d.renamedTypes - key else d.renamedTypes + (key to name.trim()))
        }
    }

    fun deleteType(key: String) = viewModelScope.launch {
        Vault.update(ctx) { d ->
            d.copy(
                customTypes = d.customTypes.filter { it.key != key },
                docs = d.docs.map { if (it.type == key) it.copy(type = "other") else it }
            )
        }
    }

    fun toggleHidden(key: String) = viewModelScope.launch {
        Vault.update(ctx) { d -> d.copy(hiddenTypes = if (key in d.hiddenTypes) d.hiddenTypes - key else d.hiddenTypes + key) }
    }

    // ---------- Share ----------
    fun shareDoc(doc: Doc) = viewModelScope.launch {
        busy = true
        val files = withContext(Dispatchers.IO) {
            runCatching { Exporter.clear(ctx); listOf(Exporter.buildSingleDoc(ctx, Vault.data.value, doc)) }.getOrDefault(emptyList())
        }
        busy = false
        if (files.isEmpty()) { toast(R.string.err_share); return@launch }
        externalActivity = true
        Exporter.share(ctx, files)
    }

    fun shareSelection(selection: Map<String, List<Doc>>, format: ShareFormat) = viewModelScope.launch {
        busy = true
        val files = withContext(Dispatchers.IO) {
            runCatching { Exporter.build(ctx, Vault.data.value, selection, format) }.getOrDefault(emptyList())
        }
        busy = false
        if (files.isEmpty()) { toast(R.string.err_share); return@launch }
        externalActivity = true
        Exporter.share(ctx, files)
    }

    // ---------- Backup ----------
    fun createBackup(uri: Uri, password: String) = viewModelScope.launch {
        busy = true
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { Backup.create(ctx, Vault.data.value, password, it) } != null
            }.getOrDefault(false)
        }
        busy = false
        toast(if (ok) R.string.backup_done else R.string.err_backup)
    }

    fun restoreBackup(uri: Uri, password: String) = viewModelScope.launch {
        busy = true
        val result = withContext(Dispatchers.IO) {
            runCatching { ctx.contentResolver.openInputStream(uri)?.use { Backup.restore(ctx, it, password) } }
        }
        val data = result.getOrNull()
        if (data != null) {
            Vault.update(ctx) { data }
            withContext(Dispatchers.IO) { Vault.cleanOrphans(ctx) }
            ReminderWorker.runNow(ctx)
            toast(R.string.restore_done)
        } else {
            toast(if (result.exceptionOrNull() is WrongPasswordException) R.string.err_wrong_backup_password else R.string.err_restore)
        }
        busy = false
    }
}
