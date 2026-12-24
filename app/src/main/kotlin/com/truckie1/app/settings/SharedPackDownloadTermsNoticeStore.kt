package com.truckie1.app.settings

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.truckie1.app.ui.PackDownloadKind
import com.truckie1.app.ui.PackDownloadTermsNoticeCatalog
import com.truckie1.app.ui.PackDownloadTermsNoticeStore

/** SharedPreferences-backed pending download notices for every pack. */
class SharedPackDownloadTermsNoticeStore(
    context: Context,
) : PackDownloadTermsNoticeStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PackDownloadTermsNoticeCatalog.PREFS_NAME, Context.MODE_PRIVATE)
    private val listeners = mutableListOf<() -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun pendingKinds(): List<PackDownloadKind> = PackDownloadKind.entries.filter { prefs.getBoolean(key(it), false) }

    override fun markPending(kind: PackDownloadKind) {
        if (prefs.getBoolean(key(kind), false)) return
        prefs.edit().putBoolean(key(kind), true).apply()
        notifyListeners()
    }

    override fun acknowledge(kind: PackDownloadKind) {
        if (!prefs.getBoolean(key(kind), false)) return
        prefs.edit().putBoolean(key(kind), false).apply()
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

    private fun key(kind: PackDownloadKind): String = "pending_${kind.name.lowercase()}"
}
