package com.truckie1.app.trips

import com.truckie1.app.TruckieApp
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Project Butter — one shared SQLite store for import + autocomplete.
 * Gherkin: features/butter_address_pack_fts.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = TruckieApp::class)
class AddressPackSharedStoreTest {

    @Test
    fun truckieAppReturnsSameSharedStoreInstance() {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        AddressPackSharedStoreCatalog.seedDefault(app.featureFlags)
        AddressPackFtsCatalog.seedDefault(app.featureFlags)
        app.featureFlags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)

        assertTrue(AddressPackSharedStoreCatalog.isEnabled(app.featureFlags))
        val first = app.sharedAddressPackSqlite()
        val second = app.sharedAddressPackSqlite()
        assertSame(first, second)
        assertNotNull(first)
    }

    @Test
    fun autocompleteFactoryReusesSharedStoreWhenFlagOn() {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        AddressPackSharedStoreCatalog.seedDefault(app.featureFlags)
        AddressPackFtsCatalog.seedDefault(app.featureFlags)
        app.featureFlags.setEnabled(FlagKeys.OWNED_ADDRESS_PACK, true)
        app.featureFlags.setEnabled(FlagKeys.ADDRESS_AUTOCOMPLETE, true)

        val shared = app.sharedAddressPackSqlite()
        val captured = mutableListOf<AddressPackSqliteStore>()
        AddressAutocompleteFactory.createLoaded(
            context = app,
            flags = app.featureFlags,
            sqliteStore = shared,
            onSqliteBound = { captured += it },
        )
        assertTrue(captured.isNotEmpty())
        assertSame(shared, captured.first())
    }

    @Test
    fun sharedStoreFlagOffDoesNotRequireAppSingleton() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.SHARED_ADDRESS_SQLITE to false,
                FlagKeys.OWNED_ADDRESS_PACK to true,
                FlagKeys.ADDRESS_PACK_FTS to true,
            ),
        )
        assertFalse(AddressPackSharedStoreCatalog.isEnabled(flags))
    }
}
