package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.net.Uri
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindReport
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTarget

/** 照片找件扫描后端（full 版由离线 RapidOCR 实现，lite 版仅返回不可用） */
interface PhotoFindScanner {
    val isSupported: Boolean
    suspend fun scan(
        context: Context,
        imageUris: List<Uri>,
        targets: List<PhotoFindTarget>,
        onProgress: (String) -> Unit = {},
        onIncremental: (PhotoFindReport) -> Unit = {}
    ): PhotoFindReport
}
