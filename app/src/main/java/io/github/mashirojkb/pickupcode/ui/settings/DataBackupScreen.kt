package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

@Composable
fun DataBackupScreen(
    pickedUpCount: Int,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearPickedUpHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val redAccent = if (isDark) AppleRedDark else AppleRedLight

    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(
        title = SettingsSubPage.DATA_BACKUP.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "local_backup_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "本地全量备份")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.CloudUpload,
                            badgeColor = blueAccent,
                            title = "导出备份文件",
                            subtitle = "规则、设置与全部包裹记录",
                            trailingText = "JSON",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onExportBackup
                        )
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.CloudDownload,
                            badgeColor = greenAccent,
                            title = "从备份文件恢复",
                            subtitle = "选择本地 JSON 备份覆盖恢复",
                            trailingText = null,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onImportBackup
                        )
                    }
                }
            }

            item(key = "history_cleanup_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "历史记录")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.DeleteSweep,
                            badgeColor = redAccent,
                            title = "清空历史包裹",
                            subtitle = if (pickedUpCount > 0) "当前共 $pickedUpCount 条已取记录" else "暂无历史包裹记录",
                            trailingText = if (pickedUpCount > 0) "清空" else null,
                            trailingColor = redAccent,
                            onClick = {
                                if (pickedUpCount > 0) {
                                    showClearHistoryConfirm = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
        SpringGlassDialog(onDismissRequest = { showClearHistoryConfirm = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "清空全部历史包裹？",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "将删除 $pickedUpCount 条已取记录，不影响当前待取快递。",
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
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dismiss { onClearPickedUpHistory() }
                        },
                        containerColor = redAccent,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "确认清空",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
