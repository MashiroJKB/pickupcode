package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.net.Uri
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrResult

/**
 * 离线截图 OCR 引擎统一抽象接口：
 * - full 渠道提供基于 RapidOCR (PP-OCRv4) 的完整本机识别实现；
 * - lite 渠道提供零原生库依赖的 NoOp 空壳实现，并在 UI 自动隐藏截图识码入口。
 */
interface OcrEngine {
    val isSupported: Boolean
    val editionLabel: String

    fun warmupAsync(context: Context)

    suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult
}
