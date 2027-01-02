package io.github.mashirojkb.pickupcode.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.ui.components.AppleSearchBar
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.LocalAppLanguage
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper

enum class FaqActionType(val label: String) {
    OPEN_PERMISSIONS("前往权限与保活"),
    OPEN_APP_INFO("打开应用信息"),
    OPEN_SCAN_HISTORY_SMS("扫描历史短信"),
    OPEN_RULE_SIMULATOR("去模拟测试"),
    OPEN_NOTIFICATION_APPS("检查监听应用"),
    OPEN_NOTIFICATION_HISTORY("查看历史通知"),
    OPEN_BATTERY_OPTIMIZATION("开启后台高耗电"),
    OPEN_AUTO_START("前往自启动设置"),
    OPEN_NOTIFICATIONS_SETTINGS("前往提醒与通知"),
    OPEN_STATION_MANAGEMENT("前往快递房管理"),
    OPEN_EXCLUDED_TOKENS("管理误识别屏蔽词"),
    OPEN_RECOGNITION_SOURCES("前往识别与来源"),
    OPEN_MANUAL_PASTE("手动粘贴录入"),
    OPEN_SHORTCUTS_WIDGETS("前往桌面与快捷"),
    OPEN_DATA_BACKUP("前往数据与备份"),
    OPEN_EXPORT_RULES_QR("导出规则二维码")
}

internal data class FaqEntry(
    val id: String,
    val title: String,
    val body: String,
    val keywords: List<String>,
    val actions: List<FaqActionType>
)

internal object FaqRepository {
    val entries: List<FaqEntry> = listOf(
        FaqEntry(
            id = "sms_missing",
            title = "传统短信取件码读不到",
            body = "① 小米/澎湃 OS 需在系统「权限管理 → 其他权限 → 通知类短信」设为「始终允许」；\n② 默认仅自动扫描近 7 天短信，更早的需手动扫描；\n③ 若为运营商 5G 消息 / 服务信息，它走的是应用通知通道，请看下方第 2 条。",
            keywords = listOf("小米", "澎湃", "HyperOS", "MIUI", "通知类短信", "短信", "读不到", "收不到", "5G", "服务信息", "7天", "旧短信"),
            actions = listOf(
                FaqActionType.OPEN_PERMISSIONS,
                FaqActionType.OPEN_APP_INFO,
                FaqActionType.OPEN_SCAN_HISTORY_SMS,
                FaqActionType.OPEN_RULE_SIMULATOR
            )
        ),
        FaqEntry(
            id = "notif_missing",
            title = "微信、菜鸟、淘宝、5G 消息等通知抓不到码",
            body = "5G 消息与电商/快递 App 均依赖通知识别：需同时开启「允许后台高耗电」「允许自启动」与「通知读取权限」；确认对应 App（含系统短信 App）在「监听应用」中已开启，且系统未隐藏通知正文；若 5G 富媒体卡片不显示正文，可在系统短信设置中关闭「5G 消息 / 服务信息」使其回落为传统短信。",
            keywords = listOf("微信", "菜鸟", "淘宝", "拼多多", "京东", "抖音", "5G消息", "通知", "监听", "没反应", "抓不到", "服务通知"),
            actions = listOf(
                FaqActionType.OPEN_PERMISSIONS,
                FaqActionType.OPEN_NOTIFICATION_APPS,
                FaqActionType.OPEN_NOTIFICATION_HISTORY
            )
        ),
        FaqEntry(
            id = "background_killed",
            title = "切出应用后后台容易被系统清理",
            body = "国产系统默认会冻结后台服务，导致通知监听断连或打烊提醒失效。需开启「允许后台高耗电」与「允许自启动」，必要时在最近任务下拉锁定本应用。",
            keywords = listOf("杀后台", "冻结", "保活", "自启动", "省电", "高耗电", "断连", "华为", "荣耀", "鸿蒙", "OPPO", "vivo", "小米"),
            actions = listOf(
                FaqActionType.OPEN_BATTERY_OPTIMIZATION,
                FaqActionType.OPEN_AUTO_START
            )
        ),
        FaqEntry(
            id = "live_island",
            title = "实况通知 / 灵动岛不显示或锁屏后消失",
            body = "需开启「允许通知」与「锁屏显示通知内容」；小米澎湃焦点通知、vivo 原子岛、OPPO 流体云等需在系统通知设置中允许锁屏与横幅显示，并确保「实况通知 / 灵动岛」开关已打开。",
            keywords = listOf("实况通知", "灵动岛", "焦点通知", "原子岛", "流体云", "OriginOS", "ColorOS", "锁屏", "不显示", "消失"),
            actions = listOf(
                FaqActionType.OPEN_NOTIFICATIONS_SETTINGS,
                FaqActionType.OPEN_PERMISSIONS
            )
        ),
        FaqEntry(
            id = "wrong_station",
            title = "取件码分错快递房，或同一个驿站被拆成多个",
            body = "多为快递房关键词范围过宽、重叠或未匹配到新驿站简称。可在「快递房管理」调整匹配关键词与顺序，并用「模拟测试」粘贴原文验证归属；若为常见驿站/快递公司新模板，欢迎脱敏后去 GitHub Issues 提交样例。",
            keywords = listOf("分错", "归错", "快递房", "驿站", "关键词", "拆成多个", "合并", "待分类", "规则"),
            actions = listOf(
                FaqActionType.OPEN_STATION_MANAGEMENT,
                FaqActionType.OPEN_RULE_SIMULATOR
            )
        ),
        FaqEntry(
            id = "false_positive",
            title = "广告短信、验证码或订单号被误识别成取件码",
            body = "可将该误识别文本或固定前缀加入「误识别屏蔽词」，后续同类短信与通知会自动过滤。",
            keywords = listOf("误识别", "误判", "广告", "验证码", "订单号", "手机号", "屏蔽词", "过滤"),
            actions = listOf(FaqActionType.OPEN_EXCLUDED_TOKENS)
        ),
        FaqEntry(
            id = "sub_location",
            title = "柜号 / 分区不显示，或列表不按货架顺序排",
            body = "开启「取件码前显示柜号 / 分区」与「优先按柜号 / 分区排序」；若本地驿站格式特殊，可在「自定义柜号 / 分区规则」中补充关键词或正则。",
            keywords = listOf("柜号", "分区", "货架", "二级位置", "排序", "顺序", "不显示"),
            actions = listOf(FaqActionType.OPEN_STATION_MANAGEMENT)
        ),
        FaqEntry(
            id = "clipboard_auto",
            title = "打开应用时剪贴板没有自动识别",
            body = "需开启「识别与来源 → 打开时识别剪贴板」；为防误收，自动识别仅走严格取件码规则且相同剪贴板内容只识别一次（防重复弹窗），非标准短码请手动粘贴录入。",
            keywords = listOf("剪贴板", "复制", "粘贴", "自动识别", "没反应", "重复"),
            actions = listOf(
                FaqActionType.OPEN_RECOGNITION_SOURCES,
                FaqActionType.OPEN_MANUAL_PASTE
            )
        ),
        FaqEntry(
            id = "ocr_and_lite",
            title = "截图识别（OCR）不准、找不到入口，或删原图老弹确认框",
            body = "① 轻量版（lite）不含离线 OCR 模块，如需本地识图请安装标准版（两版采用统一正式签名与包名，支持直接互相覆盖安装，取件码、历史记录与快递房规则均不会丢失）；\n② 双列密集截图建议裁剪后识别；\n③ Android 11 及以上系统出于隐私保护，自动删除原图时必须弹出系统确认框，无法静默跳过。",
            keywords = listOf("截图", "OCR", "识图", "精简版", "轻量版", "lite", "覆盖安装", "删原图", "删除确认", "不准"),
            actions = listOf(FaqActionType.OPEN_RECOGNITION_SOURCES)
        ),
        FaqEntry(
            id = "widget_refresh",
            title = "桌面组件不刷新，或不显示商品备注",
            body = "系统省电策略会限制小组件定时刷新，建议开启后台高耗电；若组件未显示商品名，请在「桌面与快捷」中开启「组件显示商品备注」。",
            keywords = listOf("桌面组件", "小组件", "widget", "不刷新", "商品备注", "备注"),
            actions = listOf(
                FaqActionType.OPEN_SHORTCUTS_WIDGETS,
                FaqActionType.OPEN_BATTERY_OPTIMIZATION
            )
        ),
        FaqEntry(
            id = "migrate_phone",
            title = "换手机怎么迁移历史记录和快递房规则",
            body = "使用「数据与备份 → 导出备份」生成本地 JSON 备份文件，发送到新手机后点击「恢复备份」即可完整迁移；若仅分享驿站规则，可直接导出规则二维码。",
            keywords = listOf("换手机", "换机", "迁移", "备份", "恢复", "导出", "导入", "二维码", "历史记录"),
            actions = listOf(
                FaqActionType.OPEN_DATA_BACKUP,
                FaqActionType.OPEN_EXPORT_RULES_QR
            )
        ),
        FaqEntry(
            id = "restricted_and_privacy",
            title = "为什么系统提示「受限设置」？应用会联网上传隐私吗？",
            body = "Android 13+ 对侧载应用（非应用商店安装）默认限制通知读取等高敏感权限，按指引在「应用信息」右上角点击「允许受限设置」即可。本应用无任何联网权限（零 INTERNET），所有短信、通知与截图均在本地离线处理。",
            keywords = listOf("受限设置", "权限受限", "隐私", "联网", "离线", "安全", "上传", "侧载", "Android 13"),
            actions = listOf(FaqActionType.OPEN_APP_INFO)
        )
    )

    internal fun search(
        query: String,
        localize: (String) -> String = { it }
    ): List<FaqEntry> {
        val tokens = query.trim()
            .lowercase()
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return entries

        return entries.mapNotNull { entry ->
            val titleText = "${entry.title} ${localize(entry.title)}".lowercase()
            val bodyText = "${entry.body} ${localize(entry.body)}".lowercase()
            val keywordText = entry.keywords.joinToString(" ").lowercase()
            val combined = "$titleText $keywordText $bodyText"

            var totalScore = 0
            for (token in tokens) {
                val tokenScore = when {
                    titleText.contains(token) -> 100
                    keywordText.contains(token) -> 70
                    bodyText.contains(token) -> 45
                    isSubsequence(token, combined) -> 20
                    else -> return@mapNotNull null
                }
                totalScore += tokenScore
            }
            entry to totalScore
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    internal fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return true
        var i = 0
        for (ch in haystack) {
            if (ch == needle[i]) {
                i++
                if (i == needle.length) return true
            }
        }
        return false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FaqSettingsScreen(
    onAction: (FaqActionType) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val elder = LocalElderMode.current
    val appLanguage = LocalAppLanguage.current
    val listState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }

    val filteredEntries = remember(searchQuery, appLanguage) {
        FaqRepository.search(searchQuery) { raw -> AppLocalizer.translate(raw, appLanguage) }
    }

    LaunchedEffect(searchQuery, filteredEntries) {
        if (searchQuery.isNotBlank() && filteredEntries.isNotEmpty()) {
            expandedIds = setOf(filteredEntries.first().id)
        } else if (searchQuery.isBlank()) {
            expandedIds = emptySet()
        }
    }

    val blueAccent = SettingsBadgePalette.blue(isDark)
    val blueTintBg = blueAccent.copy(alpha = if (isDark) 0.18f else 0.10f)
    val blueTintBorder = blueAccent.copy(alpha = if (isDark) 0.34f else 0.22f)

    SettingsSubPageScaffold(
        title = SettingsSubPage.FAQ.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "faq_search_bar") {
                AppleSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "搜索问题，如小米短信、灵动岛、杀后台"
                )
            }

            if (filteredEntries.isEmpty()) {
                item(key = "faq_empty_state") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                            .padding(horizontal = 20.dp, vertical = 26.dp)
                    ) {
                        Text(
                            text = "未找到相关问题",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "换个关键词试试，或直接联系开发者反馈",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FaqActionChip(
                                label = "加入 QQ 交流群",
                                bgColor = blueTintBg,
                                borderColor = blueTintBorder,
                                textColor = blueAccent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!openUrlInDefaultBrowser(context, QQ_GROUP_URL)) {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("QQ 交流群", QQ_GROUP_URL))
                                        onFeedbackMessage("未检测到可用应用，已复制加群链接")
                                    }
                                }
                            )
                            FaqActionChip(
                                label = "GitHub 提交反馈",
                                bgColor = SettingsBadgePalette.pillSurface(isDark),
                                borderColor = SettingsBadgePalette.subtleBorder(isDark),
                                textColor = MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!openUrlInDefaultBrowser(context, GITHUB_ISSUES_URL)) {
                                        onFeedbackMessage("未检测到可用浏览器")
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredEntries,
                    key = { _, item -> "faq_${item.id}" }
                ) { _, entry ->
                    val isExpanded = entry.id in expandedIds
                    val arrowRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                        label = "faq_arrow_rotation_${entry.id}"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedIds = if (isExpanded) {
                                        expandedIds - entry.id
                                    } else {
                                        expandedIds + entry.id
                                    }
                                }
                                .padding(
                                    horizontal = AppleCorners.SettingsRowPadding,
                                    vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                                )
                        ) {
                            Text(
                                text = entry.title,
                                style = if (elder.enabled) {
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontSize = elder.scaleTitle(15f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = AppIcons.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "收起" else "展开",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = arrowRotation }
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                            ) + fadeIn(tween(150, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(90)) + shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(
                                    startIndent = AppleCorners.SettingsRowPadding,
                                    endIndent = AppleCorners.SettingsRowPadding
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(AppleCorners.SettingsRowPadding)
                                ) {
                                    Text(
                                        text = entry.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (entry.actions.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            entry.actions.forEachIndexed { idx, action ->
                                                val isPrimary = idx == 0
                                                FaqActionChip(
                                                    label = action.label,
                                                    bgColor = if (isPrimary) blueTintBg else SettingsBadgePalette.pillSurface(isDark),
                                                    borderColor = if (isPrimary) blueTintBorder else SettingsBadgePalette.subtleBorder(isDark),
                                                    textColor = if (isPrimary) blueAccent else MaterialTheme.colorScheme.onSurface,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (action == FaqActionType.OPEN_APP_INFO) {
                                                            if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                                                onFeedbackMessage("无法打开系统应用信息页面")
                                                            }
                                                        } else {
                                                            onAction(action)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqActionChip(
    label: String,
    bgColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .background(bgColor, AppleCorners.PillShape)
            .border(0.6.dp, borderColor, AppleCorners.PillShape)
            .clip(AppleCorners.PillShape)
            .appleBounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            softWrap = false,
            maxLines = 1
        )
    }
}
