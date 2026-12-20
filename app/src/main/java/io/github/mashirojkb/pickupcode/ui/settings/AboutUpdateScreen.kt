package io.github.mashirojkb.pickupcode.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SupportPosterDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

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

    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val amberAccent = if (isDark) AppleOrangeDark else AppleOrangeLight
    val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFF7C3AED)
    val aboutAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val coolapkAccent = Color(0xFF11AB60)
    val supportAccent = if (isDark) Color(0xFFFF375F) else Color(0xFFFF2D55)

    var showSupportPosterDialog by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(
        title = SettingsSubPage.ABOUT_UPDATE.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "v4_signing_notice_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "升级前提示")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Info,
                                containerColor = amberAccent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "v4.0.0 签名变更提示",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "后续 v4.0.0 会切换正式签名，升级时需卸载旧版再装新版。升级前请先前往「数据与备份」导出备份，装好新版后恢复即可保留全部数据。",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "check_update_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "检查更新")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.SystemUpdateAlt,
                            iconColor = blueAccent,
                            title = "GitHub Release",
                            subtitle = null,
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
                            iconColor = greenAccent,
                            title = "蓝奏云",
                            subtitle = null,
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
                            iconColor = purpleAccent,
                            title = "Obtainium 追更",
                            subtitle = null,
                            trailingText = null,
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
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.Feedback,
                            iconColor = amberAccent,
                            title = "GitHub Issues",
                            subtitle = "提交 Bug、规则适配与功能建议",
                            trailingText = null,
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
                            icon = AppIcons.Public,
                            iconColor = coolapkAccent,
                            title = "酷安主页",
                            subtitle = "评论或私信反馈问题",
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

            item(key = "about_and_support_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "关于与支持")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsActionRow(
                            icon = AppIcons.Code,
                            iconColor = aboutAccent,
                            title = "GitHub 开源主页",
                            subtitle = null,
                            trailingText = null,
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
                            icon = AppIcons.Favorite,
                            iconColor = supportAccent,
                            title = "支持开发者",
                            subtitle = "扫码领红包",
                            trailingText = null,
                            isExternalLink = false,
                            showDivider = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSupportPosterDialog = true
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
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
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

    if (showSupportPosterDialog) {
        SupportPosterDialog(
            onDismiss = { showSupportPosterDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }
}
