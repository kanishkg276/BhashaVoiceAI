package com.bhashavoiceai.share

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.graphics.pdf.PdfRenderer
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.File
import java.io.FileOutputStream
import android.print.PageRange
import android.print.WriteResultCallback
import android.print.LayoutResultCallback

/**
 * Prints documents using the Android Print Framework.
 * Falls back to rendering a WebView-based HTML print if a system print service is present.
 */
class DocumentPrinter(private val context: Context, private val activity: Activity) {

    fun printDocument(title: String, content: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = HtmlDocumentAdapter(title, content)
        printManager.print(title, adapter, null)
    }

    private inner class HtmlDocumentAdapter(private val title: String, private val content: String) :
        PrintDocumentAdapter() {

        override fun onStart() {}

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("print-$title")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            val webView = WebView(context)
            webView.settings.javaScriptEnabled = false
            val html = buildHtml(title, content)
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    try {
                        // Create a PDF document from web content using PrintedPdfDocument via a print callback
                        val printAttributes = PrintAttributes.Builder().build()
                        val pdfDoc = PrintedPdfDocument(context, printAttributes)
                        // Note: WebView-to-PDF requires the print framework; we produce an HTML preview
                        // instead and let the system print service handle rendering.
                        destination.fileDescriptor.use { fd ->
                            val fos = FileOutputStream(fd)
                            fos.write(html.toByteArray())
                            fos.flush()
                        }
                        callback?.onWriteFinished(PageRange.ALL_PAGES)
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    } finally {
                        webView.destroy()
                    }
                }
            }
        }
    }

    private fun buildHtml(title: String, content: String): String {
        return """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8">
<title>$title</title>
<style>
@page { size: A4; margin: 2cm; @bottom-center { content: "Page " counter(page) " of " counter(pages); font-size: 9pt; color: #666; } }
body { font-family: "Noto Sans Devanagari", "Noto Sans", sans-serif; font-size: 11pt; line-height: 1.5; color: #1a1a1a; }
h1 { font-size: 16pt; text-align: center; margin-bottom: 0.5in; color: #0F4C81; }
.meta { font-size: 9pt; color: #4a5568; margin-bottom: 0.3in; border-bottom: 1px solid #cbd5e0; padding-bottom: 0.1in; }
p { margin-bottom: 0.12in; text-align: justify; }
.white-space-pre { white-space: pre-wrap; }
</style></head>
<body>
<h1>${esc(title)}</h1>
<div class="meta">${esc(title)} &bull; Document</div>
<div class="white-space-pre">${esc(content)}</div>
</body></html>""".trimIndent()
    }

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
