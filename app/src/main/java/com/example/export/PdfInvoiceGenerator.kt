package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.ProjectDocument
import com.example.data.SiteNoteDocument
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

object PdfInvoiceGenerator {

    fun buildShareReportText(
        project: ProjectDocument,
        notes: List<SiteNoteDocument>,
        fallbackCurrency: String
    ): String {
        val rooms = project.parsedRooms()
        val openings = project.parsedOpenings()
        val materials = project.parsedMaterials()
        val currency = project.currency.ifBlank { fallbackCurrency }
        val fmt = NumberFormat.getNumberInstance(Locale.US)

        return buildString {
            appendLine("📄 كشف كميات / مشروع: ${project.name}")
            appendLine("📅 التاريخ: ${project.dateLabel}")
            appendLine("══════════════════")
            if (rooms.isNotEmpty()) {
                appendLine("📐 تفاصيل الذرعة:")
                rooms.forEach { r ->
                    val desc = if (r.type == "غرفة") {
                        "غرفة (${r.length}×${r.width}) ارتفاع ${r.height}"
                    } else {
                        "جدار (${r.length}×${r.width})"
                    }
                    val cnt = if (r.count > 1) " (×${r.count})" else ""
                    appendLine("▫️ $desc$cnt = ${String.format(Locale.US, "%.2f", r.area)} m²")
                }
                if (openings.isNotEmpty()) {
                    appendLine("🔻 خصومات الفتحات:")
                    openings.forEach { o ->
                        val cnt = if (o.count > 1) " ×${o.count}" else ""
                        appendLine("   - فتحة ${o.width}×${o.height}$cnt (-${String.format(Locale.US, "%.2f", o.area)} m²)")
                    }
                }
                appendLine("✅ الصافي النهائي: ${String.format(Locale.US, "%.2f", project.netArea)} m²")
                if (project.totalCost > 0.0) {
                    appendLine("💰 الكلفة الإجمالية: ${fmt.format(project.totalCost.toLong())} $currency")
                }
                appendLine()
            }
            if (materials.isNotEmpty()) {
                appendLine("🧱 المواد المقدرة:")
                materials.values.forEach { m ->
                    appendLine("🔸 ${m.title}: ${m.summary}")
                }
                appendLine()
            }
            val textNotes = notes.filter { it.type == "text" && it.content.isNotBlank() }
            if (textNotes.isNotEmpty()) {
                appendLine("📝 ملاحظات الموقع:")
                textNotes.forEach { n ->
                    appendLine("- ${n.content}")
                }
            }
            appendLine("— WADE PRO")
        }
    }

    fun shareReport(context: Context, project: ProjectDocument, notes: List<SiteNoteDocument>, currency: String) {
        val report = buildShareReportText(project, notes, currency)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "كشف كميات - ${project.name}")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "مشاركة تقرير المشروع"))
        } catch (_: Exception) {
        }
    }

    fun printOrSavePdf(context: Context, project: ProjectDocument, fallbackCurrency: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "WadePro_${project.name.take(30)}"

        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = createPdfDocument(project, fallbackCurrency)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    pdf.close()
                }
            }
        }, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }

    fun sharePdfFile(context: Context, project: ProjectDocument, fallbackCurrency: String) {
        try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val file = File(dir, "wade_invoice_${System.currentTimeMillis()}.pdf")
            val pdf = createPdfDocument(project, fallbackCurrency)
            try {
                FileOutputStream(file).use { pdf.writeTo(it) }
            } finally {
                pdf.close()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة فاتورة PDF"))
        } catch (_: Exception) {
        }
    }

    private fun createPdfDocument(project: ProjectDocument, fallbackCurrency: String): PdfDocument {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val rightX = pageWidth - 40f
        val leftX = 40f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B82F6")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }
        val bodyBoldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 13f
            textAlign = Paint.Align.LEFT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }

        var pageNumber = 1
        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = currentPage.canvas
        var y = 55f

        fun finishCurrentPageFooter() {
            val footerY = pageHeight - 40f
            canvas.drawLine(leftX, footerY - 16f, rightX, footerY - 16f, linePaint)
            canvas.drawText("التوقيع: ......................", rightX, footerY, bodyRight)
            canvas.drawText("Wade Pro App — صفحة $pageNumber", leftX, footerY, bodyLeft)
            pdf.finishPage(currentPage)
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 75f) {
                finishCurrentPageFooter()
                pageNumber++
                currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = currentPage.canvas
                y = 55f
            }
        }

        canvas.drawText("فاتورة / كشف كميات هندسي", pageWidth / 2f, y, titlePaint)
        y += 20f
        canvas.drawText("WADE PRO ENGINEERING", pageWidth / 2f, y, subPaint)
        y += 14f
        canvas.drawLine(leftX, y, rightX, y, Paint().apply { color = Color.parseColor("#3B82F6"); strokeWidth = 2.5f })
        y += 26f

        canvas.drawText("العميل / المشروع: ${project.name}", rightX, y, bodyBoldRight)
        canvas.drawText("التاريخ: ${project.dateLabel}", leftX, y, bodyLeft)
        y += 28f

        val rooms = project.parsedRooms()
        val openings = project.parsedOpenings()
        val materials = project.parsedMaterials()
        val currency = project.currency.ifBlank { fallbackCurrency }
        val fmt = NumberFormat.getNumberInstance(Locale.US)

        if (rooms.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawRect(leftX, y - 16f, rightX, y + 10f, headerBg)
            canvas.drawText("البيان والأبعاد", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText("المساحة", leftX + 8f, y + 2f, bodyLeft.apply { typeface = Typeface.DEFAULT_BOLD })
            bodyLeft.typeface = Typeface.DEFAULT
            y += 26f

            rooms.forEach { r ->
                ensureSpace(28f)
                val desc = if (r.type == "غرفة") {
                    "غرفة (${r.length} × ${r.width}) ارتفاع ${r.height}"
                } else {
                    "جدار (${r.length} × ${r.width})"
                }
                val cnt = if (r.count > 1) " (×${r.count})" else ""
                canvas.drawText("$desc$cnt", rightX - 6f, y, bodyRight)
                canvas.drawText("${String.format(Locale.US, "%.2f", r.area)} m²", leftX + 6f, y, bodyLeft)
                y += 18f
                canvas.drawLine(leftX, y - 6f, rightX, y - 6f, linePaint)
                y += 8f
            }

            openings.forEach { o ->
                ensureSpace(26f)
                val redPaint = Paint(bodyRight).apply { color = Color.parseColor("#DC2626") }
                val redLeft = Paint(bodyLeft).apply { color = Color.parseColor("#DC2626") }
                val cnt = if (o.count > 1) " ×${o.count}" else ""
                canvas.drawText("خصم فتحة (${o.width} × ${o.height})$cnt", rightX - 6f, y, redPaint)
                canvas.drawText("-${String.format(Locale.US, "%.2f", o.area)} m²", leftX + 6f, y, redLeft)
                y += 22f
            }

            ensureSpace(36f)
            y += 6f
            canvas.drawRect(leftX, y - 16f, rightX, y + 12f, Paint().apply { color = Color.parseColor("#DCFCE7") })
            canvas.drawText("الصافي الإجمالي للمساحة", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText(
                "${String.format(Locale.US, "%.2f", project.netArea)} m²",
                leftX + 8f,
                y + 2f,
                Paint(bodyLeft).apply {
                    color = Color.parseColor("#15803D")
                    typeface = Typeface.DEFAULT_BOLD
                }
            )
            y += 28f

            if (project.totalCost > 0.0) {
                ensureSpace(36f)
                canvas.drawRect(leftX, y - 16f, rightX, y + 12f, Paint().apply { color = Color.parseColor("#FEF3C7") })
                canvas.drawText("الكلفة الإجمالية للذرعة", rightX - 8f, y + 2f, bodyBoldRight)
                canvas.drawText(
                    "${fmt.format(project.totalCost.toLong())} $currency",
                    leftX + 8f,
                    y + 2f,
                    Paint(bodyLeft).apply {
                        color = Color.parseColor("#B45309")
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
                y += 32f
            }
        }

        if (materials.isNotEmpty()) {
            ensureSpace(45f)
            canvas.drawRect(leftX, y - 16f, rightX, y + 10f, headerBg)
            canvas.drawText("المواد والتجهيزات المقدرة", rightX - 8f, y + 2f, bodyBoldRight)
            y += 26f

            materials.values.forEach { m ->
                ensureSpace(26f)
                canvas.drawText("${m.title}: ${m.summary}", rightX - 6f, y, bodyRight)
                y += 22f
            }
        }

        finishCurrentPageFooter()
        return pdf
    }
}
