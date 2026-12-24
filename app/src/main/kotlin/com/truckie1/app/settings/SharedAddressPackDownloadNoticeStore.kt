package com.truckie1.app.settings

import android.content.Context
import com.truckie1.app.ui.AddressPackDownloadNoticeCatalog
import com.truckie1.app.ui.AddressPackDownloadNoticeStore

/** SharedPreferences-backed store for the address pack download notice. */
class SharedAddressPackDownloadNoticeStore(
    context: Context,
) : AddressPackDownloadNoticeStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        AddressPackDownloadNoticeCatalog.PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun isDismissed(): Boolean = prefs.getBoolean(AddressPackDownloadNoticeCatalog.KEY_DISMISSED, false)

    override fun dismiss() {
        prefs.edit().putBoolean(AddressPackDownloadNoticeCatalog.KEY_DISMISSED, true).apply()
    }
}
