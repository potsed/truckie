package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Gherkin: features/allow_some_toll_list.feature — Allow some toll rows from a tiny fixture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AllowSomeTollListCatalogTest {

    private fun fixturePack(): TollRoadPack {
        val json = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"),
        ) { "tiny toll fixture missing" }.bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

    private fun flagsOn(): LocalFeatureFlags = LocalFeatureFlags(
        mapOf(
            FlagKeys.TOLLS to true,
            FlagKeys.AU_TOLL_ROADS_PACK to true,
        ),
    )

    private fun hcvVehicle() = Vehicle(
        rego = "ABC123",
        nickname = "Rigid HCV",
        vehicleType = "Rigid",
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = 12.0,
        gcmT = 18.0,
        axleCount = 2,
    )

    private fun lcvVehicle() = hcvVehicle().copy(
        nickname = "LCV",
        gvmT = 3.5,
        gcmT = 3.5,
        massT = 2.5,
        tareT = 1.8,
    )

    @Test
    fun allowSomeListsNamePriceAndDistanceFromFixture() {
        val pack = fixturePack()
        val rows = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = pack,
            vehicle = hcvVehicle(),
        )
        val kuraby = rows.single { it.tollPointId == "kuraby-compton-road" }
        assertEquals("Fixture Gateway · Kuraby and Compton Road toll points", kuraby.name)
        assertEquals("$12.24", kuraby.priceLabel)
        val expectedKm = BridgeMarkersVisibility.distanceKm(
            -27.6086368,
            153.082044,
            -27.6156908,
            153.0785171,
        )
        assertEquals(String.format(Locale.US, "%.1f km", expectedKm), kuraby.distanceLabel)

        val murarrie = rows.single { it.tollPointId == "murarrie" }
        assertEquals("$20.74", murarrie.priceLabel)
        assertEquals(AllowSomeTollListCatalog.UNAVAILABLE, murarrie.distanceLabel)
    }

    @Test
    fun openCentrelinePathShowsKilometreLength() {
        val rows = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = fixturePack(),
            vehicle = hcvVehicle(),
        )
        val expectedKm =
            BridgeMarkersVisibility.distanceKm(-27.4700, 153.0000, -27.4710, 153.0010) +
                BridgeMarkersVisibility.distanceKm(-27.4710, 153.0010, -27.4720, 153.0020)
        assertEquals(
            String.format(Locale.US, "%.1f km", expectedKm),
            rows.single { it.tollPointId == "path-corridor" }.distanceLabel,
        )
    }

    @Test
    fun closedOutlinePathDoesNotInventALength() {
        val rows = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = fixturePack(),
            vehicle = hcvVehicle(),
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            rows.single { it.tollPointId == "closed-outline" }.distanceLabel,
        )
    }

    @Test
    fun lcvVehicleUsesClass3PackPrice() {
        val rows = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = fixturePack(),
            vehicle = lcvVehicle(),
        )
        assertEquals("$9.04", rows.single { it.tollPointId == "murarrie" }.priceLabel)
    }

    @Test
    fun missingClassPriceAndMissingVehicleShowUnavailable() {
        val pack = fixturePack()
        val withVehicle = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = pack,
            vehicle = hcvVehicle(),
        )
        assertEquals(
            AllowSomeTollListCatalog.UNAVAILABLE,
            withVehicle.single { it.tollPointId == "missing-hcv" }.priceLabel,
        )

        val noVehicle = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = pack,
            vehicle = null,
        )
        assertTrue(noVehicle.isNotEmpty())
        noVehicle.forEach { row ->
            assertEquals(AllowSomeTollListCatalog.UNAVAILABLE, row.priceLabel)
        }
    }

    @Test
    fun peakAndOffPeakPackAmountsAreBothShown() {
        val tunnel = AllowSomeTollListCatalog.rows(
            flags = flagsOn(),
            preference = TollPreference.ALLOW_SOME,
            pack = fixturePack(),
            vehicle = hcvVehicle(),
        ).single { it.tollPointId == "tunnel" }
        assertEquals("$20.30 / $17.92", tunnel.priceLabel)
        assertEquals(AllowSomeTollListCatalog.UNAVAILABLE, tunnel.distanceLabel)
    }

    @Test
    fun listHiddenUnlessAllowSomeAndBothFlagsOn() {
        val pack = fixturePack()
        val vehicle = hcvVehicle()
        assertTrue(
            AllowSomeTollListCatalog.shouldShow(
                flags = flagsOn(),
                preference = TollPreference.ALLOW_SOME,
            ),
        )
        assertTrue(
            AllowSomeTollListCatalog.rows(
                flags = flagsOn(),
                preference = TollPreference.AVOID_ALL,
                pack = pack,
                vehicle = vehicle,
            ).isEmpty(),
        )
        assertTrue(
            AllowSomeTollListCatalog.rows(
                flags = flagsOn(),
                preference = TollPreference.ALLOW_ALL,
                pack = pack,
                vehicle = vehicle,
            ).isEmpty(),
        )

        val tollsOff = LocalFeatureFlags(mapOf(FlagKeys.AU_TOLL_ROADS_PACK to true))
        assertFalse(
            AllowSomeTollListCatalog.shouldShow(tollsOff, TollPreference.ALLOW_SOME),
        )
        assertTrue(
            AllowSomeTollListCatalog.rows(
                flags = tollsOff,
                preference = TollPreference.ALLOW_SOME,
                pack = pack,
                vehicle = vehicle,
            ).isEmpty(),
        )

        val packOff = LocalFeatureFlags(mapOf(FlagKeys.TOLLS to true))
        assertFalse(
            AllowSomeTollListCatalog.shouldShow(packOff, TollPreference.ALLOW_SOME),
        )
        assertTrue(
            AllowSomeTollListCatalog.rows(
                flags = packOff,
                preference = TollPreference.ALLOW_SOME,
                pack = pack,
                vehicle = vehicle,
            ).isEmpty(),
        )
        assertNull(TollVehicleClassPolicy.linktClass(null))
    }
}
