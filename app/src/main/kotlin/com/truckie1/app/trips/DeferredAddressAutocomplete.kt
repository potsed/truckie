package com.truckie1.app.trips

/**
 * Lazily builds the real [AddressAutocomplete] chain so Application / map-home
 * composition never opens SQLite or parses the address pack on the main thread
 * until the driver focuses an address field (or the first [suggest] runs).
 *
 * Project Butter / [com.truckie1.app.ui.StartupDeferCatalog].
 */
class DeferredAddressAutocomplete(
    private val loader: () -> AddressAutocomplete,
) : AddressAutocomplete {
    @Volatile
    private var loaded: AddressAutocomplete? = null
    private val lock = Any()

    val isLoaded: Boolean
        get() = loaded != null

    /** Warm pack/index on address-field focus (idempotent). */
    fun warmOnAddressFocus() {
        ensureLoaded()
    }

    private fun ensureLoaded(): AddressAutocomplete {
        loaded?.let { return it }
        return synchronized(lock) {
            loaded ?: loader().also { loaded = it }
        }
    }

    override suspend fun suggest(query: String): List<AddressSuggestion> = ensureLoaded().suggest(query)
}

/** No-op when the provider is not a deferred wrapper. */
fun AddressAutocomplete.warmOnAddressFocus() {
    when (this) {
        is DeferredAddressAutocomplete -> warmOnAddressFocus()
        is GnafOnlyAddressAutocomplete -> delegate.warmOnAddressFocus()
    }
}

/** Keeps only verified G-NAF addresses while preserving deferred loading. */
class GnafOnlyAddressAutocomplete(
    internal val delegate: AddressAutocomplete,
) : AddressAutocomplete {
    override suspend fun suggest(query: String): List<AddressSuggestion> = delegate.suggest(query).filter {
        com.truckie1.app.ui.StopFirstCatalog.isGnafVerified(it)
    }
}
