package com.aminx.familydocs.data

import java.util.Locale

/** ISO 3166 country helpers: localized names (English/Arabic follow the app language) and flag emoji. */
object Countries {
    private val codes: List<String> by lazy { Locale.getISOCountries().toList() }

    fun flag(code: String): String {
        if (code.length != 2) return ""
        val c = code.uppercase()
        if (!c.all { it in 'A'..'Z' }) return ""
        return c.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    }

    fun name(code: String, locale: Locale): String =
        if (code.isBlank()) "" else Locale("", code).getDisplayCountry(locale).ifBlank { code }

    fun label(code: String, locale: Locale): String =
        if (code.isBlank()) "" else "${flag(code)} ${name(code, locale)}".trim()

    /** All countries sorted by name, with [first] codes pinned to the top. */
    fun all(locale: Locale, first: List<String> = emptyList()): List<Pair<String, String>> {
        val pinned = first.filter { it in codes }.distinct()
        val rest = codes.filter { it !in pinned }.map { it to name(it, locale) }.sortedBy { it.second }
        return pinned.map { it to name(it, locale) } + rest
    }

    fun fromAlpha3(a3: String): String? {
        val k = a3.uppercase().replace("<", "")
        if (k == "D") return "DE"
        if (k.length != 3) return null
        return codes.firstOrNull { runCatching { Locale("", it).isO3Country }.getOrNull() == k }
    }
}
