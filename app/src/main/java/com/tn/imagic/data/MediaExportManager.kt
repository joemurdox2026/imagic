package com.tn.imagic.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

/**
 * Handles Scoped Storage exports (MediaStore), safe image loading with size limits,
 * and strict cleanup of temporary files in cacheDir.
 */
object MediaExportManager {

    private const val MAX_DECODE_DIMENSION = 1440

    suspend fun loadSafeBitmapFromUri(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }

                var sampleSize = 1
                val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                while (longest / sampleSize > MAX_DECODE_DIMENSION) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }.getOrNull()
        }

    suspend fun saveImagePng(context: Context, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            val fileName = "Imagic_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/Imagic"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(Exception("Gagal membuat entri MediaStore."))

            try {
                resolver.openOutputStream(uri)?.use { out: OutputStream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("Gagal mengompres PNG.")
                    }
                } ?: throw IllegalStateException("Stream output tidak tersedia.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success("Gambar tersimpan di Galeri (Pictures/Imagic/$fileName)")
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                Result.failure(Exception("Gagal menyimpan gambar ke Galeri."))
            }
        }

    suspend fun saveVideoFile(context: Context, tempMp4: File): Result<String> =
        withContext(Dispatchers.IO) {
            val fileName = "Imagic_Motion_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/Imagic"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(Exception("Gagal membuat entri video."))

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempMp4).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Stream video tidak tersedia.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success("Short movie tersimpan di Movies/Imagic/$fileName")
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                Result.failure(Exception("Gagal menyimpan short movie ke Galeri."))
            } finally {
                if (tempMp4.exists()) {
                    tempMp4.delete()
                }
            }
        }

    fun cleanupTempFiles(context: Context) {
        runCatching {
            val cacheDir = context.cacheDir ?: return
            cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("imagic_tmp_")) {
                    file.delete()
                }
            }
        }
    }
}
