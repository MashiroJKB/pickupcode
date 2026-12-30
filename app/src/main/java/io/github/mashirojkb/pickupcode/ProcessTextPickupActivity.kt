package io.github.mashirojkb.pickupcode

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.SharedTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 透明无感划词中转页：
 * 承接系统长按选中文字菜单中的「提取取件码」（ACTION_PROCESS_TEXT），
 * 在后台原地完成解析入库与小组件/实况通知同步，并弹出本地化 Toast 提示，不打断用户当前页面。
 */
class ProcessTextPickupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext as? PickupApplication
        val rawText = SharedTextExtractor.extractFromProcessTextIntent(intent)
        if (app == null || rawText.isNullOrBlank()) {
            showLocalizedToast("未识别到有效取件码")
            finishQuietly()
            return
        }

        app.appScope.launch(Dispatchers.IO) {
            val feedbackMessage = try {
                if (SharedTextExtractor.isRuleTokenText(rawText)) {
                    val imported = app.settingsDataStore.importStationRulesToken(rawText)
                    if (imported > 0) {
                        app.repository.reapplyStationRules()
                        app.syncPeripheralStatesSafe()
                        "成功导入 $imported 个快递房识别规则"
                    } else {
                        "未识别到有效的识别规则口令"
                    }
                } else {
                    val report = app.repository.ingestRawMessageReport(
                        rawText = rawText,
                        source = PickupItemEntity.SOURCE_MANUAL,
                        senderOrPackage = "process_text"
                    )
                    if (report.addedOrUpdatedCount > 0) {
                        app.syncPeripheralStatesSafe()
                    }
                    SharedTextExtractor.formatIngestFeedback(report, isScreenshot = false)
                }
            } catch (_: RecoveryWriteBlockedException) {
                PickupViewModel.RECOVERY_WRITE_BLOCKED_TOAST
            } catch (_: Exception) {
                "未识别到有效取件码"
            }

            withContext(Dispatchers.Main.immediate) {
                val lang = AppLocalizer.getCachedLanguage(app)
                Toast.makeText(
                    app,
                    AppLocalizer.translate(feedbackMessage, lang),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        finishQuietly()
    }

    private fun showLocalizedToast(message: String) {
        val appContext = applicationContext
        val lang = AppLocalizer.getCachedLanguage(appContext)
        Toast.makeText(
            appContext,
            AppLocalizer.translate(message, lang),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun finishQuietly() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
