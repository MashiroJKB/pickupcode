package io.github.mashirojkb.pickupcode.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeRegistry
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeType
import io.github.mashirojkb.pickupcode.ui.theme.buildAndroidAppleContinuousRectPath
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShareStationGroup(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val circleSymbol: String,
    val displayName: String,
    val items: List<PickupItemEntity>,
    val subLocationsByItemId: Map<Long, String> = emptyMap()
)

/**
 * 与主界面 Theme.kt / LiquidGlass.kt / StationGroupCard.kt 像素同源的 Apple iOS 26 浅色/深色色板
 */
internal data class ShareImagePalette(
    val backgroundColor: Int,
    val cardFillColor: Int,
    val cardBorderColor: Int,
    val titleColor: Int,
    val stationTitleColor: Int,
    val codeColor: Int,
    val remarkColor: Int,
    val headerPillBgColor: Int,
    val headerPillTextColor: Int,
    val countPillBgColor: Int,
    val countPillTextColor: Int
)

object PickupShareHelper {

    internal fun resolveSharePalette(
        isDark: Boolean,
        seasonalThemeType: SeasonalThemeType = SeasonalThemeType.NONE
    ): ShareImagePalette {
        val seasonal = SeasonalThemeRegistry.paletteOf(seasonalThemeType)
        return if (isDark) {
            ShareImagePalette(
                backgroundColor = seasonal?.darkBackground?.toArgb() ?: 0xFF000000.toInt(),
                cardFillColor = 0xFF1C1C1E.toInt(),
                cardBorderColor = 0x16FFFFFF,
                titleColor = 0xFFFFFFFF.toInt(),
                stationTitleColor = 0xFFFFFFFF.toInt(),
                codeColor = 0xFFFFFFFF.toInt(),
                remarkColor = 0xFF98989F.toInt(),
                headerPillBgColor = when (seasonalThemeType) {
                    SeasonalThemeType.SPRING_FESTIVAL -> 0xFF331B1A.toInt()
                    SeasonalThemeType.WINTER -> 0xFF152942.toInt()
                    SeasonalThemeType.SPRING -> 0xFF2D1921.toInt()
                    SeasonalThemeType.NONE -> 0xFF173054.toInt()
                },
                headerPillTextColor = seasonal?.darkNavAccent?.toArgb() ?: 0xFFD6E8FF.toInt(),
                countPillBgColor = 0xFF2C2C2E.toInt(),
                countPillTextColor = 0xFFD1D1D6.toInt()
            )
        } else {
            ShareImagePalette(
                backgroundColor = seasonal?.lightBackground?.toArgb() ?: 0xFFF2F2F7.toInt(),
                cardFillColor = 0xFFFFFFFF.toInt(),
                cardBorderColor = 0x0E1C1C1E,
                titleColor = 0xFF1C1C1E.toInt(),
                stationTitleColor = 0xFF1C1C1E.toInt(),
                codeColor = 0xFF1C1C1E.toInt(),
                remarkColor = 0xFF636366.toInt(),
                headerPillBgColor = when (seasonalThemeType) {
                    SeasonalThemeType.SPRING_FESTIVAL -> 0xFFFCE9E6.toInt()
                    SeasonalThemeType.WINTER -> 0xFFE3EFFD.toInt()
                    SeasonalThemeType.SPRING -> 0xFFFCE8EE.toInt()
                    SeasonalThemeType.NONE -> 0xFFE5F1FF.toInt()
                },
                headerPillTextColor = seasonal?.lightNavAccent?.toArgb() ?: 0xFF007AFF.toInt(),
                countPillBgColor = 0xFFF2F2F7.toInt(),
                countPillTextColor = 0xFF48484A.toInt()
            )
        }
    }

    fun groupItemsForShare(
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        sortMode: PickupSortMode = PickupSortMode.NAME_ASC,
        isSubLocationEnabledForStation: (Int) -> Boolean = { false },
        customSubLocationRules: List<io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule> = emptyList(),
        prioritizeSubLocationSort: Boolean = true
    ): List<ShareStationGroup> {
        val rulesByNum = stationRules.associateBy { it.stationNumber }
        val orderMap = stationRules.mapIndexed { index, rule -> rule.stationNumber to index }.toMap()

        return items
            .filter { !it.isPickedUp }
            .groupBy { it.stationNumber }
            .entries
            .sortedBy { (stationNum, _) ->
                if (stationNum == 0) -1
                else orderMap[stationNum] ?: (1000 + stationNum)
            }
            .map { (stationNum, groupItems) ->
                val rule = rulesByNum[stationNum]
                val displayName = if (stationNum > 0) {
                    rule?.displayName ?: "${stationNum}号快递房"
                } else {
                    "待分类快递房"
                }
                val keywords = rule?.keywords.orEmpty()
                val showSubLoc = isSubLocationEnabledForStation(stationNum)
                val sortedItems = io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.sortItemsForDisplay(
                    items = groupItems,
                    sortMode = sortMode,
                    showSubLocation = showSubLoc,
                    stationDisplayName = displayName,
                    stationKeywords = keywords,
                    customRules = customSubLocationRules,
                    prioritizeSubLocation = prioritizeSubLocationSort
                )
                val subLocMap = if (showSubLoc) {
                    sortedItems.associate { item ->
                        item.id to io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.extract(
                            item = item,
                            stationDisplayName = displayName,
                            stationKeywords = keywords,
                            enabled = true,
                            customRules = customSubLocationRules
                        )
                    }.filterValues { it.isNotEmpty() }
                } else {
                    emptyMap()
                }
                ShareStationGroup(
                    stationNumber = stationNum,
                    badgeNumber = null,
                    circleSymbol = "",
                    displayName = displayName,
                    items = sortedItems,
                    subLocationsByItemId = subLocMap
                )
            }
    }

    internal fun resolveShareDpScale(bitmapWidthPx: Int, screenWidthDp: Float): Float {
        val safeScreenWidthDp = if (screenWidthDp.isFinite() && screenWidthDp > 0f) {
            screenWidthDp.coerceIn(340f, 430f)
        } else {
            360f
        }
        return bitmapWidthPx.toFloat() / safeScreenWidthDp
    }

    internal fun resolveShareStationTitleColor(
        stationNumber: Int,
        isDark: Boolean
    ): Int {
        if (isDark) {
            return stationAccentColor(stationNumber, isDark = true).toArgb()
        }
        if (stationNumber <= 0) {
            return 0xFFB45309.toInt() // 深琥珀（浅色白底 >= 5.0:1 高对比度）
        }
        return when ((stationNumber - 1) % 7 + 1) {
            1 -> 0xFF0066D6.toInt() // 科技蓝
            2 -> 0xFF1B8A36.toInt() // 翡翠绿
            3 -> 0xFFC25E00.toInt() // 活力橙
            4 -> 0xFF4947C2.toInt() // 靛青紫
            5 -> 0xFF007994.toInt() // 冰川青
            6 -> 0xFF8829BE.toInt() // 霓虹紫
            else -> 0xFFD41B42.toInt() // 珊瑚红
        }
    }

    private fun buildShareBitmapForContext(
        context: Context,
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        includeRemarks: Boolean,
        sortMode: PickupSortMode,
        seasonalThemeType: SeasonalThemeType,
        isSubLocationEnabledForStation: (Int) -> Boolean,
        customSubLocationRules: List<io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule>,
        prioritizeSubLocationSort: Boolean
    ): Bitmap? {
        val groups = groupItemsForShare(
            items = items,
            stationRules = stationRules,
            sortMode = sortMode,
            isSubLocationEnabledForStation = isSubLocationEnabledForStation,
            customSubLocationRules = customSubLocationRules,
            prioritizeSubLocationSort = prioritizeSubLocationSort
        )
        if (groups.isEmpty()) return null

        val metrics = context.resources.displayMetrics
        val screenWidthDp = if (metrics.density > 0f) {
            metrics.widthPixels / metrics.density
        } else {
            360f
        }
        val uiModeNight = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = uiModeNight == Configuration.UI_MODE_NIGHT_YES
        val appLanguage = AppLocalizer.getCachedLanguage(context)

        return renderShareBitmap(
            groups = groups,
            includeRemarks = includeRemarks,
            screenWidthDp = screenWidthDp,
            isDark = isDark,
            seasonalThemeType = seasonalThemeType,
            appLanguage = appLanguage
        )
    }

    suspend fun saveImageToGallery(
        context: Context,
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        includeRemarks: Boolean,
        sortMode: PickupSortMode = PickupSortMode.NAME_ASC,
        seasonalThemeType: SeasonalThemeType = SeasonalThemeType.NONE,
        isSubLocationEnabledForStation: (Int) -> Boolean = { false },
        customSubLocationRules: List<io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule> = emptyList(),
        prioritizeSubLocationSort: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val bitmap = try {
            buildShareBitmapForContext(
                context = context,
                items = items,
                stationRules = stationRules,
                includeRemarks = includeRemarks,
                sortMode = sortMode,
                seasonalThemeType = seasonalThemeType,
                isSubLocationEnabledForStation = isSubLocationEnabledForStation,
                customSubLocationRules = customSubLocationRules,
                prioritizeSubLocationSort = prioritizeSubLocationSort
            )
        } catch (_: Throwable) {
            null
        } ?: return@withContext false

        try {
            val resolver = context.contentResolver
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "取件码_$stamp.png"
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
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    suspend fun launchImageShare(
        context: Context,
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        includeRemarks: Boolean,
        sortMode: PickupSortMode = PickupSortMode.NAME_ASC,
        seasonalThemeType: SeasonalThemeType = SeasonalThemeType.NONE,
        isSubLocationEnabledForStation: (Int) -> Boolean = { false },
        customSubLocationRules: List<io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule> = emptyList(),
        prioritizeSubLocationSort: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val appLanguage = AppLocalizer.getCachedLanguage(context)
        val uri = try {
            val bitmap = buildShareBitmapForContext(
                context = context,
                items = items,
                stationRules = stationRules,
                includeRemarks = includeRemarks,
                sortMode = sortMode,
                seasonalThemeType = seasonalThemeType,
                isSubLocationEnabledForStation = isSubLocationEnabledForStation,
                customSubLocationRules = customSubLocationRules,
                prioritizeSubLocationSort = prioritizeSubLocationSort
            ) ?: return@withContext false
            try {
                val cacheDir = File(context.cacheDir, "shared_images").apply {
                    mkdirs()
                    listFiles()?.forEach { oldFile ->
                        if (oldFile.isFile) oldFile.delete()
                    }
                }
                val file = File(cacheDir, "pickup_codes_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        } catch (_: Throwable) {
            null
        } ?: return@withContext false

        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(
                    context.contentResolver,
                    AppLocalizer.translate("取件码清单图片", appLanguage),
                    uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                AppLocalizer.translate("分享取件码图片", appLanguage)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(chooser)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun renderShareBitmap(
        groups: List<ShareStationGroup>,
        includeRemarks: Boolean,
        screenWidthDp: Float = 360f,
        isDark: Boolean = false,
        seasonalThemeType: SeasonalThemeType = SeasonalThemeType.NONE,
        appLanguage: AppLanguage = AppLanguage.ZH_CN
    ): Bitmap {
        val palette = resolveSharePalette(isDark = isDark, seasonalThemeType = seasonalThemeType)
        val width = 1080
        val dp = resolveShareDpScale(width, screenWidthDp)
        val outerPad = 16f * dp
        val topExtraPad = 0f
        val cardWidth = width - outerPad * 2f
        val headerHeight = 40f * dp
        val headerGap = 14f * dp
        val groupGap = 12f * dp
        val cardTopPad = 14f * dp
        val groupHeaderH = 36f * dp
        val groupHeaderBottomGap = 10f * dp
        val cardBottomPad = 14f * dp
        val itemRowGap = 10f * dp

        val totalCount = groups.sumOf { it.items.size }

        fun rowHeightFor(item: PickupItemEntity): Float {
            return if (includeRemarks && item.productName.isNotBlank()) 50f * dp else 32f * dp
        }

        var contentHeight = outerPad + topExtraPad + headerHeight + headerGap
        groups.forEachIndexed { idx, group ->
            if (idx > 0) contentHeight += groupGap
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowGap
            contentHeight += cardTopPad + groupHeaderH + groupHeaderBottomGap + itemsHeight + cardBottomPad
        }
        contentHeight += outerPad

        val height = contentHeight.toInt().coerceAtLeast((150f * dp).toInt())
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 纯净 Apple System Grouped Background
        canvas.drawColor(palette.backgroundColor)

        // 顶部标题栏（对齐 HomeTopHeader 极简高对比样式）
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.titleColor
            textSize = 25f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12.5f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }

        val headerLeft = outerPad + 2f * dp
        val headerRight = width - outerPad - 2f * dp
        val titleCenterY = outerPad + topExtraPad + headerHeight / 2f
        val titleBaseY = titleCenterY - (titlePaint.descent() + titlePaint.ascent()) / 2f
        val titleText = AppLocalizer.translate("待取快递清单", appLanguage)
        canvas.drawText(titleText, headerLeft, titleBaseY, titlePaint)

        val countLabel = AppLocalizer.translate("共 $totalCount 件", appLanguage)
        val countTextW = pillTextPaint.measureText(countLabel)
        val countPillPadX = 12f * dp
        val countPillW = countTextW + countPillPadX * 2f
        val countPillH = 28f * dp
        val countPillRect = RectF(
            headerRight - countPillW,
            titleCenterY - countPillH / 2f,
            headerRight,
            titleCenterY + countPillH / 2f
        )
        pillBgPaint.color = palette.headerPillBgColor
        canvas.drawRoundRect(countPillRect, countPillH / 2f, countPillH / 2f, pillBgPaint)
        pillTextPaint.color = palette.headerPillTextColor
        val pillBaseY = countPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
        canvas.drawText(countLabel, countPillRect.left + countPillPadX, pillBaseY, pillTextPaint)

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.cardFillColor
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f * dp
            color = palette.cardBorderColor
        }
        val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val stationTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.stationTitleColor
            textSize = 20f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isFakeBoldText = true
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.codeColor
            textSize = 23f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.03f
            fontFeatureSettings = "tnum"
        }
        val remarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.remarkColor
            textSize = 13f * dp
        }

        val outerCornerPx = 22f * dp
        val halfStroke = cardBorderPaint.strokeWidth * 0.5f

        var cursorY = outerPad + topExtraPad + headerHeight + headerGap
        groups.forEach { group ->
            val accentColor = stationAccentColor(group.stationNumber, isDark = isDark).toArgb()
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowGap
            val cardH = cardTopPad + groupHeaderH + groupHeaderBottomGap + itemsHeight + cardBottomPad

            val cardPath = buildAndroidAppleContinuousRectPath(
                left = outerPad,
                top = cursorY,
                right = outerPad + cardWidth,
                bottom = cursorY + cardH,
                cornerRadiusPx = outerCornerPx
            )
            val borderPath = buildAndroidAppleContinuousRectPath(
                left = outerPad + halfStroke,
                top = cursorY + halfStroke,
                right = outerPad + cardWidth - halfStroke,
                bottom = cursorY + cardH - halfStroke,
                cornerRadiusPx = (outerCornerPx - halfStroke).coerceAtLeast(0f)
            )
            canvas.drawPath(cardPath, cardFillPaint)
            canvas.drawPath(borderPath, cardBorderPaint)

            // 快递房标题行：左侧 5dp×22dp 加粗胶囊色标 + 20dp 特粗高对比主题色站名 + 右侧中性灰件数胶囊
            val headerCenterY = cursorY + cardTopPad + groupHeaderH / 2f
            val spineLeft = outerPad + 14f * dp
            val spineW = 5f * dp
            val spineH = 22f * dp
            val spineRect = RectF(
                spineLeft,
                headerCenterY - spineH / 2f,
                spineLeft + spineW,
                headerCenterY + spineH / 2f
            )
            spinePaint.color = accentColor
            canvas.drawRoundRect(spineRect, spineW / 2f, spineW / 2f, spinePaint)

            val countText = AppLocalizer.translate("${group.items.size} 件", appLanguage)
            pillTextPaint.textSize = 12f * dp
            val groupPillPadX = 9f * dp
            val groupPillW = pillTextPaint.measureText(countText) + groupPillPadX * 2f
            val groupPillH = 24f * dp
            val groupPillRight = outerPad + cardWidth - 14f * dp
            val groupPillRect = RectF(
                groupPillRight - groupPillW,
                headerCenterY - groupPillH / 2f,
                groupPillRight,
                headerCenterY + groupPillH / 2f
            )
            pillBgPaint.color = palette.countPillBgColor
            canvas.drawRoundRect(groupPillRect, groupPillH / 2f, groupPillH / 2f, pillBgPaint)
            pillTextPaint.color = palette.countPillTextColor
            val gpBaseY = groupPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
            canvas.drawText(countText, groupPillRect.left + groupPillPadX, gpBaseY, pillTextPaint)

            stationTitlePaint.color = resolveShareStationTitleColor(group.stationNumber, isDark = isDark)
            val titleStartX = spineRect.right + 9f * dp
            val maxTitleW = (groupPillRect.left - titleStartX - 8f * dp).coerceAtLeast(80f * dp)
            val ellipsizedStation = TextUtils.ellipsize(
                AppLocalizer.translate(group.displayName, appLanguage),
                stationTitlePaint,
                maxTitleW,
                TextUtils.TruncateAt.END
            ).toString()
            val stBaseY = headerCenterY - (stationTitlePaint.descent() + stationTitlePaint.ascent()) / 2f
            canvas.drawText(ellipsizedStation, titleStartX, stBaseY, stationTitlePaint)

            // 取件码清爽直排（无双层嵌套框、无灰色分隔条）
            var rowY = cursorY + cardTopPad + groupHeaderH + groupHeaderBottomGap
            val rowLeft = outerPad + 16f * dp
            val rowRight = outerPad + cardWidth - 16f * dp
            val maxCodeWidth = (rowRight - rowLeft).coerceAtLeast(120f * dp)

            group.items.forEach { item ->
                val rh = rowHeightFor(item)
                val showRemark = includeRemarks && item.productName.isNotBlank()
                val subLoc = group.subLocationsByItemId[item.id].orEmpty()
                val fullDisplayCode = io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.formatDisplayCode(
                    subLocation = subLoc,
                    code = item.code
                )

                codePaint.textSize = when {
                    fullDisplayCode.length >= 15 -> 18.5f * dp
                    fullDisplayCode.length >= 12 -> 20.5f * dp
                    else -> 23f * dp
                }
                val codeCenterY = if (showRemark) rowY + 15f * dp else rowY + rh * 0.5f
                val codeBaseY = codeCenterY - (codePaint.descent() + codePaint.ascent()) / 2f

                if (subLoc.isNotEmpty()) {
                    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        textSize = (codePaint.textSize * 0.72f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        fontFeatureSettings = "tnum"
                    }
                    val subDrawText = "$subLoc "
                    val subW = subPaint.measureText(subDrawText)
                    val remainingW = (maxCodeWidth - subW).coerceAtLeast(80f * dp)
                    val codeText = TextUtils.ellipsize(
                        item.code,
                        codePaint,
                        remainingW,
                        TextUtils.TruncateAt.END
                    ).toString()
                    canvas.drawText(subDrawText, rowLeft, codeBaseY, subPaint)
                    canvas.drawText(codeText, rowLeft + subW, codeBaseY, codePaint)
                } else {
                    val codeText = TextUtils.ellipsize(
                        item.code,
                        codePaint,
                        maxCodeWidth,
                        TextUtils.TruncateAt.END
                    ).toString()
                    canvas.drawText(codeText, rowLeft, codeBaseY, codePaint)
                }

                if (showRemark) {
                    val ellipsizedRemark = TextUtils.ellipsize(
                        item.productName,
                        remarkPaint,
                        maxCodeWidth,
                        TextUtils.TruncateAt.END
                    ).toString()
                    val remarkCenterY = rowY + 38f * dp
                    val remarkBaseY = remarkCenterY - (remarkPaint.descent() + remarkPaint.ascent()) / 2f
                    canvas.drawText(ellipsizedRemark, rowLeft, remarkBaseY, remarkPaint)
                }

                rowY += rh + itemRowGap
            }

            cursorY += cardH + groupGap
        }

        return bitmap
    }
}
