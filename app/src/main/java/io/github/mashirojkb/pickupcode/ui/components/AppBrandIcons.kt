package io.github.mashirojkb.pickupcode.ui.components

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.theme.buildAndroidAppleContinuousRectPath
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleContinuous
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled

internal enum class BrandCornerBadge {
    NONE,
    BARCODE,
    PARCEL
}

/**
 * 全平台统一纯矢量极简角标规范：
 * - 开启「共用原图标」后一律隐藏角标（NONE）；
 * - 所有「身份码」入口（菜鸟身份码 / 淘宝身份码 / 拼多多身份码 / 京东身份码）统一展示极简条形码角标（BARCODE）；
 * - 「拼多多待取件」展示同规格极简小包裹角标（PARCEL），与「拼多多身份码」和「拼多多待收货」清晰区分；
 * - 所有「订单 / 查件 / App」入口保持纯净原图标（NONE）。
 */
internal fun resolveBrandCornerBadge(
    type: IdentityCodeType,
    useOriginalBrandIcons: Boolean
): BrandCornerBadge {
    if (useOriginalBrandIcons) return BrandCornerBadge.NONE
    return when {
        type.isIdentityCodeEntry -> BrandCornerBadge.BARCODE
        type == IdentityCodeType.PINDUODUO -> BrandCornerBadge.PARCEL
        else -> BrandCornerBadge.NONE
    }
}

private fun badgeDrawableRes(badge: BrandCornerBadge): Int? = when (badge) {
    BrandCornerBadge.BARCODE -> R.drawable.ic_badge_barcode
    BrandCornerBadge.PARCEL -> R.drawable.ic_badge_parcel
    BrandCornerBadge.NONE -> null
}

private fun buildAndroidAppleSquirclePath(sizePx: Float): AndroidPath {
    return buildAndroidAppleContinuousRectPath(
        left = 0f,
        top = 0f,
        right = sizePx,
        bottom = sizePx,
        cornerRadiusPx = sizePx * 0.2237f
    )
}

internal fun brandDrawableRes(type: IdentityCodeType): Int = when (type) {
    IdentityCodeType.CAINIAO_APP, IdentityCodeType.CAINIAO -> R.drawable.ic_brand_cainiao_app
    IdentityCodeType.TAOBAO, IdentityCodeType.TAOBAO_ORDER -> R.drawable.ic_brand_taobao
    IdentityCodeType.PINDUODUO_ID_CODE,
    IdentityCodeType.PINDUODUO,
    IdentityCodeType.PINDUODUO_ORDER -> R.drawable.ic_brand_pinduoduo
    IdentityCodeType.JD, IdentityCodeType.JD_ORDER -> R.drawable.ic_brand_jd
    IdentityCodeType.DOUYIN -> R.drawable.ic_brand_douyin
    IdentityCodeType.XIAOHONGSHU -> R.drawable.ic_brand_xiaohongshu
    IdentityCodeType.DEWU -> R.drawable.ic_brand_dewu
    IdentityCodeType.VIPSHOP -> R.drawable.ic_brand_vipshop
    IdentityCodeType.BILIBILI -> R.drawable.ic_brand_bilibili
    IdentityCodeType.KUAISHOU -> R.drawable.ic_brand_kuaishou
    IdentityCodeType.MEITUAN -> R.drawable.ic_brand_meituan
    IdentityCodeType.ALIBABA_1688 -> R.drawable.ic_brand_alibaba_1688
    IdentityCodeType.TAOBAO_SHANGOU -> R.drawable.ic_brand_taobao_shangou
}

/**
 * 在桌面小组件高倍抗锯齿 Canvas 上叠加纯矢量角标（配 1.5dp 浅/深色自适应切口描边）
 */
private fun drawAndroidCornerBadge(
    context: Context,
    canvas: AndroidCanvas,
    sizePx: Float,
    isDark: Boolean,
    badgeResId: Int
) {
    if (sizePx <= 0f) return
    val radius = sizePx * 0.21f
    val ringWidth = sizePx * 0.036f // ~1.5dp at 42dp icon
    val inset = sizePx * 0.022f
    val cx = sizePx - radius - inset
    val cy = sizePx - radius - inset

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) AndroidColor.rgb(0x1C, 0x1C, 0x1E) else AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius + ringWidth, ringPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) AndroidColor.rgb(0x2C, 0x2C, 0x2E) else AndroidColor.rgb(0xF5, 0xF5, 0xF7)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, fillPaint)

    val drawable = ContextCompat.getDrawable(context, badgeResId)?.mutate() ?: return
    val glyphTint = if (isDark) AndroidColor.WHITE else AndroidColor.rgb(0x1C, 0x1C, 0x1E)
    drawable.colorFilter = PorterDuffColorFilter(glyphTint, PorterDuff.Mode.SRC_IN)
    val iconHalf = (radius * 0.66f).toInt().coerceAtLeast(1)
    drawable.setBounds(
        (cx - iconHalf).toInt(),
        (cy - iconHalf).toInt(),
        (cx + iconHalf).toInt(),
        (cy + iconHalf).toInt()
    )
    drawable.draw(canvas)
}

/**
 * 全平台原生应用图标组件（Apple 连续圆角裁剪 + 纯矢量极简条形码角标 + 1.5dp 切口描边）
 */
@Composable
fun AppBrandIcon(
    type: IdentityCodeType,
    size: Dp = 46.dp,
    useOriginalBrandIcons: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val badge = resolveBrandCornerBadge(type, useOriginalBrandIcons)
    val reducedMotion = rememberReducedMotionEnabled()
    var lastVisibleBadge by remember(type) { mutableStateOf(badge) }
    if (badge != BrandCornerBadge.NONE) {
        lastVisibleBadge = badge
    }
    val showBadge = badge != BrandCornerBadge.NONE
    val animatedBadgeProgress by animateFloatAsState(
        targetValue = if (showBadge) 1f else 0f,
        animationSpec = if (showBadge) CONTROL_POP_SPRING else CONTROL_SETTLE_SPRING,
        label = "brand_corner_badge_progress"
    )
    val effectiveProgress = if (reducedMotion) (if (showBadge) 1f else 0f) else animatedBadgeProgress

    Box(modifier = modifier.size(size)) {
        Image(
            painter = painterResource(id = brandDrawableRes(type)),
            contentDescription = type.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (size <= 32.dp) {
                        Modifier.clipAppleContinuous(io.github.mashirojkb.pickupcode.ui.theme.AppleCorners.SettingsIconCorner)
                    } else {
                        Modifier.clipAppleIconSquircle()
                    }
                )
        )
        val badgeResId = badgeDrawableRes(lastVisibleBadge)
        if (badgeResId != null && effectiveProgress > 0.005f) {
            val badgeDiameter = (size * 0.42f).coerceAtLeast(16.dp)
            val cutoutRingColor = if (isDark) Color(0xFF1C1C1E) else Color.White
            val badgeBgColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF5F5F7)
            val badgeTint = if (isDark) Color.White else Color(0xFF1C1C1E)
            val badgeScale = 0.45f + 0.55f * effectiveProgress.coerceAtLeast(0f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
                    .size(badgeDiameter)
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                        alpha = effectiveProgress.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(badgeBgColor)
                    .border(width = 1.5.dp, color = cutoutRingColor, shape = CircleShape)
                    .padding(3.dp)
            ) {
                Icon(
                    painter = painterResource(id = badgeResId),
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * 为桌面液态玻璃小组件生成统一 Apple 连续圆角抗锯齿裁剪的高清应用图标 Bitmap，
 * 同步渲染纯矢量条形码角标（配 1.5dp 浅/深色切口描边）。
 */
fun loadAppleRoundedIconBitmapForWidget(
    context: Context,
    type: IdentityCodeType,
    sizePx: Int = 144,
    useOriginalBrandIcons: Boolean = false
): Bitmap {
    val drawableRes = brandDrawableRes(type)
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val squirclePath = buildAndroidAppleSquirclePath(sizePx.toFloat())

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
    val decoded = if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
        var sampleSize = 1
        while (boundsOpts.outWidth / (sampleSize * 2) >= sizePx &&
            boundsOpts.outHeight / (sampleSize * 2) >= sizePx
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
    } else {
        null
    }

    val sourceBitmap = decoded ?: run {
        val drawable = ContextCompat.getDrawable(context, drawableRes)
        if (drawable != null) {
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also { bmp ->
                val bmpCanvas = AndroidCanvas(bmp)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(bmpCanvas)
            }
        } else {
            null
        }
    }

    if (sourceBitmap != null) {
        val bw = sourceBitmap.width.toFloat().coerceAtLeast(1f)
        val bh = sourceBitmap.height.toFloat().coerceAtLeast(1f)
        val target = sizePx.toFloat()
        val scale = maxOf(target / bw, target / bh)
        val dx = (target - bw * scale) * 0.5f
        val dy = (target - bh * scale) * 0.5f

        val shader = BitmapShader(sourceBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(dx, dy)
                }
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
        }
        canvas.drawPath(squirclePath, paint)
        sourceBitmap.recycle()
    } else {
        val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.GRAY
        }
        canvas.drawPath(squirclePath, fallbackPaint)
    }
    val badge = resolveBrandCornerBadge(type, useOriginalBrandIcons)
    val badgeResId = badgeDrawableRes(badge)
    if (badgeResId != null) {
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = nightMode == Configuration.UI_MODE_NIGHT_YES
        drawAndroidCornerBadge(context, canvas, sizePx.toFloat(), isDark, badgeResId)
    }
    return output
}
