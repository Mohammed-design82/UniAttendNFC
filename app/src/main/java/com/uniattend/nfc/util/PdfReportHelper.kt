package com.uniattend.nfc.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

object PdfReportHelper {

    fun generateAttendancePdf(
        context: Context,
        fileName: String,
        title: String,
        metaLines: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>,
        isRtl: Boolean
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)

        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 28f
        val contentWidth = pageWidth - margin * 2

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C81")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 10.5f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0F4C81")
            style = Paint.Style.FILL
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 9f
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val stripePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }

        fun drawTextAligned(text: String, paint: TextPaint, x: Float, width: Float, topY: Float): Float {
            val alignment = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
                .setAlignment(alignment)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(x, topY)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        // Title
        y += drawTextAligned(title, titlePaint, margin, contentWidth, y) + 8f

        // Metadata box
        for ((k, v) in metaLines) {
            val line = "$k: $v"
            y += drawTextAligned(line, metaPaint, margin, contentWidth, y) + 4f
        }
        y += 8f

        val colCount = headers.size.coerceAtLeast(1)
        val colWeights = List(colCount) { idx ->
            when (idx) {
                0 -> 0.55f
                1 -> 1.15f
                2 -> 1.85f
                else -> 1.0f
            }
        }
        val totalWeight = colWeights.sum()
        val colWidths = colWeights.map { (it / totalWeight) * contentWidth }

        fun drawTableRow(cells: List<String>, isHeader: Boolean, rowIndex: Int) {
            val rowHeight = 24f
            if (y + rowHeight > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
                drawTableRow(headers, isHeader = true, rowIndex = 0)
            }

            if (isHeader) {
                canvas.drawRect(margin, y, margin + contentWidth, y + rowHeight, headerBgPaint)
            } else if (rowIndex % 2 == 1) {
                canvas.drawRect(margin, y, margin + contentWidth, y + rowHeight, stripePaint)
            }

            var x = if (isRtl) margin + contentWidth else margin
            for (i in 0 until colCount) {
                val w = colWidths[i]
                val cellX = if (isRtl) x - w else x
                canvas.drawRect(cellX, y, cellX + w, y + rowHeight, borderPaint)
                val text = cells.getOrElse(i) { "" }
                val paint = if (isHeader) headerTextPaint else cellTextPaint
                drawTextAligned(text, paint, cellX + 3f, w - 6f, y + 6f)
                x = if (isRtl) cellX else x + w
            }
            y += rowHeight
        }

        drawTableRow(headers, isHeader = true, rowIndex = 0)
        rows.forEachIndexed { idx, row ->
            drawTableRow(row, isHeader = false, rowIndex = idx)
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
