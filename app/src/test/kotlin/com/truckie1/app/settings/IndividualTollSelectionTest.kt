package com.truckie1.app.settings

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.truckie1.app.ui.TollRoadPack
import com.truckie1.app.ui.TollRoadPackJson
import com.truckie1.app.ui.TollRoadSelection
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/individual_toll_selection.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class IndividualTollSelectionTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val prefs = context.getSharedPreferences(TollPreferenceStore.PREFS_NAME, Context.MODE_PRIVATE)

    private fun pack(): TollRoadPack {
        val json = checkNotNull(javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"))
            .bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

    private fun flags() = LocalFeatureFlags(
        mapOf(
            FlagKeys.TOLLS to true,
            FlagKeys.AU_TOLL_ROADS_PACK to true,
            FlagKeys.INDIVIDUAL_TOLL_SELECTION to true,
        ),
    )

    @Test
    fun choicesPersistAndPreserveExistingPreferences() {
        prefs.edit()
            .putString(TollPreferenceStore.KEY, TollPreference.ALLOW_SOME.name)
            .putString("unrelated", "keep")
            .commit()
        val first = SharedTollPreferenceStore(context)
        assertTrue(first.disallowedRoads().isEmpty())
        assertEquals(2, prefs.all.size)

        first.setRoadAllowed("fix-gateway", false)
        first.setRoadAllowed("road-removed-from-pack", false)
        val restarted = SharedTollPreferenceStore(context)
        assertEquals(setOf("fix-gateway", "road-removed-from-pack"), restarted.disallowedRoads())

        restarted.setMode(TollPreference.ALLOW_ALL)
        restarted.setMode(TollPreference.ALLOW_SOME)
        restarted.setRoadAllowed("fix-gateway", true)

        assertEquals(setOf("road-removed-from-pack"), SharedTollPreferenceStore(context).disallowedRoads())
        assertEquals(TollPreference.ALLOW_SOME.name, prefs.getString(TollPreferenceStore.KEY, null))
        assertEquals("keep", prefs.getString("unrelated", null))
    }

    @Test
    fun selectionAppliesOnlyWhenAllowSomeAndAllFlagsAreEnabled() {
        val store = InMemoryTollPreferenceStore()
        store.setRoadAllowed("fix-gateway", false)
        val flags = flags()
        val pack = pack()
        val selection = TollRoadSelection(flags, { store }, { pack })

        assertEquals(setOf("fix-gateway"), selection.effectiveDisallowedRoads())
        for (mode in listOf(TollPreference.AVOID_ALL, TollPreference.ALLOW_ALL)) {
            store.setMode(mode)
            assertTrue(selection.effectiveDisallowedRoads().isEmpty())
        }
        store.setMode(TollPreference.ALLOW_SOME)
        for (flag in listOf(FlagKeys.TOLLS, FlagKeys.AU_TOLL_ROADS_PACK, FlagKeys.INDIVIDUAL_TOLL_SELECTION)) {
            flags.setEnabled(flag, false)
            assertTrue(selection.effectiveDisallowedRoads().isEmpty())
            flags.setEnabled(flag, true)
        }
        assertEquals(setOf("fix-gateway"), selection.effectiveDisallowedRoads())
    }

    @Test
    fun exclusionsUseOnlyDisallowedRoadPackPositions() {
        val pack = pack()
        val original = TollRoadPackJson.toJson(pack)
        val selection = TollRoadSelection(flags(), { InMemoryTollPreferenceStore() }, { pack })

        val exclusions = selection.resolve(setOf("fix-gateway", "fix-path"))

        assertEquals(listOf("fix-gateway", "fix-path"), exclusions.map { it.roadId })
        assertEquals(
            listOf(
                LatLngPoint(-27.4509945, 153.1041082),
                LatLngPoint(-27.6086368, 153.082044),
                LatLngPoint(-27.6156908, 153.0785171),
            ),
            exclusions[0].locations,
        )
        assertEquals(
            listOf(LatLngPoint(-27.471, 153.001), LatLngPoint(-27.46, 153.01)),
            exclusions[1].locations,
        )
        assertEquals(original, TollRoadPackJson.toJson(pack))
    }
}
