package com.truckie1.app.settings

import android.content.Intent
import android.net.Uri
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.trips.RouteEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/google_maps_route_handoff.feature — Maps Directions intent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class GoogleMapsRouteHandoffIntentTest {

    private val origin = RouteEndpoint("Depot", -27.45, 153.01)
    private val stopA = RouteEndpoint("Stop A", -27.46, 153.02)
    private val stopB = RouteEndpoint("Stop B", -27.465, 153.025)
    private val destination = RouteEndpoint("Customer", -27.47, 153.03)

    @Test
    fun googleMapsMultiStopUsesDirectionsUrlWithOriginWaypointsDestination() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to true))
        val intent = ExternalNavigationHandoff.buildRouteIntent(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            origin = origin,
            intermediateStops = listOf(stopA, stopB),
            destination = destination,
            flags = flags,
        )
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE, intent.`package`)
        val uri = requireNotNull(intent.data)
        assertEquals("https", uri.scheme)
        assertEquals("www.google.com", uri.host)
        assertTrue(uri.path!!.startsWith("/maps/dir"))
        assertEquals("1", uri.getQueryParameter("api"))
        assertEquals("-27.45,153.01", uri.getQueryParameter("origin"))
        assertEquals("-27.47,153.03", uri.getQueryParameter("destination"))
        assertEquals("-27.46,153.02|-27.465,153.025", uri.getQueryParameter("waypoints"))
        assertEquals("driving", uri.getQueryParameter("travelmode"))
        assertEquals("navigate", uri.getQueryParameter("dir_action"))
    }

    @Test
    fun googleMapsWithoutIntermediatesOmitsWaypointsParam() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to true))
        val intent = ExternalNavigationHandoff.buildRouteIntent(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            origin = origin,
            intermediateStops = emptyList(),
            destination = destination,
            flags = flags,
        )
        val uri = requireNotNull(intent.data)
        assertEquals("-27.45,153.01", uri.getQueryParameter("origin"))
        assertEquals("-27.47,153.03", uri.getQueryParameter("destination"))
        assertNull(uri.getQueryParameter("waypoints"))
    }

    @Test
    fun flagOffFallsBackToDestinationOnlyNavigationScheme() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to false))
        val intent = ExternalNavigationHandoff.buildRouteIntent(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            origin = origin,
            intermediateStops = listOf(stopA),
            destination = destination,
            flags = flags,
        )
        assertEquals(GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE, intent.`package`)
        val uri = requireNotNull(intent.data)
        assertEquals("google.navigation", uri.scheme)
        assertTrue(uri.schemeSpecificPart.startsWith("q=-27.47,153.03"))
        assertFalse(uri.toString().contains("waypoints"))
    }

    @Test
    fun nonGooglePackageUsesDestinationOnlyEvenWhenFlagOn() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF to true))
        val intent = ExternalNavigationHandoff.buildRouteIntent(
            packageName = "com.example.nav",
            origin = origin,
            intermediateStops = listOf(stopA),
            destination = destination,
            flags = flags,
        )
        assertEquals("com.example.nav", intent.`package`)
        assertEquals(Uri.parse("google.navigation:q=-27.47,153.03"), intent.data)
    }

    @Test
    fun legacyBuildIntentStillTargetsDestinationOnly() {
        val intent = ExternalNavigationHandoff.buildIntent(
            packageName = GoogleMapsRouteHandoffCatalog.GOOGLE_MAPS_PACKAGE,
            latitude = destination.latitude,
            longitude = destination.longitude,
        )
        assertEquals(Uri.parse("google.navigation:q=-27.47,153.03"), intent.data)
    }
}
