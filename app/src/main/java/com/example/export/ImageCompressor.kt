package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageCompressor {
    private const val MAX_DIM = 720
    private const val MAX_BASE64_LEN = 320_000

    suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("تعذر قراءة الصورة"))
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext Result.failure(IllegalArgumentException("ملف الصورة غير صالح"))
            compressBitmapToBase64(decoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun compressBitmapToBase64(bitmap: Bitmap, rotationDegrees: Int = 0): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val oriented = if (rotationDegrees != 0) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                } else {
                    bitmap
                }

                val maxSide = maxOf(oriented.width, oriented.height)
                val scaled = if (maxSide > MAX_DIM) {
                    val scale = MAX_DIM.toFloat() / maxSide.toFloat()
                    Bitmap.createScaledBitmap(
                        oriented,
                        (oriented.width * scale).toInt().coerceAtLeast(1),
                        (oriented.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    oriented
                }

                var quality = 70
                var encoded = ""
                while (quality >= 25) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= MAX_BASE64_LEN) break
                    quality -= 15
                }
                if (encoded.length > MAX_BASE64_LEN) {
                    return@withContext Result.failure(IllegalStateException("الصورة كبيرة جداً بعد الضغط"))
                }
                Result.success(encoded)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
