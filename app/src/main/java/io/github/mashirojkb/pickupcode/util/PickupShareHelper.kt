package io.github.mashirojkb.pickupcode.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.computeStationBadgeLayout
import io.github.mashirojkb.pickupcode.ui.theme.buildAndroidAppleContinuousRectPath
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ShareStationGroup(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val circleSymbol: String,
    val displayName: String,
    val items: List<PickupItemEntity>
)

object PickupShareHelper {

    fun groupItemsForShare(
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>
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
                val badgeNumber = if (stationNum > 0) {
                    if (rule != null) rule.badgeNumber else stationNum
                } else {
                    null
                }
                val symbol = if (stationNum > 0) {
                    rule?.circleSymbol ?: PickupItemEntity.stationCircleSymbolFor(stationNum)
                } else {
                    "？"
                }
                ShareStationGroup(
                    stationNumber = stationNum,
                    badgeNumber = badgeNumber,
                    circleSymbol = symbol,
                    displayName = displayName,
                    items = groupItems.sortedWith(PickupItemEntity.NaturalCodeComparator)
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

    suspend fun launchImageShare(
        context: Context,
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        includeRemarks: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val groups = groupItemsForShare(items, stationRules)
        if (groups.isEmpty()) return@withContext false

        val metrics = context.resources.displayMetrics
        val screenWidthDp = if (metrics.density > 0f) {
            metrics.widthPixels / metrics.density
        } else {
            360f
        }

        val uri = try {
            val bitmap = renderShareBitmap(
                groups = groups,
                includeRemarks = includeRemarks,
                screenWidthDp = screenWidthDp
            )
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
                bitmap.recycle()
            }
        } catch (_: Throwable) {
            null
        } ?: return@withContext false

        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "取件码清单图片", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "分享取件码图片").apply {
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
        screenWidthDp: Float = 360f
    ): Bitmap {
        // 严格按当前设备屏幕宽度的 dp 比例（HomeScreen outerPad=16dp, StationGroupCard innerPad=14dp,
        // OuterCard=24dp, InnerCard=16dp）1:1 映射，使分享图中卡片与子控件宽度、圆角和字号与 App 界面完全一致
        val width = 1080
        val dp = resolveShareDpScale(width, screenWidthDp)
        val outerPad = 16f * dp
        val cardWidth = width - outerPad * 2f
        val cardInnerPad = 14f * dp
        val headerHorizontalInset = 4f * dp
        val headerHeight = 40f * dp
        val headerGap = 14f * dp
        val groupGap = 14f * dp
        val groupHeaderH = 36f * dp
        val groupHeaderBottomGap = 10f * dp
        val itemRowSpacing = 9f * dp

        val totalCount = groups.sumOf { it.items.size }

        fun rowHeightFor(item: PickupItemEntity): Float {
            return if (includeRemarks && item.productName.isNotBlank()) 66f * dp else 48f * dp
        }

        var contentHeight = outerPad + headerHeight + headerGap
        groups.forEachIndexed { idx, group ->
            if (idx > 0) contentHeight += groupGap
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowSpacing
            contentHeight += cardInnerPad * 2f + groupHeaderH + groupHeaderBottomGap + itemsHeight
        }
        contentHeight += outerPad

        val height = contentHeight.toInt().coerceAtLeast((150f * dp).toInt())
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 背景液态玻璃淡雅渐变
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFFF3F7FD.toInt(), 0xFFE9F0FA.toInt(), 0xFFF4F7FC.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 顶部柔和蓝色光晕
        val glowPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.16f, height * 0.12f, width * 0.85f,
                intArrayOf(0x28007AFF, 0x00007AFF),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.16f, height * 0.12f, width * 0.85f, glowPaint1)

        // 标题与件数汇总（对齐首页 HomeTopHeader 单行视觉比例）
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 26f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerLeft = outerPad + 2f * dp
        val headerRight = width - outerPad - 2f * dp
        val titleCenterY = outerPad + headerHeight / 2f
        val titleBaseY = titleCenterY - (titlePaint.descent() + titlePaint.ascent()) / 2f
        canvas.drawText("待取快递清单", headerLeft, titleBaseY, titlePaint)

        val countLabel = "共 $totalCount 件"
        val countTextW = pillTextPaint.measureText(countLabel)
        val countPillPadX = 14f * dp
        val countPillW = countTextW + countPillPadX * 2f
        val countPillH = 32f * dp
        val countPillRect = RectF(
            headerRight - countPillW,
            titleCenterY - countPillH / 2f,
            headerRight,
            titleCenterY + countPillH / 2f
        )
        pillBgPaint.color = 0xFF007AFF.toInt()
        canvas.drawRoundRect(countPillRect, countPillH / 2f, countPillH / 2f, pillBgPaint)
        pillTextPaint.color = 0xFFFFFFFF.toInt()
        val pillBaseY = countPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
        canvas.drawText(countLabel, countPillRect.left + countPillPadX, pillBaseY, pillTextPaint)

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.85f * dp
        }
        val rowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.75f * dp
            color = 0xD9E2E8F0.toInt()
        }
        val stationTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 16f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val badgeTextBounds = Rect()
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 22f * dp
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        val remarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF475569.toInt()
            textSize = 12f * dp
        }

        var cursorY = outerPad + headerHeight + headerGap
        groups.forEach { group ->
            val accentComposeColor = stationAccentColor(group.badgeNumber ?: group.stationNumber, isDark = false)
            val accentColor = accentComposeColor.toArgb()
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowSpacing
            val cardH = cardInnerPad * 2f + groupHeaderH + groupHeaderBottomGap + itemsHeight
            val outerCornerPx = 24f * dp

            val cardPath = buildAndroidAppleContinuousRectPath(
                left = outerPad,
                top = cursorY,
                right = outerPad + cardWidth,
                bottom = cursorY + cardH,
                cornerRadiusPx = outerCornerPx
            )
            cardFillPaint.shader = LinearGradient(
                outerPad,
                cursorY,
                outerPad,
                cursorY + cardH,
                intArrayOf(
                    accentComposeColor.copy(alpha = 0.12f).toArgb(),
                    0xE8FFFFFF.toInt(),
                    0xDDF6F9FF.toInt()
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            cardBorderPaint.shader = LinearGradient(
                outerPad,
                cursorY,
                outerPad,
                cursorY + cardH,
                intArrayOf(
                    accentComposeColor.copy(alpha = 0.16f).toArgb(),
                    0x6BCBD5E1
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(cardPath, cardFillPaint)
            canvas.drawPath(cardPath, cardBorderPaint)

            // 快递房标题行（与 StationGroupCard 水平缩进与徽章比例一致）
            val headerCenterY = cursorY + cardInnerPad + groupHeaderH / 2f
            val badgeStartX = outerPad + cardInnerPad + headerHorizontalInset
            val badgeBoxW = 22f * dp
            val badgeCenterX = badgeStartX + badgeBoxW / 2f
            val badgeLabel = when {
                group.stationNumber == 0 -> "?"
                group.badgeNumber != null && group.badgeNumber in 1..20 -> group.badgeNumber.toString()
                else -> null
            }
            val badgeLayout = computeStationBadgeLayout(badgeBoxW, badgeLabel.orEmpty())
            if (badgeLabel != null) {
                badgeStrokePaint.color = accentColor
                badgeStrokePaint.strokeWidth = badgeLayout.strokeWidthPx
                canvas.drawCircle(badgeCenterX, headerCenterY, badgeLayout.circleRadiusPx, badgeStrokePaint)

                badgeTextPaint.color = accentColor
                badgeTextPaint.textSize = badgeLayout.textSizePx
                badgeTextPaint.letterSpacing = badgeLayout.letterSpacing
                badgeTextPaint.getTextBounds(badgeLabel, 0, badgeLabel.length, badgeTextBounds)
                val drawX = badgeCenterX - (badgeTextBounds.left + badgeTextBounds.right) / 2f
                val drawY = headerCenterY - (badgeTextBounds.top + badgeTextBounds.bottom) / 2f
                canvas.drawText(badgeLabel, drawX, drawY, badgeTextPaint)
            } else {
                pillBgPaint.color = accentColor
                canvas.drawCircle(badgeCenterX, headerCenterY, badgeLayout.solidCircleRadiusPx, pillBgPaint)
            }

            val countText = "${group.items.size} 件"
            pillTextPaint.textSize = 12f * dp
            val groupPillPadX = 11f * dp
            val groupPillW = pillTextPaint.measureText(countText) + groupPillPadX * 2f
            val groupPillH = 24f * dp
            val groupPillRight = outerPad + cardWidth - cardInnerPad - headerHorizontalInset
            val groupPillRect = RectF(
                groupPillRight - groupPillW,
                headerCenterY - groupPillH / 2f,
                groupPillRight,
                headerCenterY + groupPillH / 2f
            )
            pillBgPaint.color = accentColor
            canvas.drawRoundRect(groupPillRect, groupPillH / 2f, groupPillH / 2f, pillBgPaint)
            pillTextPaint.color = 0xFFFFFFFF.toInt()
            val gpBaseY = groupPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
            canvas.drawText(countText, groupPillRect.left + groupPillPadX, gpBaseY, pillTextPaint)

            val titleStartX = badgeStartX + badgeBoxW + 10f * dp
            val maxTitleW = (groupPillRect.left - titleStartX - 8f * dp).coerceAtLeast(80f * dp)
            val ellipsizedStation = TextUtils.ellipsize(
                group.displayName,
                stationTitlePaint,
                maxTitleW,
                TextUtils.TruncateAt.END
            ).toString()
            val stBaseY = headerCenterY - (stationTitlePaint.descent() + stationTitlePaint.ascent()) / 2f
            canvas.drawText(ellipsizedStation, titleStartX, stBaseY, stationTitlePaint)

            var rowY = cursorY + cardInnerPad + groupHeaderH + groupHeaderBottomGap
            val innerCornerPx = 16f * dp
            group.items.forEach { item ->
                val rh = rowHeightFor(item)
                val rowRect = RectF(
                    outerPad + cardInnerPad,
                    rowY,
                    outerPad + cardWidth - cardInnerPad,
                    rowY + rh
                )
                val rowPath = buildAndroidAppleContinuousRectPath(
                    left = rowRect.left,
                    top = rowRect.top,
                    right = rowRect.right,
                    bottom = rowRect.bottom,
                    cornerRadiusPx = innerCornerPx
                )
                rowFillPaint.shader = LinearGradient(
                    rowRect.left,
                    rowRect.top,
                    rowRect.right,
                    rowRect.top,
                    intArrayOf(
                        accentComposeColor.copy(alpha = 0.08f).toArgb(),
                        0xEBFFFFFF.toInt(),
                        0xD9F8FAFC.toInt()
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(rowPath, rowFillPaint)
                canvas.drawPath(rowPath, rowBorderPaint)

                val rowLeft = rowRect.left + 16f * dp
                val rowRight = rowRect.right - 16f * dp
                val showRemark = includeRemarks && item.productName.isNotBlank()

                codePaint.textSize = when {
                    item.code.length >= 14 -> 18f * dp
                    item.code.length >= 11 -> 20f * dp
                    else -> 22f * dp
                }
                val maxCodeWidth = (rowRight - rowLeft).coerceAtLeast(120f * dp)
                val codeText = TextUtils.ellipsize(
                    item.code,
                    codePaint,
                    maxCodeWidth,
                    TextUtils.TruncateAt.END
                ).toString()

                val codeCenterY = if (showRemark) rowRect.top + 24f * dp else rowRect.centerY()
                val codeBaseY = codeCenterY - (codePaint.descent() + codePaint.ascent()) / 2f
                canvas.drawText(codeText, rowLeft, codeBaseY, codePaint)

                if (showRemark) {
                    val ellipsizedRemark = TextUtils.ellipsize(
                        item.productName,
                        remarkPaint,
                        rowRight - rowLeft,
                        TextUtils.TruncateAt.END
                    ).toString()
                    val remarkCenterY = rowRect.top + 47f * dp
                    val remarkBaseY = remarkCenterY - (remarkPaint.descent() + remarkPaint.ascent()) / 2f
                    canvas.drawText(ellipsizedRemark, rowLeft, remarkBaseY, remarkPaint)
                }

                rowY += rh + itemRowSpacing
            }

            cursorY += cardH + groupGap
        }

        return bitmap
    }
}
