package com.truckie1.app.settings

import android.content.Context
import com.truckie1.app.ui.LegalBridgeNoticeCatalog
import com.truckie1.app.ui.LegalBridgeNoticeStore

/** SharedPreferences-backed store for the dismissible CabView legal notice. */
class SharedLegalBridgeNoticeStore(
    context: Context,
) : LegalBridgeNoticeStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(LegalBridgeNoticeCatalog.PREFS_NAME, Context.MODE_PRIVATE)

    override fun isDismissed(): Boolean =
        prefs.getBoolean(LegalBridgeNoticeCatalog.KEY_DISMISSED, false)

    override fun dismiss() {
        prefs.edit().putBoolean(LegalBridgeNoticeCatalog.KEY_DISMISSED, true).apply()
    }
}
