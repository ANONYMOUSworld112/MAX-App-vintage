package com.example.core.audio

import android.content.Context
import android.os.StatFs
import com.example.core.common.MaxConstants
import java.io.File
import java.util.UUID

/**
 * Manages app-private UUID audio storage invisible to gallery/media scanners.
 */
class AudioStorageManager(private val context: Context) {
    val recordingsDir: File
        get() {
            val dir = File(context.filesDir, "recordings")
            if (!dir.exists()) {
                dir.mkdirs()
                File(dir, ".nomedia").apply {
                    if (!exists()) runCatching { createNewFile() }
                }
            }
            return dir
        }

    val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    fun createNewRecordingFile(): File {
        val uuid = UUID.randomUUID().toString()
        return File(recordingsDir, "$uuid.aac")
    }

    fun hasSufficientStorage(): Boolean = availableBytes() >= MaxConstants.MIN_FREE_STORAGE_BYTES

    fun availableBytes(): Long {
        return runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(Long.MAX_VALUE)
    }

    fun deleteFileSafely(path: String): Boolean {
        return runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(recordingsDir.canonicalPath)) {
                file.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Scans for orphaned .aac files created before a process crash (spec C7).
     */
    fun findOrphanedRecordings(knownPaths: Set<String>): List<File> {
        val files = recordingsDir.listFiles { f -> f.isFile && f.extension == "aac" && f.length() > 1024L }
            ?: return emptyList()
        return files.filter { it.absolutePath !in knownPaths }
    }

    fun totalRecordingsBytes(): Long {
        val files = recordingsDir.listFiles { f -> f.isFile && f.extension == "aac" } ?: return 0L
        return files.sumOf { it.length() }
    }
}
