package io.github.mashirojkb.pickupcode.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 第九节 UI 设计系统防漂移 4 重静态源码门禁：
 * 1. 全 UI 禁止新增原生 Material 按钮 / AlertDialog 弹窗（统一使用 SpringGlassDialog / LiquidGlassCapsuleButton / appleBounceClick）；
 * 2. 全 UI 除 LiquidGlass.kt 定义文件外，禁止新增硬编码 RoundedCornerShape(...)（统一用 AppleCorners.*Shape）；
 * 3. 全部设置页面（非 dialogs）禁止裸 Color(0xFF...)（统一取自 SettingsBadgePalette / Color.kt / MaterialTheme）；
 * 4. 全部设置页面（非 dialogs）禁止硬编码裸 fontSize = xx.sp（统一使用 MaterialTheme.typography 或 elder.scaleTitle/Body）。
 */
class UiDesignSystemGuardTest {

    private fun resolveUiRoot(): File {
        val candidates = listOf(
            File("src/main/java/io/github/mashirojkb/pickupcode/ui"),
            File("app/src/main/java/io/github/mashirojkb/pickupcode/ui")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Could not locate ui source directory from cwd=${File(".").absolutePath}")
    }

    private fun collectKtFiles(dir: File): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.sortedBy { it.path }.toList()

    @Test
    fun `no raw Material buttons or AlertDialog anywhere in ui`() {
        val uiRoot = resolveUiRoot()
        val forbidden = Regex("""\b(AlertDialog|Button|TextButton|IconButton|OutlinedButton|ElevatedButton|FilledTonalButton)\s*\(""")
        val violations = mutableListOf<String>()

        for (file in collectKtFiles(uiRoot)) {
            file.readLines().forEachIndexed { idx, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                if (forbidden.containsMatchIn(line)) {
                    violations.add("${file.name}:${idx + 1}: $trimmed")
                }
            }
        }
        assertTrue("禁止在 UI 中使用原生 AlertDialog 或 Material Button:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun `no hardcoded RoundedCornerShape outside LiquidGlass`() {
        val uiRoot = resolveUiRoot()
        val forbidden = Regex("""RoundedCornerShape\s*\(""")
        val allowedFiles = setOf("LiquidGlass.kt")
        val violations = mutableListOf<String>()

        for (file in collectKtFiles(uiRoot)) {
            if (file.name in allowedFiles) continue
            file.readLines().forEachIndexed { idx, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                if (forbidden.containsMatchIn(line)) {
                    violations.add("${file.name}:${idx + 1}: $trimmed")
                }
            }
        }
        assertTrue("禁止硬编码 RoundedCornerShape，请使用 AppleCorners.*Shape:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun `no hardcoded hex Color in settings screens`() {
        val settingsDir = File(resolveUiRoot(), "settings")
        val forbidden = Regex("""Color\s*\(\s*0x[0-9A-Fa-f]{8}\s*\)""")
        val allowedFiles = setOf("SettingsComponents.kt")
        val violations = mutableListOf<String>()

        for (file in settingsDir.listFiles().orEmpty().filter { it.isFile && it.extension == "kt" }) {
            if (file.name in allowedFiles) continue
            file.readLines().forEachIndexed { idx, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                if (forbidden.containsMatchIn(line)) {
                    violations.add("${file.name}:${idx + 1}: $trimmed")
                }
            }
        }
        assertTrue("设置页面禁止硬编码裸色，请使用 SettingsBadgePalette 或 Theme/Color.kt:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun `no raw sp fontSize in settings screens`() {
        val settingsDir = File(resolveUiRoot(), "settings")
        val forbidden = Regex("""fontSize\s*=\s*\d+(\.\d+)?\.sp""")
        val violations = mutableListOf<String>()

        for (file in settingsDir.listFiles().orEmpty().filter { it.isFile && it.extension == "kt" }) {
            file.readLines().forEachIndexed { idx, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                if (forbidden.containsMatchIn(line)) {
                    violations.add("${file.name}:${idx + 1}: $trimmed")
                }
            }
        }
        assertTrue("设置页面禁止硬编码裸字号，请使用 MaterialTheme.typography 或 elder.scaleTitle/Body:\n${violations.joinToString("\n")}", violations.isEmpty())
    }
}
