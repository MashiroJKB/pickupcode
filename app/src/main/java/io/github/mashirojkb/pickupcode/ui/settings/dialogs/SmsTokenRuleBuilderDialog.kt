package io.github.mashirojkb.pickupcode.ui.settings.dialogs

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.data.parser.SmsRuleTokenizer
import io.github.mashirojkb.pickupcode.data.parser.SmsRuleTokenizer.TokenMark
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogCloseCircleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.home.StationSelectorChip
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * Phase 3.1：点选短信词块可视化建规则弹窗
 * - 粘贴短信 / 一键读取剪贴板，纯本地切分为可点击词块；
 * - 点击词块三态轮换：未选 → 驿站关键词 → 屏蔽误识别词；
 * - 下方实时调用 PickupMessageParser.diagnose 预览提取结果与归属快递房；
 * - 严格遵守全局规范：标题下方不加任何注释性质副标题。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsTokenRuleBuilderDialog(
    stationRules: List<StationRule>,
    excludedCodeTokens: List<String>,
    fixedTargetStationNumber: Int? = null,
    initialSmsText: String = "",
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onApply: (
        targetStationNumber: Int?,
        newStationName: String,
        stationKeywords: List<String>,
        excludedTokens: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val excludeRed = if (isDark) AppleRedDark else AppleRedLight
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight

    var smsText by remember { mutableStateOf(initialSmsText) }
    val tokenMarks = remember { mutableStateMapOf<String, TokenMark>() }

    // 自由模式（fixedTargetStationNumber == null）下可选已有快递房或新建（null 表示新建）
    var selectedTargetStation by remember(fixedTargetStationNumber, stationRules) {
        mutableStateOf(
            fixedTargetStationNumber ?: stationRules.firstOrNull()?.stationNumber
        )
    }
    var newStationName by remember { mutableStateOf("") }

    val tokens = remember(smsText) { SmsRuleTokenizer.tokenize(smsText) }
    val markedKeywords = tokens.filter { tokenMarks[it] == TokenMark.STATION_KEYWORD }
    val markedExclusions = tokens.filter { tokenMarks[it] == TokenMark.EXCLUDED_TOKEN }

    val (previewRules, previewExclusions) = remember(
        stationRules,
        excludedCodeTokens,
        selectedTargetStation,
        newStationName,
        markedKeywords,
        markedExclusions
    ) {
        SmsRuleTokenizer.buildPreviewRulesAndExclusions(
            baseRules = stationRules,
            baseExcludedTokens = excludedCodeTokens,
            targetStationNumber = selectedTargetStation,
            newStationName = newStationName,
            markedStationKeywords = markedKeywords,
            markedExcludedTokens = markedExclusions
        )
    }

    val diagnostic = remember(smsText, previewRules, previewExclusions) {
        PickupMessageParser.diagnose(smsText, previewRules, previewExclusions)
    }

    val hasAnyMarks = markedKeywords.isNotEmpty() || markedExclusions.isNotEmpty()

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 顶部标题栏：标题 + 一键粘贴 + 关闭按钮（无标题下副标题）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "从短信点选词块",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(32.dp)
                            .background(primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f), AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.94f) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = clipboard?.primaryClip
                                val clipText = if (clip != null && clip.itemCount > 0) {
                                    clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                } else {
                                    ""
                                }
                                if (clipText.isNotBlank()) {
                                    smsText = clipText
                                    tokenMarks.clear()
                                } else {
                                    onFeedbackMessage("剪贴板暂无内容")
                                }
                            }
                            .padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ContentPaste,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "粘贴",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryColor,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    DialogCloseCircleButton(onClick = { dismiss() })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = smsText,
                    onValueChange = {
                        smsText = it
                        tokenMarks.keys.retainAll(SmsRuleTokenizer.tokenize(it).toSet())
                    },
                    placeholder = { Text("粘贴任意快递短信，点选下方词块建规则") },
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(AppleCorners.InnerCard),
                    modifier = Modifier.fillMaxWidth()
                )

                if (tokens.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    // 状态色图例行
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "驿站关键词",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(excludeRed)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "屏蔽误识别",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .padding(10.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            tokens.forEach { token ->
                                val mark = tokenMarks[token] ?: TokenMark.NONE
                                val chipBg by animateColorAsState(
                                    targetValue = when (mark) {
                                        TokenMark.NONE -> if (isDark) Color(0xFF3A3A3C) else Color.White
                                        TokenMark.STATION_KEYWORD -> primaryColor
                                        TokenMark.EXCLUDED_TOKEN -> excludeRed
                                    },
                                    animationSpec = tween(140, easing = FastOutSlowInEasing),
                                    label = "token_chip_bg"
                                )
                                val chipFg by animateColorAsState(
                                    targetValue = when (mark) {
                                        TokenMark.NONE -> MaterialTheme.colorScheme.onSurface
                                        TokenMark.STATION_KEYWORD, TokenMark.EXCLUDED_TOKEN -> Color.White
                                    },
                                    animationSpec = tween(140, easing = FastOutSlowInEasing),
                                    label = "token_chip_fg"
                                )
                                Box(
                                    modifier = Modifier
                                        .background(chipBg, AppleCorners.PillShape)
                                        .clip(AppleCorners.PillShape)
                                        .appleBounceClick(pressedScale = 0.93f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            tokenMarks[token] = when (mark) {
                                                TokenMark.NONE -> TokenMark.STATION_KEYWORD
                                                TokenMark.STATION_KEYWORD -> TokenMark.EXCLUDED_TOKEN
                                                TokenMark.EXCLUDED_TOKEN -> TokenMark.NONE
                                            }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (mark == TokenMark.NONE) FontWeight.Medium else FontWeight.Bold
                                        ),
                                        color = chipFg,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 自由模式下，当标注了驿站关键词时允许选择目标快递房或新建快递房
                AnimatedVisibility(
                    visible = fixedTargetStationNumber == null && markedKeywords.isNotEmpty(),
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        clip = true,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                    ) + fadeIn(tween(160, delayMillis = 40, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(85, easing = FastOutSlowInEasing)) + shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        clip = true,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "归入快递房",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = stationRules,
                                key = { "token_target_${it.stationNumber}" }
                            ) { rule ->
                                StationSelectorChip(
                                    label = rule.displayName,
                                    accentColor = stationAccentColor(rule.stationNumber, isDark),
                                    selected = selectedTargetStation == rule.stationNumber,
                                    groupedSurface = groupedSurface,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTargetStation = rule.stationNumber
                                    }
                                )
                            }
                            item(key = "token_target_new") {
                                StationSelectorChip(
                                    label = "新建快递房",
                                    accentColor = primaryColor,
                                    selected = selectedTargetStation == null,
                                    groupedSurface = groupedSurface,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTargetStation = null
                                    }
                                )
                            }
                        }
                        if (selectedTargetStation == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newStationName,
                                onValueChange = { newStationName = it.take(18) },
                                placeholder = {
                                    Text(
                                        markedKeywords.firstOrNull()?.take(12) ?: "新快递房名称",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(AppleCorners.InnerCard),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 实时诊断预览卡片
                if (smsText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val badgeColor = when {
                        diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> statusGreen
                        diagnostic.status == ParseDiagnoseStatus.MATCHED -> statusAmber
                        else -> excludeRed
                    }
                    val badgeText = when {
                        diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> "识别成功"
                        diagnostic.status == ParseDiagnoseStatus.MATCHED -> "待分类"
                        else -> "未识别"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "实时预览",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .background(badgeColor.copy(alpha = if (isDark) 0.20f else 0.14f), AppleCorners.PillShape)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = badgeColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (diagnostic.status == ParseDiagnoseStatus.MATCHED) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = diagnostic.stationDisplayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = diagnostic.codes.joinToString(" · "),
                                    style = PickupCodeMonospaceStyle.copy(fontSize = 14.sp),
                                    color = primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = diagnostic.reasonText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val saveBg by animateColorAsState(
                targetValue = if (hasAnyMarks) primaryColor else groupedSurface,
                animationSpec = tween(160, easing = FastOutSlowInEasing),
                label = "token_builder_save_bg"
            )
            val saveFg by animateColorAsState(
                targetValue = if (hasAnyMarks) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                animationSpec = tween(160, easing = FastOutSlowInEasing),
                label = "token_builder_save_fg"
            )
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
                            onApply(
                                fixedTargetStationNumber ?: selectedTargetStation,
                                newStationName.trim(),
                                markedKeywords,
                                markedExclusions
                            )
                        }
                    },
                    enabled = hasAnyMarks,
                    containerColor = saveBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = saveFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
