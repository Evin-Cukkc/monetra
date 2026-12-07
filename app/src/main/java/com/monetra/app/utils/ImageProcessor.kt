package com.monetra.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.monetra.app.data.remote.AppException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/** Turns a picked image into a small upright JPEG entirely in memory (no file is written to the device). */
@Singleton
class ImageProcessor @Inject constructor(@ApplicationContext private val ctx: Context) {

    suspend fun toJpeg(uri: Uri, maxSide: Int = 384, quality: Int = 80, maxBytes: Int = 90_000): ByteArray = withContext(Dispatchers.Default) {
        try {
            process(uri, maxSide, quality, maxBytes)
        } catch (e: AppException) {
            throw e
        } catch (e: SecurityException) {
            throw AppException("Tidak ada izin untuk membaca foto ini. Coba pilih foto lain.", e)
        } catch (e: IOException) {
            throw AppException("Foto tidak dapat dibaca.", e)
        } catch (e: OutOfMemoryError) {
            throw AppException("Foto terlalu besar untuk diproses. Coba pilih foto lain.")
        }
    }

    private fun process(uri: Uri, maxSide: Int, quality: Int, maxBytes: Int): ByteArray {
        val resolver = ctx.contentResolver

        // 1) Read only the dimensions. NOTE: with inJustDecodeBounds = true, decodeStream() ALWAYS returns null
        //    by design - the size is delivered through the Options object - so its return value must not be
        //    used to decide whether the image could be read.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val opened = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds); true } ?: false
        if (!opened) throw AppException("Foto tidak dapat dibaca.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw AppException("File yang dipilih bukan gambar yang valid.")

        // 2) Decode a downsampled bitmap.
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw AppException("Foto tidak dapat dibaca.")

        // 3) Read the EXIF orientation (best effort) and rotate / scale.
        val orientation = resolver.openInputStream(uri)?.use {
            runCatching { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }.getOrNull()
        } ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
            }
            val scale = maxSide.toFloat() / max(decoded.width, decoded.height)
            if (scale < 1f) postScale(scale, scale)
        }
        val out = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        // 4) Compress; lower the quality step by step until the result fits [maxBytes] (the photo lives in Firestore).
        var q = quality
        while (true) {
            val bytes = ByteArrayOutputStream().use { bos -> out.compress(Bitmap.CompressFormat.JPEG, q, bos); bos.toByteArray() }
            if (bytes.size <= maxBytes || q <= 40) return bytes
            q -= 10
        }
    }
}
