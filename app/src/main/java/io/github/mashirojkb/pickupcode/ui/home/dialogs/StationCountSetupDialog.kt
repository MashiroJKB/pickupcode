package io.github.mashirojkb.pickupcode.ui.home.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 首次安装快递房配置弹窗：
 * - 极简只保留「几个快递房」数字输入框（1~20）
 * - 填入数量后可自由选择「默认规则」或「自定义规则」
 */
@Composable
fun StationCountSetupDialog(
    onDismiss: () -> Unit,
    onSelectDefaultRules: (count: Int) -> Unit,
    onSelectCustomRules: (count: Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var countText by remember { mutableStateOf("") }
    val parsedCount = countText.trim().toIntOrNull()
    val isValidCount = parsedCount != null && parsedCount in 1..20

    val defaultBtnBg by animateColorAsState(
        targetValue = if (isValidCount) primaryColor else groupedSurface,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "station_count_default_bg"
    )
    val defaultBtnFg by animateColorAsState(
        targetValue = if (isValidCount) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "station_count_default_fg"
    )
    val customBtnFg by animateColorAsState(
        targetValue = if (isValidCount) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "station_count_custom_fg"
    )

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = AppIcons.Storefront,
                    containerColor = primaryColor
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "有几个快递房？",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "输入数量后选择默认规则或自定义规则",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = countText,
                onValueChange = { input ->
                    countText = input.filter { it.isDigit() }.take(2)
                },
                label = { Text("有几个快递房（1~20）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text("例如 8", maxLines = 1) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = countText.isNotEmpty() && !isValidCount,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = {
                        parsedCount?.let { count -> dismiss { onSelectCustomRules(count) } }
                    },
                    enabled = isValidCount,
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "自定义规则",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = customBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        parsedCount?.let { count -> dismiss { onSelectDefaultRules(count) } }
                    },
                    enabled = isValidCount,
                    containerColor = defaultBtnBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "默认规则",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = defaultBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
