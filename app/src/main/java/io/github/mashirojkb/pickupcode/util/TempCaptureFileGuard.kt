package io.github.mashirojkb.pickupcode.util

import android.content.Context
import java.io.File
import java.nio.file.Files
import java.util.UUID

/**
 * 截屏识别临时文件的进程内令牌注册表与安全删除守卫：
 * - 避免通过 exported Activity 的 Intent Extra 传递明文文件路径；
 * - 使用 FIFO 有界 LinkedHashMap，满容时仅淘汰最旧单条，不作废其他仍在途的合法 Token；
 * - 严格校验 canonicalPath 位于 cacheDir/shared_images/ 目录内且非目录、非软链接后才允许删除。
 */
object TempCaptureFileGuard {
    private const val SHARED_IMAGES_DIR_NAME = "shared_images"
    internal const val MAX_PENDING_TOKENS = 32
    private val tokenLock = Any()
    private val pendingTokens = LinkedHashMap<String, String>()

    fun register(filePath: String): String {
        val token = UUID.randomUUID().toString()
        synchronized(tokenLock) {
            while (pendingTokens.size >= MAX_PENDING_TOKENS) {
                val oldestKey = pendingTokens.entries.iterator().next().key
                pendingTokens.remove(oldestKey)
            }
            pendingTokens[token] = filePath
        }
        return token
    }

    fun consume(token: String?): String? {
        if (token.isNullOrBlank()) return null
        return synchronized(tokenLock) {
            pendingTokens.remove(token)
        }
    }

    internal fun clearForTest() {
        synchronized(tokenLock) {
            pendingTokens.clear()
        }
    }

    fun isSafeTempCapturePath(cacheDir: File, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val allowedDir = File(cacheDir, SHARED_IMAGES_DIR_NAME).canonicalFile
            val allowedPrefix = allowedDir.path.let {
                if (it.endsWith(File.separator)) it else it + File.separator
            }
            val target = File(path)
            if (Files.isSymbolicLink(target.toPath())) return false
            if (!target.exists() || !target.isFile) return false
            val canonicalTarget = target.canonicalPath
            canonicalTarget.startsWith(allowedPrefix) && canonicalTarget != allowedDir.path
        } catch (_: Exception) {
            false
        }
    }

    fun deleteTempCaptureFileSafely(cacheDir: File, path: String?): Boolean {
        if (!isSafeTempCapturePath(cacheDir, path)) return false
        return try {
            File(path!!).delete()
        } catch (_: Exception) {
            false
        }
    }

    fun deleteTempCaptureFileSafely(context: Context, path: String?): Boolean {
        return deleteTempCaptureFileSafely(context.applicationContext.cacheDir, path)
    }
}
