package com.truckie1.app.packs

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.SyncFailedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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
            bestEffortSync(out)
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
        return true
    }

    private fun moveFile(
        from: File,
        to: File,
    ): Boolean {
        if (!from.exists()) return false
        // Prefer NIO: File.renameTo is unreliable on some Robolectric / tmp FS paths.
        val nioOk =
            runCatching {
                Files.move(
                    from.toPath(),
                    to.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
                true
            }.recoverCatching {
                Files.move(
                    from.toPath(),
                    to.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                true
            }.getOrDefault(false)
        if (nioOk) return true
        if (from.renameTo(to)) return true
        return copyThenDelete(from, to)
    }

    private fun copyThenDelete(
        from: File,
        to: File,
    ): Boolean =
        runCatching {
            from.inputStream().use { input ->
                FileOutputStream(to).use { output ->
                    input.copyTo(output)
                    bestEffortSync(output)
                }
            }
            from.delete()
            to.isFile
        }.getOrDefault(false)

    /** Durability hint only — must not fail the write on Robolectric / constrained FS. */
    private fun bestEffortSync(out: FileOutputStream) {
        try {
            out.fd.sync()
        } catch (_: SyncFailedException) {
            // ignore
        } catch (_: IOException) {
            // ignore
        }
    }
}
