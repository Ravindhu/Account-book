package com.example.ledgerapp.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlin.math.max

/**
 * Photos attached to money-in and money-out entries. Each photo is copied into the app's
 * private storage, rotated upright, scaled down and saved as JPEG. The database keeps only
 * the file name. Photos stay on this device (decision D-010).
 */
object EntryPhotos {
    const val MAX_PER_ENTRY = 10

    /** Longest side, in pixels, kept after import. Images are decoded at a reduced size first, so this is approximate. */
    private const val MAX_SIDE_PX = 1600

    private fun dirFor(context: Context, transactionId: String): File =
        File(context.filesDir, "attachments/$transactionId")

    fun fileOf(context: Context, transactionId: String, fileName: String): File =
        File(dirFor(context, transactionId), fileName)

    /** Copies one picked image into app storage and returns the new file name. Throws [IOException] if it is not a readable image. */
    fun importPhoto(context: Context, uri: Uri, transactionId: String): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("That file is not a readable image.")

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE_PX) sample *= 2
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
            ?: throw IOException("Could not read the photo.")

        val rotation = resolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val upright = if (rotation == 0f) decoded else {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also { decoded.recycle() }
        }

        val dir = dirFor(context, transactionId).apply { mkdirs() }
        val name = UUID.randomUUID().toString() + ".jpg"
        try {
            FileOutputStream(File(dir, name)).use { out ->
                if (!upright.compress(Bitmap.CompressFormat.JPEG, 85, out)) throw IOException("Could not save the photo.")
            }
        } finally {
            upright.recycle()
        }
        return name
    }

    fun delete(context: Context, transactionId: String, fileName: String) {
        fileOf(context, transactionId, fileName).delete()
    }
}
