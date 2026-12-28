package com.truckie1.app.trips

import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

/** Thrown when the driver cancels an in-progress pack download. */
class PackDownloadCancelledException : RuntimeException("Pack download cancelled")

/**
 * Process-wide cancel flag for in-progress pack downloads.
 *
 * Finished packs stay installed. Automatic pan/travel requests stay blocked
 * until an explicit Download, Retry, missing-pack prompt, or route request.
 *
 * Gherkin: features/cancel_pack_downloads.feature
 */
object PackDownloadCancelSession {
    private const val STREAM_BUFFER_BYTES: Int = 64 * 1024
    private val cancelled = AtomicBoolean(false)

    fun resetForTests() {
        cancelled.set(false)
    }

    fun cancel() {
        cancelled.set(true)
    }

    fun clear() {
        cancelled.set(false)
    }

    fun isCancelled(): Boolean = cancelled.get()

    fun allowsAutomaticEnqueue(): Boolean = !isCancelled()

    fun shouldRetryStoppedWork(userCancelled: Boolean): Boolean = !userCancelled

    fun throwIfCancelled() {
        if (isCancelled()) throw PackDownloadCancelledException()
    }

    /**
     * Copy [input] and stop at the next chunk after cancel.
     * Does not uninstall finished packs.
     */
    fun copyUntilCancelled(
        input: InputStream,
        onChunk: ((read: Int) -> Unit)? = null,
    ): Int = readBytesUntilCancelled(input, onChunk).size

    fun readBytesUntilCancelled(
        input: InputStream,
        onChunk: ((read: Int) -> Unit)? = null,
    ): ByteArray {
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        val out = java.io.ByteArrayOutputStream()
        while (true) {
            throwIfCancelled()
            val read = input.read(buffer)
            if (read < 0) break
            if (read > 0) {
                out.write(buffer, 0, read)
                onChunk?.invoke(read)
            }
        }
        return out.toByteArray()
    }
}
