package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 历史通知记录页：
 * - 支持一键重扫当前通知栏中未清除的通知；
 * - 展示开启权限后本机纯离线缓存的近 7 天疑似快递/含数字通知，支持整批或单条点击按当前规则重新提取；
 * - 严格纯本地存储，随时支持一键清空。
 */
@Composable
fun NotificationHistoryScreen(
    records: List<NotificationHistoryRecord>,
    hasNotificationAccess: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onRescanActiveNotifications: () -> Unit,
    onRescanAllHistory: () -> Unit,
    onRescanSingleRecord: (NotificationHistoryRecord) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val greenText = if (isDark) AppleGreenDark else AppleGreenTextLight
    val orangeAccent = if (isDark) AppleOrangeDark else AppleOrangeLight
    val redAccent = if (isDark) AppleRedDark else AppleRedLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    var showClearConfirm by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    SettingsSubPageScaffold(
        title = "历史通知记录",
        onBack = onBack,
        trailing = if (records.isNotEmpty()) {
            {
                Text(
                    text = "清空",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = redAccent,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.92f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showClearConfirm = true
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else {
            null
        },
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 扫描与重扫操作卡
            item(key = "notif_history_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                ) {
                    SettingsStandardActionRow(
                        icon = AppIcons.NotificationsActive,
                        badgeColor = if (hasNotificationAccess) greenAccent else orangeAccent,
                        title = "扫描当前通知栏",
                        subtitle = null,
                        trailingText = if (hasNotificationAccess) "立即扫描" else "去开启",
                        trailingColor = if (hasNotificationAccess) blueAccent else orangeAccent,
                        onClick = {
                            if (hasNotificationAccess) {
                                onRescanActiveNotifications()
                            } else {
                                onRequestNotificationAccess()
                            }
                        }
                    )
                    AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                    SettingsStandardActionRow(
                        icon = AppIcons.History,
                        badgeColor = blueAccent,
                        title = "重扫历史通知",
                        subtitle = null,
                        trailingText = if (records.isNotEmpty()) "${records.size} 条" else "暂无",
                        trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onRescanAllHistory
                    )
                }
            }

            // 2. 近 7 天本机疑似快递通知记录
            item(key = "notif_history_list_section") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "近 7 天疑似快递通知")
                    if (records.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                                .padding(horizontal = 18.dp, vertical = 28.dp)
                        ) {
                            Text(
                                text = "暂无历史通知记录",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                        ) {
                            records.forEachIndexed { idx, record ->
                                val timeText = remember(record.postTime) {
                                    timeFormatter.format(Date(record.postTime))
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsRowClick {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRescanSingleRecord(record)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            androidx.compose.material3.Text(
                                                text = record.appLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            androidx.compose.material3.Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val hasMatched = record.extractedCodes.isNotEmpty()
                                        val badgeBg = if (hasMatched) {
                                            greenAccent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                        } else {
                                            groupedSurface
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(AppleCorners.PillShape)
                                                .background(badgeBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            if (hasMatched) {
                                                androidx.compose.material3.Text(
                                                    text = record.extractedCodes.first(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = greenText,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            } else {
                                                Text(
                                                    text = "点此重扫",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    androidx.compose.material3.Text(
                                        text = record.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx < records.lastIndex) {
                                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                                }
                            }
                        }
                    }
                    SettingsSectionFooter(text = "仅本机离线留存疑似快递通知，点击条目可重新提取")
                }
            }
        }
    }

    if (showClearConfirm) {
        SpringGlassDialog(onDismissRequest = { showClearConfirm = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "清空历史通知记录",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "仅清除本机留存的历史通知记录，不影响待取与历史包裹。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss() },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            dismiss {
                                onClearHistory()
                            }
                        },
                        containerColor = redAccent,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "确认清空",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
