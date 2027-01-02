package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.RoutingBridgeConstraint
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.RouteEndpoint
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Gherkin: features/allow_some_toll_list.feature — Settings Allow some list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AllowSomeTollListComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fixturePack(): TollRoadPack {
        val json = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"),
        ) { "tiny toll fixture missing" }.bufferedReader().use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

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

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun allowSomeShowsTollRowsWithPriceAndUnavailableUntilRouted() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        )
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = true,
                    tollPreferenceStore = InMemoryTollPreferenceStore(),
                    tollRoadPack = fixturePack(),
                    selectedVehicle = hcvVehicle(),
                )
            }
        }

        composeRule.onNodeWithTag(AllowSomeTollListCatalog.LIST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.rowTestTag("fix-gateway", "murarrie"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("$20.74").assertIsDisplayed()
        composeRule.onAllNodesWithText(AllowSomeTollListCatalog.UNAVAILABLE)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun allowSomeShowsDetourDistanceFromFakeValhalla() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        )
        val extraKm = AllowSomeTollDetourPolicy.routeKm(COMPOSE_AROUND) -
            AllowSomeTollDetourPolicy.routeKm(COMPOSE_ON_TOLL)
        composeRule.setContent {
            TruckieTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SettingsScreen(
                        bufferM = 0.3,
                        featureFlags = flags,
                        showTollPreferences = true,
                        tollPreferenceStore = InMemoryTollPreferenceStore(),
                        tollRoadPack = fixturePack(),
                        selectedVehicle = hcvVehicle(),
                        pathRouter = ComposeFixtureRouter(),
                    )
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(String.format(Locale.US, "%.1f km", extraKm))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText(String.format(Locale.US, "%.1f km", extraKm))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun avoidAllHidesAllowSomeTollList() {
        val flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        )
        val store = InMemoryTollPreferenceStore()
        composeRule.setContent {
            TruckieTheme {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = flags,
                    showTollPreferences = true,
                    tollPreferenceStore = store,
                    tollRoadPack = fixturePack(),
                    selectedVehicle = hcvVehicle(),
                )
            }
        }

        composeRule.onNodeWithTag(TollsCatalog.modeTestTag(TollPreference.AVOID_ALL)).performClick()
        composeRule.onNodeWithTag(AllowSomeTollListCatalog.LIST_TAG).assertDoesNotExist()
    }

    private class ComposeFixtureRouter : PathRouter {
        override suspend fun path(
            start: RouteEndpoint,
            end: RouteEndpoint,
            preferences: TruckRoutingPreferences,
            customModel: TruckRoutingModel?,
            avoidUnderBridges: List<RoutingBridgeConstraint>,
        ): PathResult {
            val forward = start.latitude == -27.4700 && start.longitude == 153.0000
            val reverse = start.latitude == -27.4720 && start.longitude == 153.0020
            if (!forward && !reverse) {
                return PathResult.Blocked(reason = "compose fixture only routes the path-corridor endpoints")
            }
            val points = if (preferences.tollPreference == TollPreference.AVOID_ALL) {
                if (reverse) COMPOSE_AROUND.reversed() else COMPOSE_AROUND
            } else {
                if (reverse) COMPOSE_ON_TOLL.reversed() else COMPOSE_ON_TOLL
            }
            return PathResult.Ok(
                RoutePath(
                    id = "compose-fixture",
                    points = points,
                    source = RoutePath.SOURCE_VALHALLA,
                    preferences = preferences,
                ),
            )
        }
    }

    companion object {
        private val COMPOSE_ON_TOLL = listOf(
            LatLngPoint(-27.4700, 153.0000),
            LatLngPoint(-27.4710, 153.0010),
            LatLngPoint(-27.4720, 153.0020),
        )
        private val COMPOSE_AROUND = listOf(
            LatLngPoint(-27.4700, 153.0000),
            LatLngPoint(-27.4710, 153.0200),
            LatLngPoint(-27.4720, 153.0020),
        )
    }
}
