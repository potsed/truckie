package com.truckie1.app.settings

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.truckie1.app.ui.PackDownloadKind
import com.truckie1.app.ui.PackDownloadTermsNoticeCatalog
import com.truckie1.app.ui.PackDownloadTermsNoticeStore

/** SharedPreferences-backed once-only pack download acknowledgment. */
class SharedPackDownloadTermsNoticeStore(
    context: Context,
) : PackDownloadTermsNoticeStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PackDownloadTermsNoticeCatalog.PREFS_NAME, Context.MODE_PRIVATE)
    private val listeners = mutableListOf<() -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun isPending(): Boolean {
        if (isAcknowledged()) return false
        if (prefs.getBoolean(PackDownloadTermsNoticeCatalog.KEY_PENDING, false)) return true
        return PackDownloadKind.entries.any { prefs.getBoolean(legacyKey(it), false) }
    }

    override fun isAcknowledged(): Boolean = prefs.getBoolean(PackDownloadTermsNoticeCatalog.KEY_ACKNOWLEDGED, false)

    override fun markPending(kind: PackDownloadKind) {
        if (isAcknowledged() || isPending()) return
        prefs.edit().putBoolean(PackDownloadTermsNoticeCatalog.KEY_PENDING, true).apply()
        notifyListeners()
    }

    override fun acknowledge() {
        if (isAcknowledged() && !isPending()) return
        val editor = prefs.edit()
            .putBoolean(PackDownloadTermsNoticeCatalog.KEY_ACKNOWLEDGED, true)
            .putBoolean(PackDownloadTermsNoticeCatalog.KEY_PENDING, false)
        PackDownloadKind.entries.forEach { editor.putBoolean(legacyKey(it), false) }
        editor.apply()
        notifyListeners()
    }

    override fun addListener(listener: () -> Unit): () -> Unit {
        listeners.add(listener)
        return { listeners.remove(listener) }
    }

    private fun notifyListeners() {
        val snapshot = listeners.toList()
        if (Looper.myLooper() == Looper.getMainLooper()) {
            snapshot.forEach { it() }
        } else {
            mainHandler.post { snapshot.forEach { it() } }
        }
    }

    private fun legacyKey(kind: PackDownloadKind): String = "pending_${kind.name.lowercase()}"
}
