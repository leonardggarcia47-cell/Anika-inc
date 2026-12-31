package com.example.androidtools

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.CalendarContract
import android.webkit.WebView
import androidx.core.app.NotificationManagerCompat
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream

data class GoogleAndroidCapabilities(
    val googlePlayServicesAvailable: Boolean,
    val googlePlayServicesVersion: String,
    val webViewVersion: String,
    val printFrameworkAvailable: Boolean,
    val hasHardwareKeystoreOrBiometricFeature: Boolean,
    val hasCameraFeature: Boolean,
    val supportedAbis: String,
    val darkModeActive: Boolean,
    val fontScale: Float,
    val notificationsEnabled: Boolean,
    val extraPermissionsRequired: Int,
)

object AndroidDocumentExportHelper {

    private const val PAGE_WIDTH_PT = 612 // US Letter 8.5"
    private const val PAGE_HEIGHT_PT = 792 // US Letter 11"
    private const val MARGIN_PT = 44f
    private const val LINE_HEIGHT_PT = 13f

    /**
     * Collects real Google & Android platform capability signals with ZERO extra permissions.
     */
    fun collectGoogleAndroidCapabilities(context: Context): GoogleAndroidCapabilities {
        val pm = context.packageManager
        val gmsInfo = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo("com.google.android.gms", 0)
        }.getOrNull()

        val webViewVersion = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WebView.getCurrentWebViewPackage()?.versionName ?: "Unavailable"
            } else {
                "Pre-Oreo"
            }
        }.getOrDefault("Unavailable")

        val hasPrint = context.getSystemService(Context.PRINT_SERVICE) is PrintManager
        val hasBio = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_FACE))
        val hasCam = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val nightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        return GoogleAndroidCapabilities(
            googlePlayServicesAvailable = gmsInfo != null,
            googlePlayServicesVersion = gmsInfo?.versionName ?: "Not detected",
            webViewVersion = webViewVersion,
            printFrameworkAvailable = hasPrint,
            hasHardwareKeystoreOrBiometricFeature = hasBio,
            hasCameraFeature = hasCam,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "Unknown" },
            darkModeActive = nightMode,
            fontScale = context.resources.configuration.fontScale,
            notificationsEnabled = runCatching {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }.getOrDefault(false),
            extraPermissionsRequired = 0,
        )
    }

    /**
     * Generates a real multi-page US-Letter PDF document in memory using Android's built-in PdfDocument API,
     * falling back to a spec-compliant pure-Kotlin PDF 1.4 writer if native PdfDocument is unavailable (e.g., JVM unit tests).
     */
    fun renderTextToPdfBytes(
        title: String,
        bodyText: String,
        footerHash: String? = null,
    ): ByteArray {
        val wrappedLines = wrapLines(bodyText, 84)
        return runCatching {
            renderWithAndroidPdfDocument(title, wrappedLines, footerHash)
        }.getOrElse {
            renderPurePdf14Bytes(title, wrappedLines, footerHash)
        }
    }

    private fun wrapLines(bodyText: String, maxLineChars: Int): List<String> {
        val out = mutableListOf<String>()
        bodyText.replace("\r\n", "\n").split("\n").forEach { rawLine ->
            if (rawLine.length <= maxLineChars) {
                out.add(rawLine)
            } else {
                var remaining = rawLine
                while (remaining.length > maxLineChars) {
                    val breakIdx = remaining.lastIndexOf(' ', maxLineChars).takeIf { it > 20 } ?: maxLineChars
                    out.add(remaining.substring(0, breakIdx))
                    remaining = remaining.substring(breakIdx).trimStart()
                }
                if (remaining.isNotEmpty()) out.add(remaining)
            }
        }
        return if (out.isEmpty()) listOf("(Empty document)") else out
    }

    private fun renderWithAndroidPdfDocument(
        title: String,
        wrappedLines: List<String>,
        footerHash: String?,
    ): ByteArray {
        val pdf = PdfDocument()
        try {
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 42, 74)
                textSize = 13f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 9.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

            val startY = 82f
            val usableHeight = PAGE_HEIGHT_PT - startY - 56f
            val linesPerPage = (usableHeight / LINE_HEIGHT_PT).toInt().coerceAtLeast(10)
            val totalPages = ((wrappedLines.size + linesPerPage - 1) / linesPerPage).coerceAtLeast(1)

            for (pageIndex in 0 until totalPages) {
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageIndex + 1).create()
                val page = pdf.startPage(info)
                val canvas = page.canvas

                canvas.drawText(title.take(66), MARGIN_PT, MARGIN_PT + 10f, headerPaint)
                canvas.drawLine(MARGIN_PT, MARGIN_PT + 18f, PAGE_WIDTH_PT - MARGIN_PT, MARGIN_PT + 18f, footerPaint)

                var y = startY
                val from = pageIndex * linesPerPage
                val to = (from + linesPerPage).coerceAtMost(wrappedLines.size)
                for (i in from until to) {
                    canvas.drawText(wrappedLines[i], MARGIN_PT, y, bodyPaint)
                    y += LINE_HEIGHT_PT
                }

                canvas.drawLine(MARGIN_PT, PAGE_HEIGHT_PT - 40f, PAGE_WIDTH_PT - MARGIN_PT, PAGE_HEIGHT_PT - 40f, footerPaint)
                val footerLeft = if (!footerHash.isNullOrBlank()) {
                    "SHA-256: ${footerHash.take(32)}…"
                } else {
                    "ANIKA Android Suite — Draft for Review"
                }
                canvas.drawText(footerLeft, MARGIN_PT, PAGE_HEIGHT_PT - 24f, footerPaint)
                canvas.drawText("Page ${pageIndex + 1} of $totalPages", PAGE_WIDTH_PT - MARGIN_PT - 58f, PAGE_HEIGHT_PT - 24f, footerPaint)

                pdf.finishPage(page)
            }

            return ByteArrayOutputStream().use { baos ->
                pdf.writeTo(baos)
                baos.toByteArray()
            }
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun escapePdfLiteral(text: String): String =
        text.map { ch ->
            when {
                ch == '\\' -> "\\\\"
                ch == '(' -> "\\("
                ch == ')' -> "\\)"
                ch.code in 32..126 -> ch.toString()
                else -> " "
            }
        }.joinToString("")

    private fun renderPurePdf14Bytes(
        title: String,
        wrappedLines: List<String>,
        footerHash: String?,
    ): ByteArray {
        val linesPerPage = 48
        val pages = wrappedLines.chunked(linesPerPage).ifEmpty { listOf(listOf("(Empty)")) }
        val objects = mutableListOf<String>()

        // Obj 1: Catalog, Obj 2: Pages, Obj 3: Font (Courier)
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        val pageObjIds = pages.indices.map { 4 + it * 2 }
        objects.add("2 0 obj\n<< /Type /Pages /Kids [${pageObjIds.joinToString(" ") { "$it 0 R" }}] /Count ${pages.size} >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n")

        pages.forEachIndexed { idx, lines ->
            val pageId = 4 + idx * 2
            val contentId = pageId + 1
            val footerLeft = if (!footerHash.isNullOrBlank()) "SHA-256: ${footerHash.take(32)}..." else "ANIKA Android Suite - Draft"
            val stream = buildString {
                appendLine("BT")
                appendLine("/F1 11 Tf")
                appendLine("44 748 Td")
                appendLine("(${escapePdfLiteral(title.take(66))}) Tj")
                appendLine("/F1 8.5 Tf")
                appendLine("0 -22 Td")
                appendLine("12 TL")
                lines.forEach { l -> appendLine("(${escapePdfLiteral(l)}) Tj T*") }
                appendLine("ET")
                appendLine("BT /F1 7.5 Tf 44 28 Td (${escapePdfLiteral("$footerLeft   |   Page ${idx + 1} of ${pages.size}")}) Tj ET")
            }
            val streamBytes = stream.toByteArray(Charsets.US_ASCII)
            objects.add("$pageId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH_PT $PAGE_HEIGHT_PT] /Resources << /Font << /F1 3 0 R >> >> /Contents $contentId 0 R >>\nendobj\n")
            objects.add("$contentId 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${stream}endstream\nendobj\n")
        }

        val out = ByteArrayOutputStream()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        writeAscii("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(out.size())
            writeAscii(obj)
        }
        val xrefOffset = out.size()
        writeAscii("xref\n0 ${objects.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..objects.size) {
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        return out.toByteArray()
    }

    /**
     * Launches Android's native Print / Save-as-PDF dialog (zero extra permissions).
     */
    fun printOrSavePdf(
        context: Context,
        jobName: String,
        title: String,
        bodyText: String,
        footerHash: String? = null,
    ): Boolean {
        val printManager = (context as? Activity)?.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false

        val pdfBytes = runCatching { renderTextToPdfBytes(title, bodyText, footerHash) }.getOrNull() ?: return false

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                if (destination == null || cancellationSignal?.isCanceled == true) {
                    callback?.onWriteCancelled()
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        out.write(pdfBytes)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback?.onWriteFailed(err.message)
                }
            }
        }
        return runCatching {
            printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.NA_LETTER).build())
            true
        }.getOrDefault(false)
    }

    /**
     * Zero-permission Google Calendar / Android Calendar event handoff intent for computed court deadlines.
     */
    fun createDeadlineCalendarIntent(
        title: String,
        description: String,
        dueEpochMs: Long,
    ): Intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.Events.DESCRIPTION, description)
        putExtra(CalendarContract.Events.ALL_DAY, true)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, dueEpochMs)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, dueEpochMs + 86_400_000L)
    }
}
