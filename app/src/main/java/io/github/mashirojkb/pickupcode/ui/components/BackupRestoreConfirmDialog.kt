package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.backup.BackupRestoreMode
import io.github.mashirojkb.pickupcode.data.backup.BackupRestoreOptions
import io.github.mashirojkb.pickupcode.data.backup.BackupRestorePreview
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 备份恢复确认弹窗（支持「覆盖恢复」与「合并恢复」双模式切换）：
 * - 展示当前设备 vs 备份文件的待取、已取和规则数量；
 * - 覆盖模式保留清空风险红框警示；
 * - 合并模式保留本机现有记录并去重补录，额外提供「同时应用备份中的设置」可选勾选（默认不勾选）。
 */
@Composable
fun BackupRestoreConfirmDialog(
    preview: BackupRestorePreview,
    isRestoring: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (BackupRestoreOptions) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val panelBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val dangerRed = if (isDark) AppleRedDark else AppleRedLight
    val primaryBlue = MaterialTheme.colorScheme.primary
    var selectedModeIndex by remember(preview) { mutableIntStateOf(0) }
    var applySettingsOnMerge by remember(preview) { mutableStateOf(false) }
    val isMergeMode = selectedModeIndex == 1

    val willClearPending = !isMergeMode && preview.currentPendingCount > 0 && preview.backupPendingCount == 0
    val willClearPickedUp = !isMergeMode && preview.currentPickedUpCount > 0 && preview.backupPickedUpCount == 0
    val willClearRules = (!isMergeMode || applySettingsOnMerge) && preview.currentRuleCount > 0 && preview.backupRuleCount == 0
    val hasClearRisk = willClearPending || willClearPickedUp || willClearRules

    SpringGlassDialog(
        onDismissRequest = { if (!isRestoring) onDismiss() },
        dismissEnabled = !isRestoring
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "确认恢复备份",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            LiquidSegmentedControl(
                options = listOf("覆盖恢复", "合并恢复"),
                selectedIndex = selectedModeIndex,
                onSelectIndex = { if (!isRestoring) selectedModeIndex = it },
                accentColor = primaryBlue,
                height = 38.dp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isMergeMode) {
                    "保留本机已有包裹并去重补录备份记录，缺失的快递房规则将自动补齐。"
                } else {
                    "将用备份文件替换当前全部包裹记录、快递房规则与偏好设置。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(panelBg, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompareHeaderRow()
                CompareMetricRow(
                    label = "待取包裹",
                    currentCount = preview.currentPendingCount,
                    backupCount = preview.backupPendingCount,
                    highlightDanger = willClearPending,
                    dangerColor = dangerRed
                )
                CompareMetricRow(
                    label = "历史已取",
                    currentCount = preview.currentPickedUpCount,
                    backupCount = preview.backupPickedUpCount,
                    highlightDanger = willClearPickedUp,
                    dangerColor = dangerRed
                )
                CompareMetricRow(
                    label = "快递房规则",
                    currentCount = preview.currentRuleCount,
                    backupCount = preview.backupRuleCount,
                    highlightDanger = willClearRules,
                    dangerColor = dangerRed
                )
            }

            AnimatedVisibility(
                visible = isMergeMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(panelBg, AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                        .settingsRowClick(enabled = !isRestoring) {
                            applySettingsOnMerge = !applySettingsOnMerge
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    AppleAnimatedCheckCircle(
                        isSelected = applySettingsOnMerge,
                        activeColor = primaryBlue,
                        unselectedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        contentDescriptionText = "同时应用备份中的设置",
                        onToggle = {
                            if (!isRestoring) {
                                applySettingsOnMerge = !applySettingsOnMerge
                            }
                        },
                        size = 22.dp,
                        enabled = !isRestoring
                    )
                    Text(
                        text = "同时应用备份中的设置",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!preview.payload.hasProcessedSources) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f),
                            shape = AppleCorners.InnerCardShape
                        )
                        .clip(AppleCorners.InnerCardShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "提示：此文件为旧版备份（不含防重记录），恢复后近期删除的旧短信可能会被重新扫入。",
                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (hasClearRisk) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = dangerRed.copy(alpha = if (isDark) 0.20f else 0.10f),
                            shape = AppleCorners.InnerCardShape
                        )
                        .clip(AppleCorners.InnerCardShape)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    val parts = buildList {
                        if (willClearPending) add("${preview.currentPendingCount} 条待取")
                        if (willClearPickedUp) add("${preview.currentPickedUpCount} 条历史")
                        if (willClearRules) add("${preview.currentRuleCount} 条规则")
                    }
                    Text(
                        text = "注意：此备份将清空当前 ${parts.joinToString("、")}，操作不可撤销。",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = dangerRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(panelBg, AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(enabled = !isRestoring, pressedScale = 0.96f) {
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(
                            color = if (hasClearRisk) dangerRed else primaryBlue,
                            shape = AppleCorners.PillShape
                        )
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(enabled = !isRestoring, pressedScale = 0.96f) {
                            onConfirm(
                                BackupRestoreOptions(
                                    mode = if (isMergeMode) BackupRestoreMode.MERGE else BackupRestoreMode.OVERWRITE,
                                    applySettingsOnMerge = isMergeMode && applySettingsOnMerge
                                )
                            )
                        }
                ) {
                    Text(
                        text = when {
                            isRestoring -> "恢复中…"
                            isMergeMode -> "确认合并恢复"
                            else -> "确认覆盖恢复"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareHeaderRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "数据类型",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "当前",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = "备份",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
    }
}

@Composable
private fun CompareMetricRow(
    label: String,
    currentCount: Int,
    backupCount: Int,
    highlightDanger: Boolean,
    dangerColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$currentCount",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = "$backupCount",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlightDanger) dangerColor else MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(56.dp)
        )
    }
}

/**
 * 冷启动中断恢复失败时的写入保护弹窗：
 * 暂停新写库并提供「重试恢复」「导出当前备份」「放弃旧快照继续」三个安全脱困出口。
 */
@Composable
fun StartupRecoveryBlockedDialog(
    isBusy: Boolean,
    onRetryRecovery: () -> Unit,
    onExportCurrentBackup: () -> Unit,
    onAbandonSnapshot: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val primaryBlue = MaterialTheme.colorScheme.primary
    val dangerRed = if (isDark) AppleRedDark else AppleRedLight
    val neutralBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.72f)

    SpringGlassDialog(
        onDismissRequest = {},
        dismissEnabled = false
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "待恢复的备份快照",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "检测到上次恢复未完整结束，已暂停新写入以防覆盖数据。请先重试恢复，或导出当前备份后再决定是否放弃旧快照。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(primaryBlue, AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(enabled = !isBusy, pressedScale = 0.96f) {
                        onRetryRecovery()
                    }
            ) {
                Text(
                    text = if (isBusy) "正在处理..." else "重试恢复",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(neutralBg, AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(enabled = !isBusy, pressedScale = 0.96f) {
                        onExportCurrentBackup()
                    }
            ) {
                Text(
                    text = "导出当前备份",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(dangerRed.copy(alpha = if (isDark) 0.22f else 0.12f), AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(enabled = !isBusy, pressedScale = 0.96f) {
                        onAbandonSnapshot()
                    }
            ) {
                Text(
                    text = "放弃旧快照继续",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = dangerRed
                )
            }
        }
    }
}
