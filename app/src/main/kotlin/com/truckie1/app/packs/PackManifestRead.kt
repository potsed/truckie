package com.truckie1.app.packs

import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException

/**
 * Local pack manifest read — Missing ≠ Unreadable (Vela manifestOrNull semantics).
 *
 * Unreadable means the file exists but cannot be parsed; callers must not treat
 * that as “nothing published / seed bootstrap as empty success.”
 */
sealed class PackManifestRead {
    data object Missing : PackManifestRead()

    data class Ok(
        val json: JSONObject,
    ) : PackManifestRead()

    data class Unreadable(
        val reason: String,
    ) : PackManifestRead()
}

object PackManifestReader {
    fun read(file: File): PackManifestRead {
        if (!file.isFile) return PackManifestRead.Missing
        return try {
            PackManifestRead.Ok(JSONObject(file.readText()))
        } catch (e: JSONException) {
            PackManifestRead.Unreadable(e.message ?: "Unreadable pack manifest")
        } catch (e: IOException) {
            PackManifestRead.Unreadable(e.message ?: "Unreadable pack manifest")
        }
    }
}
