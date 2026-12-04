package com.monetra.app.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.domain.model.isOutgoing
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Writes CSV / PDF reports into the app cache and hands them to the share sheet via FileProvider. */
@Singleton
class ExportManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: FinanceRepository
) {
    /**
     * Reports are generated on demand from Firestore and only exist as a TEMPORARY file in the app cache so the share
     * sheet can read them. They are never a data store: older files are removed on every export, on app start and on logout.
     */
    private fun dir(): File {
        val d = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val limit = System.currentTimeMillis() - TEMP_TTL_MS
        d.listFiles()?.filter { it.lastModified() < limit }?.forEach { it.delete() }
        return d
    }

    /** Deletes every temporary export file (called on app start and logout). */
    fun purge() { File(ctx.cacheDir, "exports").deleteRecursively() }

    private companion object { const val TEMP_TTL_MS = 10 * 60_000L }

    /** Quotes a CSV cell and neutralises spreadsheet formulas (=, +, -, @) typed into names or notes. */
    private fun csv(s: String): String {
        val safe = if (s.isNotEmpty() && s[0] in "=+-@\t\r") "'$s" else s
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    private suspend fun loadOrFail() = repo.getAllTransactions().also {
        if (it.isEmpty()) throw IllegalStateException("Belum ada transaksi untuk diekspor")
    }

    suspend fun exportCsv(): File = withContext(Dispatchers.IO) {
        val list = loadOrFail().sortedBy { it.dateMillis }
        val file = File(dir(), "monetra_transaksi_${DateUtils.formatStamp(System.currentTimeMillis())}.csv")
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")   // BOM so Excel opens UTF-8 correctly
            w.write("ID,Nama,Nominal,Kategori,Tipe,Tanggal,Waktu,Metode Pembayaran,Catatan\n")
            list.forEach {
                w.write(listOf(it.id.toString(), csv(it.name), it.amount.toLong().toString(), csv(it.categoryName ?: "-"),
                    TransactionType.from(it.type).label, DateUtils.formatDate(it.dateMillis), DateUtils.formatTime(it.dateMillis),
                    csv(it.paymentMethod), csv(it.note)).joinToString(",") + "\n")
            }
        }
        file
    }

    suspend fun exportPdf(): File = withContext(Dispatchers.IO) {
        val list = loadOrFail().sortedByDescending { it.dateMillis }
        val file = File(dir(), "monetra_laporan_${DateUtils.formatStamp(System.currentTimeMillis())}.pdf")
        val doc = PdfDocument()
        try {
            val title = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; color = Color.parseColor("#6750F5") }
            val head = Paint().apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = Color.parseColor("#171923") }
            val body = Paint().apply { textSize = 10f; color = Color.parseColor("#171923") }
            val muted = Paint().apply { textSize = 10f; color = Color.parseColor("#9297A5") }
            val pageW = 595; val pageH = 842; val margin = 40f
            var pageNo = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            var c = page.canvas
            var y = 60f
            c.drawText("Monetra - Laporan Keuangan", margin, y, title); y += 20f
            c.drawText("Dibuat: ${DateUtils.formatDate(System.currentTimeMillis())}  |  ${list.size} transaksi", margin, y, muted); y += 28f
            val income = list.filter { !it.isOutgoing }.sumOf { it.amount }
            val expense = list.filter { it.isOutgoing }.sumOf { it.amount }
            c.drawText("Total Pemasukan   : ${CurrencyFormatter.format(income)}", margin, y, head); y += 16f
            c.drawText("Total Pengeluaran : ${CurrencyFormatter.format(expense)}", margin, y, head); y += 16f
            c.drawText("Saldo             : ${CurrencyFormatter.format(income - expense)}", margin, y, head); y += 28f

            fun header(cv: android.graphics.Canvas, yy: Float) {
                cv.drawText("Tanggal", margin, yy, head); cv.drawText("Nama", margin + 90, yy, head)
                cv.drawText("Kategori", margin + 270, yy, head); cv.drawText("Nominal", margin + 390, yy, head)
            }
            header(c, y); y += 18f
            for (t in list) {
                if (y > pageH - 50) {
                    doc.finishPage(page); pageNo++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
                    c = page.canvas; y = 50f; header(c, y); y += 18f
                }
                c.drawText(DateUtils.formatDate(t.dateMillis), margin, y, muted)
                c.drawText(t.name.take(30), margin + 90, y, body)
                c.drawText((t.categoryName ?: "-").take(16), margin + 270, y, muted)
                body.color = Color.parseColor(if (t.isOutgoing) "#FF647C" else "#22C58B")
                c.drawText((if (t.isOutgoing) "-" else "+") + CurrencyFormatter.format(t.amount), margin + 390, y, body)
                body.color = Color.parseColor("#171923")
                y += 16f
            }
            doc.finishPage(page)
            file.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        file
    }

    /** Generates the report and opens the system share sheet. Throws a readable message on failure. */
    suspend fun exportAndShare(context: Context, pdf: Boolean) {
        val file = if (pdf) exportPdf() else exportCsv()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = if (pdf) "application/pdf" else "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)   // makes the read-permission grant reach the receiving app
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Bagikan laporan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
