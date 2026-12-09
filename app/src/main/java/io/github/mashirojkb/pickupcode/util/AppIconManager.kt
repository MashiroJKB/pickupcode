package io.github.mashirojkb.pickupcode.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import io.github.mashirojkb.pickupcode.R

enum class AppIconStyle(
    val aliasClassName: String,
    val displayName: String,
    val subtitle: String,
    @get:DrawableRes val foregroundDrawableRes: Int
) {
    HARA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHaraAlias",
        displayName = "原研哉",
        subtitle = "原生牛皮纸箱",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hara
    ),
    MONDRIAN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMondrianAlias",
        displayName = "蒙德里安",
        subtitle = "经典三原色构图",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_mondrian
    )
}

internal fun resolveAppIconStyleFromStates(states: Map<AppIconStyle, Int>): AppIconStyle {
    AppIconStyle.entries.firstOrNull { style ->
        states[style] == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }?.let { return it }

    // 首次安装时各组件状态为 COMPONENT_ENABLED_STATE_DEFAULT，由 Manifest 默认启用 HARA
    val defaultState = states[AppIconStyle.HARA]
    if (defaultState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
        return AppIconStyle.HARA
    }
    return AppIconStyle.entries.firstOrNull { style ->
        states[style] != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    } ?: AppIconStyle.HARA
}

/**
 * 严格遵循「先启用目标 alias，再禁用其余 alias」顺序，避免国产 ROM 桌面瞬间失去 Launcher 入口。
 */
internal fun buildIconAliasSwitchPlan(target: AppIconStyle): List<Pair<AppIconStyle, Int>> {
    val plan = ArrayList<Pair<AppIconStyle, Int>>(AppIconStyle.entries.size)
    plan.add(target to PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
    AppIconStyle.entries.forEach { style ->
        if (style != target) {
            plan.add(style to PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }
    return plan
}

object AppIconManager {

    fun getActiveIconStyle(context: Context): AppIconStyle {
        val pm = context.packageManager
        val pkg = context.packageName
        val states = AppIconStyle.entries.associateWith { style ->
            runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        return resolveAppIconStyleFromStates(states)
    }

    /**
     * 切换桌面图标。若目标风格已是当前生效态则幂等返回 false；实际切换返回 true。
     */
    fun switchAppIcon(context: Context, target: AppIconStyle): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val current = getActiveIconStyle(context)
        val targetState = runCatching {
            pm.getComponentEnabledSetting(ComponentName(pkg, target.aliasClassName))
        }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        val hasOtherEnabled = AppIconStyle.entries.any { style ->
            style != target && runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        if (current == target && !hasOtherEnabled &&
            (targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (target == AppIconStyle.HARA && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT))
        ) {
            return false
        }

        buildIconAliasSwitchPlan(target).forEach { (style, desiredState) ->
            pm.setComponentEnabledSetting(
                ComponentName(pkg, style.aliasClassName),
                desiredState,
                PackageManager.DONT_KILL_APP
            )
        }
        return true
    }
}
