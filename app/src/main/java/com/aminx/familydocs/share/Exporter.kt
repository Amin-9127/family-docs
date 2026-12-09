package com.aminx.familydocs.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.Countries
import com.aminx.familydocs.data.Doc
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.scan.Images
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ShareFormat { ZIP, MERGED_PER_PERSON, SINGLE_PDF }

/** Builds shareable (unencrypted) PDFs and ZIPs in the cache folder, then hands them to the share sheet. */
object Exporter {
    private fun dir(ctx: Context) = File(ctx.cacheDir, "share").apply { mkdirs() }

    fun clear(ctx: Context) {
        File(ctx.cacheDir, "share").deleteRecursively()
    }

    private fun safe(s: String) = s.replace(Regex("""[\\/:*?"<>|\n\r]"""), "_").trim().ifBlank { "document" }

    fun docTitle(ctx: Context, data: AppData, doc: Doc): String {
        val person = data.person(doc.personId)?.fullName ?: ""
        val type = DocTypes.name(ctx, data, doc.type)
        return safe(listOf(person, type, doc.number).filter { it.isNotBlank() }.joinToString(" - "))
    }

    /** Writes the pages of the given documents into one PDF; a document without pages gets a details page. */
    fun writePdf(ctx: Context, data: AppData, docs: List<Doc>, out: OutputStream) {
        val pdf = PdfDocument()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        var pageNo = 1
        try {
            for (doc in docs) {
                if (doc.pages.isEmpty()) {
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo++).create())
                    drawDetails(ctx, data, doc, page.canvas)
                    pdf.finishPage(page)
                    continue
                }
                for (pid in doc.pages) {
                    val bytes = runCatching { Vault.readPage(ctx, pid) }.getOrNull() ?: continue
                    val bmp = Images.decodeSampled(bytes, 1600) ?: continue
                    val landscape = bmp.width > bmp.height
                    val pw = if (landscape) 842 else 595
                    val ph = if (landscape) 595 else 842
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNo++).create())
                    val c = page.canvas
                    c.drawColor(Color.WHITE)
                    val margin = 18f
                    val scale = minOf((pw - 2 * margin) / bmp.width, (ph - 2 * margin) / bmp.height)
                    val w = bmp.width * scale
                    val h = bmp.height * scale
                    val left = (pw - w) / 2f
                    val top = (ph - h) / 2f
                    c.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), paint)
                    pdf.finishPage(page)
                    bmp.recycle()
                }
            }
            if (pageNo == 1) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    private fun drawDetails(ctx: Context, data: AppData, doc: Doc, c: Canvas) {
        c.drawColor(Color.WHITE)
        val locale = ctx.resources.configuration.locales[0]
        val lines = buildList {
            add(DocTypes.name(ctx, data, doc.type))
            add(ctx.getString(R.string.person) + ": " + (data.person(doc.personId)?.fullName ?: ""))
            if (doc.country.isNotBlank()) add(ctx.getString(R.string.country) + ": " + Countries.name(doc.country, locale))
            if (doc.number.isNotBlank()) add(ctx.getString(R.string.doc_number) + ": " + doc.number)
            add(ctx.getString(R.string.expiry_date) + ": " + (doc.expiry?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) ?: ctx.getString(R.string.no_expiry)))
            add(ctx.getString(R.string.details_only_note))
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 15f }
        val text = lines.joinToString("\n\n")
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, 595 - 96).build()
        c.save()
        c.translate(48f, 72f)
        layout.draw(c)
        c.restore()
    }

    private fun pdfFile(ctx: Context, data: AppData, name: String, docs: List<Doc>): File {
        val f = uniqueFile(ctx, "$name.pdf")
        FileOutputStream(f).use { writePdf(ctx, data, docs, it) }
        return f
    }

    private fun uniqueFile(ctx: Context, name: String): File {
        var f = File(dir(ctx), name)
        var i = 2
        while (f.exists()) {
            f = File(dir(ctx), name.substringBeforeLast('.') + " ($i)." + name.substringAfterLast('.'))
            i++
        }
        return f
    }

    fun buildSingleDoc(ctx: Context, data: AppData, doc: Doc): File =
        pdfFile(ctx, data, docTitle(ctx, data, doc), listOf(doc))

    /** selection: personId -> documents (in display order). */
    fun build(ctx: Context, data: AppData, selection: Map<String, List<Doc>>, format: ShareFormat): List<File> {
        clear(ctx)
        val stamp = java.time.LocalDate.now().toString()
        val nonEmpty = selection.filterValues { it.isNotEmpty() }
        return when (format) {
            ShareFormat.SINGLE_PDF -> listOf(
                pdfFile(ctx, data, safe(ctx.getString(R.string.export_all_name, stamp)), nonEmpty.values.flatten())
            )
            ShareFormat.MERGED_PER_PERSON -> nonEmpty.map { (pid, docs) ->
                pdfFile(ctx, data, safe(data.person(pid)?.fullName ?: "person"), docs)
            }
            ShareFormat.ZIP -> {
                val f = uniqueFile(ctx, safe(ctx.getString(R.string.export_all_name, stamp)) + ".zip")
                ZipOutputStream(FileOutputStream(f)).use { z ->
                    val used = mutableSetOf<String>()
                    nonEmpty.forEach { (pid, docs) ->
                        val folder = safe(data.person(pid)?.fullName ?: "person")
                        docs.forEach { doc ->
                            var entry = "$folder/${docTitle(ctx, data, doc)}.pdf"
                            var i = 2
                            while (!used.add(entry)) { entry = "$folder/${docTitle(ctx, data, doc)} ($i).pdf"; i++ }
                            z.putNextEntry(ZipEntry(entry))
                            writePdf(ctx, data, listOf(doc), z)
                            z.closeEntry()
                        }
                    }
                }
                listOf(f)
            }
        }
    }

    fun share(ctx: Context, files: List<File>) {
        if (files.isEmpty()) return
        val auth = ctx.packageName + ".fileprovider"
        val uris: List<Uri> = files.map { FileProvider.getUriForFile(ctx, auth, it) }
        val mime = if (files.all { it.name.endsWith(".pdf") }) "application/pdf" else "application/zip"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris[0])
                clipData = ClipData.newRawUri(files[0].name, uris[0])
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                val clip = ClipData.newRawUri(files[0].name, uris[0])
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                clipData = clip
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(intent, ctx.getString(R.string.share_via))
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    }
}
