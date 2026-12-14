package com.truckie1.app.trips

import android.content.Context
import com.truckie1.app.ui.StartupDeferCatalog
import com.truckie1.flags.FeatureFlags

/**
 * Builds the production address autocomplete chain (owned G-NAF pack →
 * G-NAF premise → Nominatim typeahead) for map-home and stop CRUD screens.
 *
 * When [StartupDeferCatalog.defersAddressPackIndexUntilFocus] is true (Butter),
 * returns a [DeferredAddressAutocomplete] so pack/SQLite/index I/O waits for
 * address-field focus or the first [AddressAutocomplete.suggest] — not map-home
 * composition / Application startup. Pack **import** remains a separate cold-start
 * path in [com.truckie1.app.TruckieApp].
 *
 * Project Butter: prefers the shared [AddressPackSqliteStore] from TruckieApp
 * (`ff_shared_address_sqlite`) so import + UI do not open-per-factory.
 */
object AddressAutocompleteFactory {

    fun create(
        context: Context,
        flags: FeatureFlags,
        sqliteStore: AddressPackSqliteStore? = null,
    ): AddressAutocomplete {
        if (!StartupDeferCatalog.defersAddressPackIndexUntilFocus) {
            return createLoaded(context, flags, sqliteStore)
        }
        return DeferredAddressAutocomplete {
            createLoaded(context, flags, sqliteStore)
        }
    }

    /** Eager chain used by the deferred loader (and tests). */
    fun createLoaded(
        context: Context,
        flags: FeatureFlags,
        sqliteStore: AddressPackSqliteStore? = null,
        onSqliteBound: ((AddressPackSqliteStore) -> Unit)? = null,
    ): AddressAutocomplete {
        val addressPackSqlite = if (OwnedAddressPack.shouldConsultPack(flags)) {
            runCatching {
                resolveSqliteStore(context, flags, sqliteStore)
            }.getOrNull()?.also { onSqliteBound?.invoke(it) }
        } else {
            null
        }
        val addressPackIndex = if (OwnedAddressPack.shouldConsultPack(flags)) {
            runCatching {
                AddressPackIndex.fromPack(
                    CachedAddressPackRepository(
                        context = context,
                        downloader = OwnedAddressPack.downloaderFor(flags),
                    ).loadActive(),
                )
            }.getOrNull()
        } else {
            null
        }
        val gnafIndex = if (
            addressPackIndex == null &&
            GnafAddressCatalog.isEnabled(flags)
        ) {
            runCatching {
                context.assets.open(GnafAddressCatalog.ASSET_PATH)
                    .bufferedReader()
                    .use { GnafAddressCatalog.indexFromJson(it.readText()) }
            }.getOrNull()
        } else {
            null
        }
        return VerifiedAddressCatalog.autocompleteFor(
            flags = flags,
            gnafIndex = gnafIndex,
            addressPackIndex = addressPackIndex,
            addressPackSqlite = addressPackSqlite,
        )
    }

    private fun resolveSqliteStore(
        context: Context,
        flags: FeatureFlags,
        explicit: AddressPackSqliteStore?,
    ): AddressPackSqliteStore {
        if (explicit != null) return explicit
        val app = context.applicationContext
        if (
            AddressPackSharedStoreCatalog.isEnabled(flags) &&
            app is com.truckie1.app.TruckieApp
        ) {
            return app.sharedAddressPackSqlite()
        }
        return AddressPackSqliteStore.open(
            context = context,
            ftsEnabled = AddressPackFtsCatalog.isEnabled(flags),
        )
    }
}
