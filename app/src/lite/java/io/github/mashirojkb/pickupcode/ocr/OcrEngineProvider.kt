package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.net.Uri
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrResult

/**
 * lite 轻量版空壳 OCR 实现：不引入任何 RapidOCR / ONNX / OpenCV 原生库，体积保持在 4 MB 以内。
 */
private object NoOpOcrEngine : OcrEngine {
    override val isSupported: Boolean = false
    override val editionLabel: String = "轻量版"

    override fun warmupAsync(context: Context) = Unit

    override suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult = ScreenshotOcrResult(
        text = "",
        elapsedMillis = 1L,
        blockCount = 0
    )
}

object OcrEngineProvider {
    val engine: OcrEngine = NoOpOcrEngine
}
