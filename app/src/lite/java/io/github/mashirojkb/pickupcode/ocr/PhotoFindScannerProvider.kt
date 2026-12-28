package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.net.Uri
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindReport
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTarget

/** lite 精简版不含离线 OCR 模型，照片找件不可用 */
object PhotoFindScannerProvider {
    val scanner: PhotoFindScanner = object : PhotoFindScanner {
        override val isSupported: Boolean = false
        override suspend fun scan(
            context: Context,
            imageUris: List<Uri>,
            targets: List<PhotoFindTarget>,
            onProgress: (String) -> Unit
        ): PhotoFindReport = PhotoFindReport(emptyList(), targets, 0L)
    }
}
