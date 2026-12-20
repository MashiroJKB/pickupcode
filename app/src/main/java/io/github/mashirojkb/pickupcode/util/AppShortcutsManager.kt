package io.github.mashirojkb.pickupcode.util

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.loadAppleRoundedIconBitmapForWidget

data class AppShortcutOption(
    val id: String,
    val label: String,
    val platformType: IdentityCodeType? = null
)

/**
 * 桌面长按 App Shortcuts 动态管理器（支持自定义最多 4 个快捷入口：截图识码 / 添加取件码 / 任意平台身份码与订单）
 */
object AppShortcutsManager {

    const val MAX_SHORTCUTS = 4
    const val EMPTY_SHORTCUTS_SENTINEL = "__NONE__"

    const val ID_SCREENSHOT_OCR = "shortcut_screenshot_ocr"
    const val ID_QUICK_ADD = "shortcut_quick_add"
    const val PLATFORM_PREFIX = "shortcut_platform_"

    const val ACTION_SHORTCUT_OCR = "io.github.mashirojkb.pickupcode.shortcut.OCR"
    const val ACTION_SHORTCUT_QUICK_ADD = "io.github.mashirojkb.pickupcode.shortcut.QUICK_ADD"
    const val ACTION_SHORTCUT_PLATFORM = "io.github.mashirojkb.pickupcode.shortcut.PLATFORM"
    const val EXTRA_SHORTCUT_PLATFORM_TYPE = "extra_shortcut_platform_type"

    fun platformShortcutId(type: IdentityCodeType): String = "$PLATFORM_PREFIX${type.name}"

    fun availableOptions(supportsScreenshotOcr: Boolean = ScreenshotOcrHelper.isSupported): List<AppShortcutOption> =
        buildList {
            if (supportsScreenshotOcr) {
                add(AppShortcutOption(ID_SCREENSHOT_OCR, "截图识码"))
            }
            add(AppShortcutOption(ID_QUICK_ADD, "添加取件码"))
            IdentityCodeType.entries.forEach { type ->
                add(AppShortcutOption(platformShortcutId(type), type.title, type))
            }
        }

    fun defaultShortcutIds(supportsScreenshotOcr: Boolean = ScreenshotOcrHelper.isSupported): List<String> =
        if (supportsScreenshotOcr) {
            listOf(
                ID_SCREENSHOT_OCR,
                ID_QUICK_ADD,
                platformShortcutId(IdentityCodeType.TAOBAO),
                platformShortcutId(IdentityCodeType.PINDUODUO)
            )
        } else {
            listOf(
                ID_QUICK_ADD,
                platformShortcutId(IdentityCodeType.CAINIAO_APP),
                platformShortcutId(IdentityCodeType.TAOBAO),
                platformShortcutId(IdentityCodeType.PINDUODUO)
            )
        }

    fun normalizeShortcutIds(
        selectedIds: List<String>,
        supportsScreenshotOcr: Boolean = ScreenshotOcrHelper.isSupported
    ): List<String> {
        val validIds = availableOptions(supportsScreenshotOcr).map { it.id }.toSet()
        return selectedIds.filter { it in validIds }.distinct().take(MAX_SHORTCUTS)
    }

    fun syncDynamicShortcuts(
        context: Context,
        selectedIds: List<String>,
        useOriginalBrandIcons: Boolean = false
    ) {
        val appContext = context.applicationContext
        val optionMap = availableOptions().associateBy { it.id }
        val effectiveIds = normalizeShortcutIds(selectedIds)
        val shortcuts = effectiveIds.mapIndexedNotNull { rank, id ->
            val option = optionMap[id] ?: return@mapIndexedNotNull null
            val intent = when {
                id == ID_SCREENSHOT_OCR -> Intent(appContext, MainActivity::class.java).apply {
                    action = ACTION_SHORTCUT_OCR
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                id == ID_QUICK_ADD -> Intent(appContext, MainActivity::class.java).apply {
                    action = ACTION_SHORTCUT_QUICK_ADD
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                option.platformType != null -> Intent(appContext, MainActivity::class.java).apply {
                    action = ACTION_SHORTCUT_PLATFORM
                    putExtra(EXTRA_SHORTCUT_PLATFORM_TYPE, option.platformType.name)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                else -> return@mapIndexedNotNull null
            }

            val icon = if (option.platformType != null) {
                runCatching {
                    val bmp = loadAppleRoundedIconBitmapForWidget(
                        context = appContext,
                        type = option.platformType,
                        sizePx = 128,
                        useOriginalBrandIcons = useOriginalBrandIcons
                    )
                    IconCompat.createWithBitmap(bmp)
                }.getOrElse {
                    IconCompat.createWithResource(appContext, R.drawable.ic_stat_pickup_box)
                }
            } else {
                IconCompat.createWithResource(appContext, R.drawable.ic_stat_pickup_box)
            }

            val lang = AppLocalizer.getCachedLanguage(appContext)
            val localizedLabel = AppLocalizer.translate(option.label, lang)
            ShortcutInfoCompat.Builder(appContext, id)
                .setShortLabel(localizedLabel)
                .setLongLabel(localizedLabel)
                .setIcon(icon)
                .setIntent(intent)
                .setRank(rank)
                .build()
        }

        runCatching {
            if (shortcuts.isEmpty()) {
                ShortcutManagerCompat.setDynamicShortcuts(appContext, emptyList())
                ShortcutManagerCompat.removeAllDynamicShortcuts(appContext)
            } else {
                ShortcutManagerCompat.setDynamicShortcuts(appContext, shortcuts)
            }
        }
    }
}
