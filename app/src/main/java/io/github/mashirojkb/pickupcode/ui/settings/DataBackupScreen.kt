package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.AllTimeSmsScanUiState
import io.github.mashirojkb.pickupcode.ui.components.AppleAnimatedCheckCircle
import io.github.mashirojkb.pickupcode.ui.components.AppleLinearProgressBar
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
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
    hasSmsPermission: Boolean,
    allTimeSmsScanState: AllTimeSmsScanUiState,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onStartAllTimeSmsScan: (includeDismissed: Boolean) -> Unit,
    onStopAllTimeSmsScanJob: () -> Unit = {},
    onCancelAllTimeSmsScan: () -> Unit,
    onDismissAllTimeSmsScanResult: () -> Unit,
    onClearPickedUpHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val orangeAccent = if (isDark) AppleOrangeDark else AppleOrangeLight
    val redAccent = if (isDark) AppleRedDark else AppleRedLight

    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showAllTimeScanDialog by remember { mutableStateOf(false) }
    var includeDismissedInScan by remember { mutableStateOf(false) }

    val isScanDialogVisible = showAllTimeScanDialog ||
        allTimeSmsScanState.isScanning ||
        allTimeSmsScanState.finishedResult != null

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
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.CloudUpload,
                            badgeColor = blueAccent,
                            title = "导出备份文件",
                            subtitle = null,
                            trailingText = "JSON",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onExportBackup
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.CloudDownload,
                            badgeColor = greenAccent,
                            title = "从备份文件恢复",
                            subtitle = null,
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
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.History,
                            badgeColor = orangeAccent,
                            title = "扫描全部历史短信",
                            subtitle = null,
                            trailingText = if (allTimeSmsScanState.isScanning) "扫描中" else null,
                            trailingColor = if (allTimeSmsScanState.isScanning) {
                                blueAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            onClick = {
                                if (!hasSmsPermission) {
                                    onRequestSmsPermission()
                                } else {
                                    if (!allTimeSmsScanState.isScanning && allTimeSmsScanState.finishedResult == null) {
                                        includeDismissedInScan = false
                                    }
                                    showAllTimeScanDialog = true
                                }
                            }
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.DeleteSweep,
                            badgeColor = redAccent,
                            title = "清空历史包裹",
                            subtitle = null,
                            trailingText = if (pickedUpCount > 0) "${pickedUpCount} 条" else "暂无",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (isScanDialogVisible) {
        val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
        val finished = allTimeSmsScanState.finishedResult
        var isCancellingScan by remember { mutableStateOf(false) }
        val activeStep = when {
            allTimeSmsScanState.isScanning || isCancellingScan -> AllTimeScanDialogStep.SCANNING
            finished != null -> AllTimeScanDialogStep.COMPLETED
            else -> AllTimeScanDialogStep.CONFIRM
        }

        LaunchedEffect(activeStep) {
            if (activeStep == AllTimeScanDialogStep.COMPLETED) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }

        SpringGlassDialog(
            onDismissRequest = {
                if (!allTimeSmsScanState.isScanning) {
                    isCancellingScan = false
                    showAllTimeScanDialog = false
                    onDismissAllTimeSmsScanResult()
                }
            },
            dismissEnabled = !allTimeSmsScanState.isScanning && !isCancellingScan
        ) {
            AnimatedContent(
                targetState = activeStep,
                transitionSpec = {
                    materialFadeThrough(
                        durationMillis = 210,
                        initialScale = 0.96f
                    ) using SizeTransform(clip = false) { _, _ ->
                        spring(
                            dampingRatio = 0.88f,
                            stiffness = 420f
                        )
                    }
                },
                label = "all_time_sms_scan_step_morph",
                modifier = Modifier.fillMaxWidth()
            ) { step ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (step) {
                        AllTimeScanDialogStep.SCANNING -> {
                            val total = allTimeSmsScanState.totalMessages
                            val scanned = allTimeSmsScanState.scannedMessages
                            val progress: Float? = if (total > 0) {
                                (scanned.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            val percentInt = if (total > 0) {
                                ((scanned * 100L) / total).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "正在扫描历史短信",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (total > 0) {
                                    RollingCounterText(
                                        count = percentInt,
                                        suffix = "%",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = blueAccent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            AppleLinearProgressBar(
                                progress = progress,
                                accentColor = blueAccent,
                                trackColor = groupedSurface,
                                height = 5.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (total > 0) {
                                        "已扫描 $scanned / $total 条短信"
                                    } else {
                                        "已扫描 $scanned 条短信"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "历史 +${allTimeSmsScanState.addedHistoryCount} · 待取 +${allTimeSmsScanState.addedPendingCount}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = blueAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            LiquidGlassCapsuleButton(
                                onClick = {
                                    if (!isCancellingScan) {
                                        isCancellingScan = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        // 立即中止后台扫描协程防止动画期间继续写库，同时冻结画面平滑退场后再复位 UI
                                        onStopAllTimeSmsScanJob()
                                        dismiss {
                                            isCancellingScan = false
                                            showAllTimeScanDialog = false
                                            onCancelAllTimeSmsScan()
                                        }
                                    }
                                },
                                containerColor = groupedSurface,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "取消扫描",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        AllTimeScanDialogStep.COMPLETED -> {
                            val res = finished
                            val isIncomplete = res != null && !res.isComplete
                            val baseSummary = when {
                                res == null || res.totalAdded == 0 ->
                                    "已扫描 ${res?.scannedMessages ?: 0} 条短信，未发现新的包裹记录。"
                                res.addedHistoryCount > 0 && res.addedPendingCount > 0 ->
                                    "已扫描 ${res.scannedMessages} 条短信，补录 ${res.addedHistoryCount} 条历史包裹、${res.addedPendingCount} 条待取快递。"
                                res.addedHistoryCount > 0 ->
                                    "已扫描 ${res.scannedMessages} 条短信，补录 ${res.addedHistoryCount} 条历史包裹。"
                                else ->
                                    "已扫描 ${res.scannedMessages} 条短信，新增 ${res.addedPendingCount} 条待取快递。"
                            }
                            val extraDetail = buildList {
                                if (res != null && res.failedMessages > 0) {
                                    add("跳过 ${res.failedMessages} 条解析异常短信。")
                                }
                                if (isIncomplete) {
                                    val errMsg = res.errorMessage
                                    if (!errMsg.isNullOrBlank()) {
                                        add(errMsg)
                                    }
                                }
                            }.joinToString(" ")
                            val summaryText = if (extraDetail.isNotEmpty()) "$baseSummary $extraDetail" else baseSummary
                            var checkRevealed by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) {
                                checkRevealed = true
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isIncomplete) {
                                    androidx.compose.material3.Icon(
                                        imageVector = AppIcons.Info,
                                        contentDescription = "扫描未完整完成",
                                        tint = orangeAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    AppleAnimatedCheckCircle(
                                        isSelected = checkRevealed,
                                        activeColor = greenAccent,
                                        unselectedBorderColor = greenAccent.copy(alpha = 0.28f),
                                        contentDescriptionText = "扫描完成",
                                        onToggle = {},
                                        size = 26.dp,
                                        enabled = false
                                    )
                                }
                                Text(
                                    text = if (isIncomplete) "扫描未完整完成" else "扫描完成",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dismiss {
                                        showAllTimeScanDialog = false
                                        onDismissAllTimeSmsScanResult()
                                    }
                                },
                                containerColor = blueAccent,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "完成",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        AllTimeScanDialogStep.CONFIRM -> {
                            Text(
                                text = "扫描全部历史短信",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "7 天前的自动归入历史包裹，近 7 天的放入待取，不会自动新建快递房。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppleCorners.InnerCardShape)
                                    .background(groupedSurface)
                                    .clickable { includeDismissedInScan = !includeDismissedInScan }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "重新导入已删除/清空的记录",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                LiquidSwitch(
                                    checked = includeDismissedInScan,
                                    onCheckedChange = { includeDismissedInScan = it }
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = { dismiss { showAllTimeScanDialog = false } },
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
                                        onStartAllTimeSmsScan(includeDismissedInScan)
                                    },
                                    containerColor = blueAccent,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "开始扫描",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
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

private enum class AllTimeScanDialogStep {
    CONFIRM,
    SCANNING,
    COMPLETED
}
