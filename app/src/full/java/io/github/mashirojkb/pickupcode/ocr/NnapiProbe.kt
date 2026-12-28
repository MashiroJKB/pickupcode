package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import java.io.File
import java.nio.FloatBuffer
import java.util.EnumSet
import kotlin.math.roundToInt

/**
 * 仅 debug 使用的端侧 NNAPI 可行性探针：
 * 对比 CPU 与不同 NNAPI 标志组合下 PP-OCRv4 det / rec 的建会话耗时与推理耗时。
 */
object NnapiProbe {

    private const val TAG = "NnapiProbe"
    private const val DET_ASSET = "ch_PP-OCRv4_det_infer.onnx"

    fun run(context: Context) {
        listOf("opencv_java4", "onnxruntime", "onnxruntime4j_jni").forEach { lib ->
            runCatching { System.loadLibrary(lib) }
        }
        val recPath = OcrEngineProvider.recModelPath(context)
        val detPath = File(File(recPath).parentFile, DET_ASSET).absolutePath
        val env = OrtEnvironment.getEnvironment()
        val logFile = File(context.filesDir, "nnapi_probe.log")
        logFile.writeText("")
        fun report(line: String) {
            Log.w(TAG, line)
            logFile.appendText(line + "\n")
        }

        fun timedSession(path: String, label: String, opts: OrtSession.SessionOptions): OrtSession? {
            val t0 = System.nanoTime()
            return try {
                val s = env.createSession(path, opts)
                report("$label create=${ms(t0)}ms OK")
                s
            } catch (ex: Exception) {
                report("$label create=${ms(t0)}ms FAIL ${ex.javaClass.simpleName}: ${ex.message}")
                null
            }
        }

        fun timedRun(session: OrtSession, shape: LongArray, label: String, rounds: Int = 3) {
            val n = shape[0].toInt()
            val c = shape[1].toInt()
            val h = shape[2].toInt()
            val w = shape[3].toInt()
            val data = FloatArray(n * c * h * w) { ((it % 251) / 250f - 0.5f) * 2f }
            try {
                OnnxTensor.createTensor(env, FloatBuffer.wrap(data), shape).use { input ->
                    val times = mutableListOf<Long>()
                    repeat(rounds + 1) { i ->
                        val t0 = System.nanoTime()
                        session.run(mapOf(session.inputNames.first() to input)).use { }
                        if (i > 0) times += ms(t0)
                    }
                    report("$label shape=${shape.joinToString("x")} runs=${times.joinToString(",")}ms avg=${times.average().roundToInt()}ms")
                }
            } catch (ex: Exception) {
                report("$label RUN FAIL ${ex.javaClass.simpleName}: ${ex.message}")
            }
        }

        val cpuOpts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(4)
            setInterOpNumThreads(1)
            setCPUArenaAllocator(true)
        }
        timedSession(detPath, "DET/CPU", cpuOpts)?.use { timedRun(it, longArrayOf(1, 3, 1088, 1472), "DET/CPU") }

        val configs = linkedMapOf(
            "default" to null,
            "fp16" to EnumSet.of(NNAPIFlags.USE_FP16),
            "fp16+npu" to EnumSet.of(NNAPIFlags.USE_FP16, NNAPIFlags.CPU_DISABLED),
            "nchw" to EnumSet.of(NNAPIFlags.USE_NCHW),
            "fp16+nchw" to EnumSet.of(NNAPIFlags.USE_FP16, NNAPIFlags.USE_NCHW),
            "fp16+nchw+npu" to EnumSet.of(NNAPIFlags.USE_FP16, NNAPIFlags.USE_NCHW, NNAPIFlags.CPU_DISABLED)
        )
        for ((name, flags) in configs) {
            try {
                val opts = OrtSession.SessionOptions().apply {
                    setIntraOpNumThreads(4)
                    setInterOpNumThreads(1)
                    if (flags == null) addNnapi() else addNnapi(flags)
                }
                timedSession(detPath, "DET/NNAPI-$name", opts)?.use {
                    timedRun(it, longArrayOf(1, 3, 1088, 1472), "DET/NNAPI-$name")
                }
            } catch (ex: Exception) {
                report("DET/NNAPI-$name opts FAIL ${ex.javaClass.simpleName}: ${ex.message}")
            }
        }

        timedSession(recPath, "REC/CPU", cpuOpts)?.use {
            timedRun(it, longArrayOf(1, 3, 48, 320), "REC/CPU-b1")
            timedRun(it, longArrayOf(8, 3, 48, 320), "REC/CPU-b8")
        }
        val recNnapiOpts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(4)
            setInterOpNumThreads(1)
            addNnapi(EnumSet.of(NNAPIFlags.USE_FP16))
        }
        timedSession(recPath, "REC/NNAPI-fp16", recNnapiOpts)?.use {
            timedRun(it, longArrayOf(1, 3, 48, 320), "REC/NNAPI-b1")
            timedRun(it, longArrayOf(8, 3, 48, 320), "REC/NNAPI-b8")
        }

        report("NNAPI_PROBE_DONE")
    }

    private fun ms(startNs: Long): Long = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
}
