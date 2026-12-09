package com.aminx.familydocs.data

import android.content.Context
import com.aminx.familydocs.R

object DocTypes {
    const val OLD_PASSPORT = "old_passport"

    val builtIn: List<Pair<String, Int>> = listOf(
        "passport" to R.string.type_passport,
        OLD_PASSPORT to R.string.type_old_passport,
        "qid" to R.string.type_qid,
        "residence" to R.string.type_residence,
        "licence" to R.string.type_licence,
        "visa" to R.string.type_visa,
        "health" to R.string.type_health,
        "insurance" to R.string.type_insurance,
        "birth" to R.string.type_birth,
        "car" to R.string.type_car,
        "other" to R.string.type_other
    )

    fun name(ctx: Context, data: AppData, key: String): String {
        data.renamedTypes[key]?.takeIf { it.isNotBlank() }?.let { return it }
        data.customTypes.firstOrNull { it.key == key }?.let { return it.name }
        val res = builtIn.firstOrNull { it.first == key }?.second ?: R.string.type_other
        return ctx.getString(res)
    }

    /** Types offered when picking a document type (hidden ones excluded unless currently used). */
    fun available(ctx: Context, data: AppData, current: String? = null): List<Pair<String, String>> {
        val list = builtIn.filter { it.first !in data.hiddenTypes || it.first == current }
            .map { it.first to name(ctx, data, it.first) } +
            data.customTypes.map { it.key to it.name }
        return list
    }
}
