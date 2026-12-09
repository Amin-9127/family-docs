package com.aminx.familydocs.scan

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.aminx.familydocs.data.Countries
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/** Reads text on-device and suggests an expiry date and document number. */
object Ocr {
    data class Suggestion(val expiry: LocalDate?, val number: String?, val country: String? = null)

    suspend fun analyze(pages: List<ByteArray>): Suggestion {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val sb = StringBuilder()
        try {
            for (bytes in pages.take(3)) {
                val bmp = Images.decodeSampled(bytes, 2000) ?: continue
                val result = recognizer.process(InputImage.fromBitmap(bmp, 0)).await()
                sb.append(result.text).append('\n')
            }
        } finally {
            recognizer.close()
        }
        return parse(sb.toString())
    }

    private fun normalizeDigits(s: String): String = buildString(s.length) {
        for (c in s) append(
            when (c) {
                in '٠'..'٩' -> '0' + (c - '٠')
                in '۰'..'۹' -> '0' + (c - '۰')
                else -> c
            }
        )
    }

    private fun mrzDate(s: String): LocalDate? {
        val clean = s.map { c ->
            when (c) { 'O', 'Q', 'D' -> '0'; 'I', 'L' -> '1'; 'Z' -> '2'; 'S' -> '5'; 'B' -> '8'; else -> c }
        }.joinToString("")
        if (clean.length != 6 || !clean.all { it.isDigit() }) return null
        val yy = clean.substring(0, 2).toInt()
        val year = if (yy < 70) 2000 + yy else 1900 + yy
        return runCatching { LocalDate.of(year, clean.substring(2, 4).toInt(), clean.substring(4, 6).toInt()) }.getOrNull()
    }

    private val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    private val reDmy = Regex("""\b(\d{1,2})\s?[./\-]\s?(\d{1,2})\s?[./\-]\s?(\d{4})\b""")
    private val reYmd = Regex("""\b(\d{4})\s?[./\-]\s?(\d{1,2})\s?[./\-]\s?(\d{1,2})\b""")
    private val reDMonY = Regex("""\b(\d{1,2})[\s./\-]*(JAN|FEB|MAR|APR|MAY|JUN|JUL|AUG|SEP|OCT|NOV|DEC)[A-Z]*[\s./\-]*(\d{4}|\d{2})\b""", RegexOption.IGNORE_CASE)
    private val keyword = Regex("""(EXP|EXPIR|VALID|UNTIL|انتهاء|الانتهاء|صالح|صلاحية)""", RegexOption.IGNORE_CASE)
    private val reQid = Regex("""\b(\d{11})\b""")

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? = runCatching { LocalDate.of(y, m, d) }.getOrNull()

    fun parse(raw: String): Suggestion {
        val text = normalizeDigits(raw)
        val lines = text.lines()

        // 1) Machine readable zone (passports TD3, ID cards TD1)
        var mrzExp: LocalDate? = null
        var mrzNum: String? = null
        var mrzCountry: String? = null
        val mrz = lines.map { it.replace(" ", "").uppercase() }.filter { l -> l.count { it == '<' } >= 3 && l.length >= 28 }
        for ((i, l) in mrz.withIndex()) {
            if (mrzCountry == null && l.length >= 28 && (l[0] == 'P' || l[0] == 'I' || l[0] == 'A' || l[0] == 'C') &&
                (i + 1 < mrz.size)) mrzCountry = Countries.fromAlpha3(l.substring(2, 5))
            if (l.length >= 40 && !l.startsWith("P<") && l.length >= 28) {
                if (mrzNum == null) mrzNum = l.substring(0, 9).trim('<').takeIf { it.length >= 5 }
                if (mrzExp == null && l.length >= 27) mrzExp = mrzDate(l.substring(21, 27))
            } else if (l.length in 28..32 && (l[0] == 'I' || l[0] == 'A' || l[0] == 'C') && i + 1 < mrz.size) {
                if (mrzNum == null) mrzNum = l.substring(5, 14).trim('<').takeIf { it.length >= 5 }
                val l2 = mrz[i + 1]
                if (mrzExp == null && l2.length >= 14) mrzExp = mrzDate(l2.substring(8, 14))
            }
        }

        // 2) Printed dates, preferring ones near an expiry keyword
        data class Cand(val date: LocalDate, val near: Boolean)
        val cands = mutableListOf<Cand>()
        lines.forEachIndexed { i, line ->
            val near = keyword.containsMatchIn(line) || (i > 0 && keyword.containsMatchIn(lines[i - 1]))
            reDmy.findAll(line).forEach { m ->
                val a = m.groupValues[1].toInt(); val b = m.groupValues[2].toInt(); val y = m.groupValues[3].toInt()
                val d = if (b > 12 && a <= 12) safeDate(y, a, b) else safeDate(y, b, a)
                d?.let { cands += Cand(it, near) }
            }
            reYmd.findAll(line).forEach { m ->
                safeDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())?.let { cands += Cand(it, near) }
            }
            reDMonY.findAll(line).forEach { m ->
                val mon = months.indexOf(m.groupValues[2].uppercase().take(3)) + 1
                var y = m.groupValues[3].toInt(); if (y < 100) y += 2000
                safeDate(y, mon, m.groupValues[1].toInt())?.let { cands += Cand(it, near) }
            }
        }
        val floor = LocalDate.now().minusYears(10)
        val printed = cands.filter { it.near }.maxByOrNull { it.date }?.date
            ?: cands.map { it.date }.filter { it.isAfter(floor) }.maxOrNull()

        val number = mrzNum ?: reQid.find(text)?.groupValues?.get(1)
        val upper = text.uppercase()
        val country = mrzCountry ?: when {
            "QATAR" in upper || "قطر" in text -> "QA"
            "ALGERI" in upper || "الجزائر" in text || "ALGÉRIE" in upper -> "DZ"
            else -> null
        }
        return Suggestion(mrzExp ?: printed, number, country)
    }
}
