package com.notesheet.app.print

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PrintedPdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.ceil

/**
 * Renders the sheet's columns/rows as a paginated PDF table.
 * Handed to Android's PrintManager, which lets the user either send it
 * to a physical printer or choose "Save as PDF" to export a file.
 */
class GridPrintAdapter(
    private val context: Context,
    private val sheetName: String,
    private val columns: List<String>,
    private val rows: List<List<String>>
) : PrintDocumentAdapter() {

    private var pdfDocument: PrintedPdfDocument? = null
    private val rowsPerPage = 32

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        pdfDocument = PrintedPdfDocument(context, newAttributes)

        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val totalPages = maxOf(1, ceil(rows.size / rowsPerPage.toDouble()).toInt())
        val info = PrintDocumentInfo.Builder("$sheetName.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val doc = pdfDocument ?: return
        val totalPages = maxOf(1, ceil(rows.size / rowsPerPage.toDouble()).toInt())

        for (pageIndex in 0 until totalPages) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                doc.close()
                pdfDocument = null
                return
            }
            val page = doc.startPage(pageIndex)
            drawPage(page.canvas, pageIndex)
            doc.finishPage(page)
        }

        try {
            doc.writeTo(FileOutputStream(destination.fileDescriptor))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
            return
        } finally {
            doc.close()
            pdfDocument = null
        }

        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
    }

    private fun drawPage(canvas: Canvas, pageIndex: Int) {
        val cellPaint = Paint().apply {
            textSize = 10f
            color = Color.BLACK
            isAntiAlias = true
        }
        val headerPaint = Paint(cellPaint).apply { isFakeBoldText = true }
        val titlePaint = Paint(cellPaint).apply { textSize = 16f; isFakeBoldText = true }
        val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        val marginLeft = 24f
        val marginTop = 50f
        val colCount = columns.size.coerceAtLeast(1)
        val usableWidth = canvas.width - 2 * marginLeft
        val colWidth = usableWidth / colCount
        val rowHeight = 22f

        canvas.drawText(sheetName, marginLeft, 28f, titlePaint)
        canvas.drawText("Page ${pageIndex + 1}", canvas.width - 120f, 28f, cellPaint)

        var y = marginTop
        columns.forEachIndexed { i, colName ->
            canvas.drawText(truncate(colName), marginLeft + i * colWidth + 4, y, headerPaint)
        }
        y += 6f
        canvas.drawLine(marginLeft, y, marginLeft + usableWidth, y, linePaint)
        y += rowHeight

        val start = pageIndex * rowsPerPage
        val end = minOf(start + rowsPerPage, rows.size)
        for (r in start until end) {
            val rowData = rows[r]
            rowData.forEachIndexed { i, cellVal ->
                if (i < colCount) {
                    canvas.drawText(truncate(cellVal), marginLeft + i * colWidth + 4, y, cellPaint)
                }
            }
            canvas.drawLine(marginLeft, y + 6f, marginLeft + usableWidth, y + 6f, linePaint)
            y += rowHeight
        }
    }

    private fun truncate(text: String): String = if (text.length > 22) text.take(22) + "…" else text
}
