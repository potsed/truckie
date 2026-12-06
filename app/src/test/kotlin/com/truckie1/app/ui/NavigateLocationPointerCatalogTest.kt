package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.location.modes.RenderMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/navigate_location_pointer.feature — ATNA-147.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class NavigateLocationPointerCatalogTest {

    @Test
    fun flagKeyAndCatalogDefaultsOn() {
        assertEquals("ff_navigate_location_pointer", FlagKeys.NAVIGATE_LOCATION_POINTER)
        assertEquals(
            FlagKeys.NAVIGATE_LOCATION_POINTER,
            NavigateLocationPointerCatalog.FLAG_KEY,
        )
        assertTrue(NavigateLocationPointerCatalog.DEFAULT_ENABLED)
        assertTrue(NavigateLocationPointerCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertTrue(NavigateLocationPointerCatalog.usesMapLibreLocationComponent)
        assertFalse(NavigateLocationPointerCatalog.usesAnnotationManager)
        assertTrue(NavigateLocationPointerCatalog.homeKeepsSmallBluePuck)
        assertTrue(NavigateLocationPointerCatalog.navigateUsesCoursePointer)
        assertFalse(NavigateLocationPointerCatalog.matchesHomeBluePuck)
        assertEquals("GPS", NavigateLocationPointerCatalog.NAVIGATE_RENDER_MODE)
        assertEquals("NORMAL", NavigateLocationPointerCatalog.HOME_RENDER_MODE)
        val flags = LocalFeatureFlags()
        assertFalse(NavigateLocationPointerCatalog.isEnabled(flags))
        NavigateLocationPointerCatalog.setEnabled(flags, true)
        assertTrue(NavigateLocationPointerCatalog.isEnabled(flags))
    }

    @Test
    fun coursePointerOnlyWhileNavigatingWhenFlagOn() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.NAVIGATE_LOCATION_POINTER to true),
        )
        assertTrue(NavigateLocationPointerCatalog.isNavigating(routePathPointCount = 2))
        assertTrue(NavigateLocationPointerCatalog.isNavigating(routePathPointCount = 12))
        assertFalse(NavigateLocationPointerCatalog.isNavigating(routePathPointCount = 0))
        assertFalse(NavigateLocationPointerCatalog.isNavigating(routePathPointCount = 1))
        assertTrue(
            NavigateLocationPointerCatalog.shouldUseCoursePointer(
                flags = flags,
                navigating = true,
            ),
        )
        assertFalse(
            NavigateLocationPointerCatalog.shouldUseCoursePointer(
                flags = flags,
                navigating = false,
            ),
        )
        val off = LocalFeatureFlags()
        assertFalse(
            NavigateLocationPointerCatalog.shouldUseCoursePointer(
                flags = off,
                navigating = true,
            ),
        )
    }

    @Test
    fun navigateAppearanceUsesGpsPointerNotHomePuck() {
        val flags = LocalFeatureFlags(
            mapOf(FlagKeys.NAVIGATE_LOCATION_POINTER to true),
        )
        val navigate = NavigateLocationPointerCatalog.appearance(
            flags = flags,
            navigating = true,
            headingUp = false,
        )
        assertTrue(navigate.useCoursePointer)
        assertEquals(RenderMode.GPS, navigate.renderMode)
        assertTrue(navigate.applyGpsDrawable)
        assertFalse(navigate.applyBluePuckTint)
        assertFalse(navigate.pulseEnabled)
        assertFalse(navigate.matchesHomeBluePuck)

        val home = NavigateLocationPointerCatalog.appearance(
            flags = flags,
            navigating = false,
            headingUp = true,
        )
        assertFalse(home.useCoursePointer)
        assertEquals(RenderMode.NORMAL, home.renderMode)
        assertFalse(home.applyGpsDrawable)
        assertTrue(home.applyBluePuckTint)
        assertTrue(home.pulseEnabled)
        assertTrue(home.matchesHomeBluePuck)
    }

    @Test
    fun flagOffFallsBackToHeadingUpRenderModes() {
        val flags = LocalFeatureFlags()
        val headingOn = NavigateLocationPointerCatalog.appearance(
            flags = flags,
            navigating = true,
            headingUp = true,
        )
        assertFalse(headingOn.useCoursePointer)
        assertEquals(RenderMode.GPS, headingOn.renderMode)
        assertTrue(headingOn.applyBluePuckTint)
        assertTrue(headingOn.pulseEnabled)

        val headingOff = NavigateLocationPointerCatalog.appearance(
            flags = flags,
            navigating = true,
            headingUp = false,
        )
        assertEquals(RenderMode.NORMAL, headingOff.renderMode)
    }

    @Test
    fun createsCoursePointerBitmapDistinctFromHomePuckColor() {
        val bitmap = NavigateLocationPointerCatalog.createCoursePointerBitmap(64)
        assertNotNull(bitmap)
        assertEquals(64, bitmap.width)
        assertEquals(64, bitmap.height)
        assertFalse(bitmap.isRecycled)
        // Catalog colours / shapes differ from the home circular puck.
        assertTrue(
            NavigateLocationPointerCatalog.POINTER_COLOR_HEX != MapLocationPuck.PUCK_COLOR_HEX,
        )
        assertFalse(NavigateLocationPointerCatalog.matchesHomeBluePuck)
        assertTrue(NavigateLocationPointerCatalog.navigateUsesCoursePointer)
        assertTrue(NavigateLocationPointerCatalog.usesMapLibreLocationComponent)
        assertFalse(NavigateLocationPointerCatalog.usesAnnotationManager)
    }
}
