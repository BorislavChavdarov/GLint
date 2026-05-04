package com.example.glint.data.local

import android.content.Context
import java.io.File

object ReceiptStore {
    private const val PREFS_NAME = "glint_receipts"

    fun getReceiptPath(context: Context, productKey: String): String? {
        if (productKey.isBlank()) return null
        val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(productKey, null) ?: return null
        val file = File(path)
        return if (file.exists()) path else {
            // Clean up stale references pointing to deleted files
            deleteReceipt(context, productKey)
            null
        }
    }

    fun saveReceiptPath(context: Context, productKey: String, path: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(productKey, path).apply()
    }

    fun deleteReceipt(context: Context, productKey: String) {
        val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(productKey, null)
        path?.let { File(it).delete() }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(productKey).apply()
    }

    /** Creates a new empty File in app-private storage to hold the photo. */
    fun createReceiptFile(context: Context, productKey: String): File {
        val receiptsDir = File(context.filesDir, "receipts").also { it.mkdirs() }
        val safeName = productKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(60)
        return File(receiptsDir, "receipt_${safeName}_${System.currentTimeMillis()}.jpg")
    }
}

