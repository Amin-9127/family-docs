package com.aminx.familydocs.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Person(
    val id: String,
    val fullName: String,
    val relation: String,
    val colorIndex: Int,
    val createdAt: Long,
    val primaryCountry: String = ""
)

data class Doc(
    val id: String,
    val personId: String,
    val type: String,
    val number: String,
    val expiry: LocalDate?,
    val pages: List<String>,
    val reminderDays: List<Int>,
    val archived: Boolean = false,
    val archivedAt: Long? = null,
    val renewedFromId: String? = null,
    val createdAt: Long,
    val notified: Set<String> = emptySet(),
    val country: String = ""
)

data class CustomType(val key: String, val name: String)

data class AppData(
    val persons: List<Person> = emptyList(),
    val docs: List<Doc> = emptyList(),
    val customTypes: List<CustomType> = emptyList(),
    val hiddenTypes: Set<String> = emptySet(),
    val renamedTypes: Map<String, String> = emptyMap()
) {
    fun person(id: String?): Person? = persons.firstOrNull { it.id == id }
    fun doc(id: String?): Doc? = docs.firstOrNull { it.id == id }
    fun activeDocs(personId: String): List<Doc> =
        docs.filter { it.personId == personId && !it.archived }.sortedWith(expiryOrder)

    fun nextExpiry(personId: String): Doc? =
        activeDocs(personId).firstOrNull { it.expiry != null }

    /** Older versions of a document, following the renewal chain backwards. */
    fun history(doc: Doc): List<Doc> {
        val out = mutableListOf<Doc>()
        var cur = doc.renewedFromId
        val seen = mutableSetOf(doc.id)
        while (cur != null && seen.add(cur)) {
            val d = doc(cur) ?: break
            out += d
            cur = d.renewedFromId
        }
        return out
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("v", 1)
        put("persons", JSONArray().apply {
            persons.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("fullName", p.fullName); put("relation", p.relation)
                    put("color", p.colorIndex); put("createdAt", p.createdAt)
                    put("primaryCountry", p.primaryCountry)
                })
            }
        })
        put("docs", JSONArray().apply {
            docs.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("personId", d.personId); put("type", d.type)
                    put("number", d.number); put("expiry", d.expiry?.toString() ?: "")
                    put("pages", JSONArray(d.pages)); put("reminders", JSONArray(d.reminderDays))
                    put("archived", d.archived); put("archivedAt", d.archivedAt ?: 0L)
                    put("renewedFrom", d.renewedFromId ?: ""); put("createdAt", d.createdAt)
                    put("notified", JSONArray(d.notified.toList()))
                    put("country", d.country)
                })
            }
        })
        put("customTypes", JSONArray().apply {
            customTypes.forEach { put(JSONObject().apply { put("key", it.key); put("name", it.name) }) }
        })
        put("hiddenTypes", JSONArray(hiddenTypes.toList()))
        put("renamedTypes", JSONObject().apply { renamedTypes.forEach { (k, v) -> put(k, v) } })
    }

    companion object {
        val expiryOrder = compareBy<Doc>({ it.expiry == null }, { it.expiry })

        private fun JSONArray?.strings(): List<String> =
            if (this == null) emptyList() else (0 until length()).map { getString(it) }

        private fun JSONArray?.ints(): List<Int> =
            if (this == null) emptyList() else (0 until length()).map { getInt(it) }

        fun fromJson(o: JSONObject): AppData {
            val persons = o.optJSONArray("persons")?.let { a ->
                (0 until a.length()).map { i ->
                    val p = a.getJSONObject(i)
                    Person(
                        p.getString("id"), p.optString("fullName"), p.optString("relation"),
                        p.optInt("color"), p.optLong("createdAt"), p.optString("primaryCountry")
                    )
                }
            } ?: emptyList()
            val docs = o.optJSONArray("docs")?.let { a ->
                (0 until a.length()).map { i ->
                    val d = a.getJSONObject(i)
                    val exp = d.optString("expiry")
                    Doc(
                        id = d.getString("id"),
                        personId = d.optString("personId"),
                        type = d.optString("type", "other"),
                        number = d.optString("number"),
                        expiry = if (exp.isBlank()) null else runCatching { LocalDate.parse(exp) }.getOrNull(),
                        pages = d.optJSONArray("pages").strings(),
                        reminderDays = d.optJSONArray("reminders").ints(),
                        archived = d.optBoolean("archived"),
                        archivedAt = d.optLong("archivedAt").takeIf { it > 0 },
                        renewedFromId = d.optString("renewedFrom").takeIf { it.isNotBlank() },
                        createdAt = d.optLong("createdAt"),
                        notified = d.optJSONArray("notified").strings().toSet(),
                        country = d.optString("country")
                    )
                }
            } ?: emptyList()
            val custom = o.optJSONArray("customTypes")?.let { a ->
                (0 until a.length()).map { i ->
                    val c = a.getJSONObject(i); CustomType(c.getString("key"), c.optString("name"))
                }
            } ?: emptyList()
            val hidden = o.optJSONArray("hiddenTypes").strings().toSet()
            val renamed = o.optJSONObject("renamedTypes")?.let { r ->
                r.keys().asSequence().associateWith { r.optString(it) }
            } ?: emptyMap()
            return AppData(persons, docs, custom, hidden, renamed)
        }
    }
}

enum class Status { VALID, SOON, URGENT, EXPIRED, NONE }

fun daysLeft(expiry: LocalDate?, today: LocalDate = LocalDate.now()): Long? =
    expiry?.let { ChronoUnit.DAYS.between(today, it) }

fun statusOf(expiry: LocalDate?): Status {
    val d = daysLeft(expiry) ?: return Status.NONE
    return when {
        d < 0 -> Status.EXPIRED
        d <= 30 -> Status.URGENT
        d <= 90 -> Status.SOON
        else -> Status.VALID
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}
