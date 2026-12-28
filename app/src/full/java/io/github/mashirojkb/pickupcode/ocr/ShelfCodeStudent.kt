package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.nio.FloatBuffer
import kotlin.math.exp

/**
 * 蒸馏专用「货架白色面单 4 位数字行」轻量判别器（26.9 KB ONNX）。
 * 仅用于对 1440 检测提案排序、裁剪 Pass1 四通道识别的候选集；
 * 最终命中仍严格依赖 OCR 字面一致与置信度阈值，不引入任何新的判定逻辑。
 */
object ShelfCodeStudent {
    private const val TAG = "ShelfCodeStudent"
    private const val ASSET = "shelf_code_student.onnx"
    private const val SHA256 = "555dcfa9c3d5c4585eca57fdaa22fb647f3759386e3a3e09306c7c264e4c1c38"
    private const val W = 192
    private const val H = 64
    private const val BATCH = 16
    private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val STD = floatArrayOf(0.229f, 0.224f, 0.225f)

    private val mutex = Mutex()
    @Volatile
    private var session: OrtSession? = null
    @Volatile
    private var failed = false

    private fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun deploy(context: Context): String {
        val dir = File(context.filesDir, "ocr_models").apply { mkdirs() }
        val target = File(dir, ASSET)
        if (target.isFile && sha256Hex(target) == SHA256) return target.absolutePath
        val tmp = File(dir, "$ASSET.tmp")
        if (tmp.exists()) tmp.delete()
        FileOutputStream(tmp).use { out ->
            context.assets.open(ASSET).use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                }
            }
        }
        val actual = sha256Hex(tmp)
        check(actual == SHA256) { "模型校验失败: $ASSET sha=$actual" }
        if (target.exists()) target.delete()
        check(tmp.renameTo(target)) { "模型落盘失败: $ASSET" }
        return target.absolutePath
    }

    private suspend fun getSession(context: Context): OrtSession? {
        session?.let { return it }
        if (failed) return null
        return mutex.withLock {
            session?.let { return@withLock it }
            if (failed) return@withLock null
            runCatching {
                listOf("onnxruntime", "onnxruntime4j_jni").forEach { lib ->
                    runCatching { System.loadLibrary(lib) }
                }
                val opts = OrtSession.SessionOptions().apply {
                    setIntraOpNumThreads(2)
                    setInterOpNumThreads(1)
                }
                OrtEnvironment.getEnvironment().createSession(deploy(context.applicationContext), opts)
            }.onSuccess { session = it }.onFailure { ex ->
                failed = true
                Log.w(TAG, "初始化失败，回退全量 Pass1: ${ex.javaClass.simpleName}: ${ex.message}")
            }.getOrNull()
        }
    }

    /** 返回每个裁片包含 4 位数字行的概率；任何异常返回 null，由调用方回退全量扫描。 */
    suspend fun scoreCrops(context: Context, crops: List<Bitmap>): FloatArray? {
        if (crops.isEmpty()) return floatArrayOf()
        val s = getSession(context) ?: return null
        val out = FloatArray(crops.size)
        val reused = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(reused)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        try {
            for (start in crops.indices step BATCH) {
                val end = minOf(start + BATCH, crops.size)
                val n = end - start
                val data = FloatArray(n * 3 * H * W)
                val plane = H * W
                for (b in 0 until n) {
                    val bm = crops[start + b]
                    canvas.drawColor(android.graphics.Color.BLACK)
                    canvas.drawBitmap(bm, null, android.graphics.Rect(0, 0, W, H), paint)
                    val pixels = IntArray(W * H)
                    reused.getPixels(pixels, 0, W, 0, 0, W, H)
                    for (i in pixels.indices) {
                        val px = pixels[i]
                        val r = ((px shr 16) and 0xFF) / 255f
                        val g = ((px shr 8) and 0xFF) / 255f
                        val bl = (px and 0xFF) / 255f
                        data[b * plane + i] = (r - MEAN[0]) / STD[0]
                        data[plane + b * plane + i] = (g - MEAN[1]) / STD[1]
                        data[2 * plane + b * plane + i] = (bl - MEAN[2]) / STD[2]
                    }
                }
                val shape = longArrayOf(n.toLong(), 3L, H.toLong(), W.toLong())
                OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(data), shape).use { tensor ->
                    s.run(mapOf("input" to tensor)).use { result ->
                        val logits = result[0].value as Array<*>
                        for (b in 0 until n) {
                            val v = (logits[b] as Number).toFloat().coerceIn(-20f, 20f)
                            out[start + b] = 1f / (1f + exp(-v))
                        }
                    }
                }
            }
            return out
        } catch (ex: Exception) {
            Log.w(TAG, "推理失败，回退全量 Pass1: ${ex.javaClass.simpleName}: ${ex.message}")
            return null
        } finally {
            reused.recycle()
        }
    }
}
