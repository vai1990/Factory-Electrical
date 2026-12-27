package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PhotoStorage {
    const val MAX_PHOTOS = 10
    private const val MAX_DIMENSION = 1024
    private const val JPEG_QUALITY = 70

    private fun photosDir(context: Context): File {
        val dir = File(context.filesDir, "photos")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, "camera")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val tempFile = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return uri to tempFile
    }

    suspend fun compressAndSaveUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null
            compressBytesAndSave(context, rawBytes)
        }.getOrNull()
    }

    suspend fun compressAndSaveFile(context: Context, file: File): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@runCatching null
            val bytes = file.readBytes()
            val saved = compressBytesAndSave(context, bytes)
            file.delete()
            saved
        }.getOrNull()
    }

    private fun compressBytesAndSave(context: Context, rawBytes: ByteArray): String? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > MAX_DIMENSION * 2 ||
            boundsOpts.outHeight / sampleSize > MAX_DIMENSION * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return null

        val maxSide = maxOf(decoded.width, decoded.height)
        val scaled = if (maxSide > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / maxSide.toFloat()
            val matrix = Matrix().apply { postScale(scale, scale) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val outFile = File(photosDir(context), "img_${UUID.randomUUID().toString().take(12)}.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
        }
        scaled.recycle()
        return outFile.absolutePath
    }

    fun parsePaths(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val value = arr.optString(idx)
                value.takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    fun encodePaths(paths: List<String>): String {
        val arr = JSONArray()
        paths.distinct().take(MAX_PHOTOS).forEach { arr.put(it) }
        return arr.toString()
    }

    fun mergePaths(existingJson: String, incoming: List<String>): String {
        val combined = (parsePaths(existingJson) + incoming).distinct().take(MAX_PHOTOS)
        return encodePaths(combined)
    }

    fun encodeFileToBase64(path: String): String? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            val maxSide = maxOf(raw.width, raw.height)
            val scaled = if (maxSide > 640) {
                val scale = 640f / maxSide
                val m = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else raw
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
            scaled.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun saveBase64Photo(context: Context, keyName: String, base64: String): String? {
        return runCatching {
            val cleanName = keyName.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val file = File(photosDir(context), cleanName.ifBlank { "sync_${UUID.randomUUID()}.jpg" })
            if (file.exists()) return@runCatching file.absolutePath
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            file.writeBytes(bytes)
            file.absolutePath
        }.getOrNull()
    }
}
