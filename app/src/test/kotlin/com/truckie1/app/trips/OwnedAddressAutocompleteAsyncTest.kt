package com.truckie1.app.trips

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — owned-pack / SQLite suggest must hop off the caller
 * (Compose LaunchedEffect = main), same contract as Nominatim (ATNA-88).
 */
class OwnedAddressAutocompleteAsyncTest {

    @Test
    fun suggestDispatchesSqliteOntoIoDispatcher() = runBlocking {
        val ioEntered = AtomicBoolean(false)
        val sqliteSawIo = AtomicBoolean(false)
        val io = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                ioEntered.set(true)
                block.run()
            }
        }
        val sqlite = object : AddressPackSqliteSuggest {
            override fun suggest(query: String, limit: Int): List<AddressSuggestion> {
                sqliteSawIo.set(ioEntered.get())
                return listOf(
                    AddressSuggestion(
                        label = "1 Test Street Brisbane QLD 4000",
                        placeId = "GAQLD1",
                        latitude = -27.0,
                        longitude = 153.0,
                        precision = AddressPrecision.HOUSE,
                        source = AddressPackIndex.SOURCE_ID,
                    ),
                )
            }

            override fun importedStates(): Set<String> = setOf("QLD")
        }
        val autocomplete = OwnedAddressAutocomplete(
            nominatim = AddressAutocomplete { emptyList() },
            pack = AddressPackIndex(emptyList()),
            sqlite = sqlite,
            ioDispatcher = io,
        )
        autocomplete.suggest("1 Test Street Brisbane")
        assertTrue("Owned pack must hop to IO before SQLite", ioEntered.get())
        assertTrue("SQLite suggest must run after IO hop", sqliteSawIo.get())
    }
}
