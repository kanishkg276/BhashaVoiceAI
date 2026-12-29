package com.bhashavoiceai.share

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Shares exported documents via Android's native share intent (WhatsApp, Gmail, Bluetooth, etc.).
 */
class DocumentSharer(private val context: Context) {
    private val authority = "${context.packageName}.fileprovider"

    fun shareFile(activity: Activity, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET)
        }
        activity.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareText(activity: Activity, text: String, subject: String?, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET)
        }
        activity.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun getFileUri(file: File): Uri = FileProvider.getUriForFile(context, authority, file)
}
