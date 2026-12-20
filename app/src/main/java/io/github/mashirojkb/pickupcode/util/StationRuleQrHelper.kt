package io.github.mashirojkb.pickupcode.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 纯本地离线规则二维码生成与图库解码工具（零网络、零相机/存储权限）
 */
object StationRuleQrHelper {

    fun encodeTextToMatrix(text: String, sizePx: Int = 512): Array<BooleanArray>? {
        if (text.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val w = bitMatrix.width
            val h = bitMatrix.height
            Array(h) { y -> BooleanArray(w) { x -> bitMatrix[x, y] } }
        }.getOrNull()
    }

    fun decodeFromMatrix(matrix: Array<BooleanArray>): String? {
        if (matrix.isEmpty() || matrix[0].isEmpty()) return null
        val h = matrix.size
        val w = matrix[0].size
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = matrix[y]
            for (x in 0 until w) {
                pixels[y * w + x] = if (row[x]) Color.BLACK else Color.WHITE
            }
        }
        return decodePixels(pixels, w, h)
    }

    fun encodeRuleTokenToBitmap(token: String, sizePx: Int = 640): Bitmap? {
        val matrix = encodeTextToMatrix(token, sizePx) ?: return null
        val h = matrix.size
        val w = matrix[0].size
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = matrix[y]
            for (x in 0 until w) {
                pixels[y * w + x] = if (row[x]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun decodePixels(pixels: IntArray, width: Int, height: Int): String? {
        return runCatching {
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.CHARACTER_SET to "UTF-8",
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
            )
            MultiFormatReader().decode(binaryBitmap, hints).text
        }.getOrNull()
    }

    suspend fun decodeRuleTokenFromUri(context: Context, imageUri: Uri): String? =
        withContext(Dispatchers.Default) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, imageUri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = max(info.size.width, info.size.height)
                    if (longest > 1200 && info.size.width > 0 && info.size.height > 0) {
                        val scale = 1200.0 / longest.toDouble()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
                try {
                    val w = bitmap.width
                    val h = bitmap.height
                    val pixels = IntArray(w * h)
                    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                    decodePixels(pixels, w, h)
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }.getOrNull()
        }

    suspend fun saveQrBitmapToGallery(context: Context, bitmap: Bitmap): Boolean =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val fileName = "pickupcode_rules_qr_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/取件码")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            runCatching {
                val ok = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
                if (!ok) {
                    resolver.delete(uri, null, null)
                    return@runCatching false
                }
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                true
            }.getOrElse {
                runCatching { resolver.delete(uri, null, null) }
                false
            }
        }
}
