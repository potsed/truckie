package com.truckie1.app.packs

import java.io.File
import java.io.FileOutputStream

/**
 * Atomic on-disk install helpers for datapacks (ATNA-187).
 *
 * Pattern (ideas only — no GPL code copied): write a sibling `.tmp`, optionally
 * sync, then [replace] into the final path. On failure the previous target is
 * restored / left untouched.
 *
 * Gherkin: features/pack_atomic_install.feature
 */
object AtomicFiles {
    fun stagedSibling(target: File): File = File(target.parentFile ?: target.absoluteFile.parentFile, "${target.name}.tmp")

    fun writeText(
        target: File,
        content: String,
    ) {
        writeBytes(target, content.toByteArray(Charsets.UTF_8))
    }

    fun writeBytes(
        target: File,
        bytes: ByteArray,
    ) {
        target.parentFile?.mkdirs()
        val staged = stagedSibling(target)
        if (staged.exists()) staged.delete()
        FileOutputStream(staged).use { out ->
            out.write(bytes)
            out.fd.sync()
        }
        if (!replace(staged, target)) {
            staged.delete()
            throw IllegalStateException("Atomic replace failed for ${target.absolutePath}")
        }
    }

    /**
     * Promote [staged] over [target]. If [target] exists it is moved aside to
     * `.old` first; on rename failure the `.old` is restored.
     *
     * @return true when [target] holds the staged content
     */
    fun replace(
        staged: File,
        target: File,
    ): Boolean {
        if (!staged.isFile) return false
        target.parentFile?.mkdirs()
        val backup = File(target.parentFile ?: staged.parentFile, "${target.name}.old")
        if (backup.exists()) backup.delete()
        val hadTarget = target.exists()
        if (hadTarget && !moveFile(target, backup)) return false
        if (!moveFile(staged, target)) {
            if (hadTarget && backup.exists()) moveFile(backup, target)
            staged.delete()
            return false
        }
        if (backup.exists()) backup.delete()
        staged.delete()
        return true
    }

    private fun moveFile(
        from: File,
        to: File,
    ): Boolean = from.renameTo(to) || copyThenDelete(from, to)

    private fun copyThenDelete(
        from: File,
        to: File,
    ): Boolean =
        runCatching {
            from.inputStream().use { input ->
                FileOutputStream(to).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            from.delete()
            true
        }.getOrDefault(false)
}
