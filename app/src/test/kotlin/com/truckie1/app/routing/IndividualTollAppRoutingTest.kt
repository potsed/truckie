package com.truckie1.app.routing

import com.sun.net.httpserver.HttpServer
import com.truckie1.app.TruckieApp
import com.truckie1.app.ui.TollRoadPackJson
import com.truckie1.app.ui.TollRoadPackManifest
import com.truckie1.app.ui.TollRoadPackRefreshResult
import com.truckie1.app.ui.TollRoadPackRepository
import com.truckie1.flags.FlagKeys
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

/** Gherkin: features/individual_toll_selection.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = TruckieApp::class)
class IndividualTollAppRoutingTest {
    @Test
    fun appRoutesWithSavedChoicesFromActivePack() = runBlocking {
        val app = RuntimeEnvironment.getApplication() as TruckieApp
        val json = checkNotNull(javaClass.classLoader?.getResourceAsStream("tolls/allow_some_toll_list.json"))
            .bufferedReader().use { it.readText() }
        val pack = TollRoadPackJson.parse(json)
        val repository = object : TollRoadPackRepository {
            override fun loadActive() = pack
            override fun cachedVersion() = pack.manifest.version
            override fun refresh(remote: TollRoadPackManifest) = TollRoadPackRefreshResult.Unchanged(pack)
        }
        TruckieApp::class.java.getDeclaredField("tollRoadPackRepository").apply {
            isAccessible = true
            set(app, repository)
        }
        var request = ""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/route") { exchange ->
            request = exchange.requestBody.bufferedReader().use { it.readText() }
            val response = """{"error":"No path found"}""".toByteArray()
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.start()
        try {
            app.valhallaBaseUrl = "http://127.0.0.1:${server.address.port}"
            app.valhallaApiKey = ""
            app.featureFlags.setEnabled(FlagKeys.VALHALLA_LIVE, true)
            app.featureFlags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
            assertTrue(app.featureFlags.isEnabled(FlagKeys.INDIVIDUAL_TOLL_SELECTION))

            app.tollPreferenceStore.setMode(TollPreference.ALLOW_SOME)
            app.tollPreferenceStore.setRoadAllowed("fix-tunnel", false)
            assertEquals(setOf("fix-tunnel"), app.routeOptimizer.disallowedTollRoadIds)

            val prefs = TruckRoutingPreferences.DEFAULT.copy(
                tollPreference = TollPreference.ALLOW_SOME,
                disallowedTollRoadIds = app.routeOptimizer.disallowedTollRoadIds,
            )
            val start = RouteEndpoint("start", -27.4, 153.0)
            val end = RouteEndpoint("end", -27.5, 153.1)
            app.pathRouter().path(start, end, prefs)
            val excluded = JSONObject(request).getJSONArray("exclude_locations")
            assertEquals(1, excluded.length())
            assertEquals(-27.4753936, excluded.getJSONObject(0).getDouble("lat"), 0.0000001)

            app.featureFlags.setEnabled(FlagKeys.INDIVIDUAL_TOLL_SELECTION, false)
            assertTrue(app.routeOptimizer.disallowedTollRoadIds.isEmpty())
            app.pathRouter().path(start, end, prefs.copy(disallowedTollRoadIds = emptySet()))
            assertFalse(JSONObject(request).has("exclude_locations"))
            assertEquals(setOf("fix-tunnel"), app.tollPreferenceStore.disallowedRoads())
        } finally {
            server.stop(0)
        }
    }
}
