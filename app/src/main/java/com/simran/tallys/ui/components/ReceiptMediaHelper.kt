package com.simran.tallys.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ReceiptMediaHelper {
    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /** Copies & compresses an image URI into app-private receipts storage, returning its path. */
    fun saveCompressedReceipt(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            saveBitmap(context, bitmap)
        }.getOrNull()
    }

    fun saveBitmap(context: Context, bitmap: Bitmap): String? {
        return runCatching {
            val maxSide = 1280
            val w = bitmap.width
            val h = bitmap.height
            val longest = maxOf(w, h)
            val scaled = if (longest > maxSide && longest > 0) {
                val ratio = maxSide.toFloat() / longest
                Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt(), (h * ratio).toInt(), true)
            } else bitmap

            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 74, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    fun queryRecentPhotoUris(context: Context, limit: Int = 20): List<Uri> {
        val uris = mutableListOf<Uri>()
        runCatching {
            val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                var count = 0
                while (c.moveToNext() && count < limit) {
                    val id = c.getLong(idCol)
                    uris.add(Uri.withAppendedPath(collection, id.toString()))
                    count++
                }
            }
        }
        return uris
    }
}
