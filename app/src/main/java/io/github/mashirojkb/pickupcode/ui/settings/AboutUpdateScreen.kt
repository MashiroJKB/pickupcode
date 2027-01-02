package io.github.mashirojkb.pickupcode.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

@Composable
fun AboutUpdateScreen(
    appVersionName: String,
    editionLabel: String = "完整版",
    onFeedbackMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val listState = rememberLazyListState()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.ABOUT_UPDATE.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            userScrollEnabled = canScroll,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "check_update_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "检查更新")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.SystemUpdateAlt,
                            iconColor = SettingsBadgePalette.blue(isDark),
                            title = "GitHub Release",
                            trailingText = "v$appVersionName · $editionLabel",
                            isExternalLink = true,
                            showDivider = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, GITHUB_RELEASES_URL)) {
                                    onFeedbackMessage("未检测到可用浏览器")
                                }
                            }
                        )
                        SettingsActionRow(
                            icon = AppIcons.CloudDownload,
                            iconColor = SettingsBadgePalette.green(isDark),
                            title = "蓝奏云",
                            trailingText = "密码 $LANZOU_PASSWORD",
                            isExternalLink = true,
                            showDivider = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("蓝奏云密码", LANZOU_PASSWORD))
                                if (openUrlInDefaultBrowser(context, LANZOU_UPDATE_URL)) {
                                    onFeedbackMessage("已复制密码 $LANZOU_PASSWORD，正在打开蓝奏云")
                                } else {
                                    onFeedbackMessage("已复制密码 $LANZOU_PASSWORD，未检测到浏览器")
                                }
                            }
                        )
                        SettingsActionRow(
                            icon = AppIcons.Sync,
                            iconColor = SettingsBadgePalette.purple(isDark),
                            title = "Obtainium",
                            isExternalLink = true,
                            showDivider = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, OBTAINIUM_ADD_URL)) {
                                    onFeedbackMessage("未检测到可用浏览器或 Obtainium")
                                }
                            }
                        )
                    }
                }
            }

            item(key = "feedback_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "问题反馈")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.Feedback,
                            iconColor = SettingsBadgePalette.amber(isDark),
                            title = "GitHub Issues",
                            isExternalLink = true,
                            showDivider = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, GITHUB_ISSUES_URL)) {
                                    onFeedbackMessage("未检测到可用浏览器")
                                }
                            }
                        )
                        SettingsActionRow(
                            iconRes = R.drawable.ic_settings_qq_penguin,
                            iconColor = SettingsBadgePalette.teal(isDark),
                            title = "QQ 交流群",
                            trailingText = "PickupCode",
                            isExternalLink = true,
                            showDivider = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, QQ_GROUP_URL)) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("QQ 交流群", QQ_GROUP_URL))
                                    onFeedbackMessage("未检测到可用应用，已复制加群链接")
                                }
                            }
                        )
                    }
                }
            }

            item(key = "project_home_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "项目主页")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.Code,
                            iconColor = SettingsBadgePalette.indigo(isDark),
                            title = "GitHub",
                            isExternalLink = true,
                            showDivider = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, GITHUB_REPO_URL)) {
                                    onFeedbackMessage("未检测到可用浏览器")
                                }
                            }
                        )
                        SettingsActionRow(
                            iconRes = R.drawable.ic_settings_coolapk,
                            iconColor = SettingsBadgePalette.green(isDark),
                            title = "酷安",
                            trailingText = COOLAPK_USERNAME,
                            isExternalLink = true,
                            showDivider = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!openUrlInDefaultBrowser(context, COOLAPK_HOME_URL)) {
                                    onFeedbackMessage("未检测到可用浏览器")
                                }
                            }
                        )
                    }
                }
            }

            item(key = "icon_copyright_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "图标与版权声明")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                            .padding(AppleCorners.SettingsRowPadding),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "应用内涉及的第三方平台名称及图标版权归各自权利人所有，仅用于本地快捷跳转识别。",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "本项目遵循 MIT + NO CLAUDE (MITNC-1.0) 协议，严格零联网权限，不收集或上传任何用户数据。",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
