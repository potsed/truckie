package com.truckie1.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.maplibre.android.location.modes.RenderMode

/**
 * Navigate course / heading location pointer (ATNA-147).
 *
 * While Navigate is active and `ff_navigate_location_pointer` is on, the
 * MapLibre [LocationComponent][org.maplibre.android.location.LocationComponent]
 * uses [RenderMode.GPS] with a `gpsDrawable` course pointer — not a large blue
 * puck that tries to match the home small puck. Home keeps the small blue
 * [RenderMode.NORMAL] puck (+ pulse).
 *
 * Native location/bearing only — no Annotation revival / rewrite.
 *
 * Defaults **on**. Gherkin: features/navigate_location_pointer.feature
 */
object NavigateLocationPointerCatalog {
    const val FLAG_KEY: String = FlagKeys.NAVIGATE_LOCATION_POINTER

    /** Ship / dogfood default after ATNA-147. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val usesMapLibreLocationComponent: Boolean = true
    const val usesAnnotationManager: Boolean = false
    const val homeKeepsSmallBluePuck: Boolean = true
    const val navigateUsesCoursePointer: Boolean = true
    const val matchesHomeBluePuck: Boolean = false

    const val NAVIGATE_RENDER_MODE: String = "GPS"
    const val HOME_RENDER_MODE: String = "NORMAL"

    /** Fill for the course chevron — distinct from home puck blue tint stack. */
    const val POINTER_COLOR_HEX: String = "#1A73E8"

    /** CabView navy chevron when `ff_cabview_redesign` is on. */
    fun pointerColorHex(flags: FeatureFlags): String =
        if (CabViewCatalog.isEnabled(flags)) {
            CabViewCatalog.COURSE_POINTER_COLOR_HEX
        } else {
            POINTER_COLOR_HEX
        }

    fun coursePointerDrawableRes(flags: FeatureFlags): Int =
        if (CabViewCatalog.isEnabled(flags)) {
            com.truckie1.app.R.drawable.map_location_course_pointer_cabview
        } else {
            com.truckie1.app.R.drawable.map_location_course_pointer
        }

    /** Home small blue puck (flag on, not navigating). */
    val HOME_APPEARANCE: LocationAppearance = LocationAppearance(
        useCoursePointer = false,
        renderMode = RenderMode.NORMAL,
        applyGpsDrawable = false,
        applyBluePuckTint = true,
        pulseEnabled = MapLocationPuck.pulseEnabled,
        pulseFadeEnabled = MapLocationPuck.pulseFadeEnabled,
        matchesHomeBluePuck = true,
        coursePointerDrawableRes = com.truckie1.app.R.drawable.map_location_course_pointer,
    )

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.NAVIGATE_LOCATION_POINTER)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.NAVIGATE_LOCATION_POINTER, enabled)
    }

    /** Active Navigate path = at least a start→end polyline (2+ points). */
    fun isNavigating(routePathPointCount: Int): Boolean = routePathPointCount >= 2

    fun shouldUseCoursePointer(flags: FeatureFlags, navigating: Boolean): Boolean =
        isEnabled(flags) && navigating

    /**
     * LocationComponent appearance for home vs Navigate.
     *
     * Flag off → existing [MapLocationFollow] heading-up render behaviour.
     * Flag on + navigating → GPS course pointer (no blue-puck tint / pulse).
     * Flag on + home → small blue NORMAL puck (even when camera is heading-up).
     */
    fun appearance(
        flags: FeatureFlags,
        navigating: Boolean,
        headingUp: Boolean,
    ): LocationAppearance {
        val pointerRes = coursePointerDrawableRes(flags)
        if (shouldUseCoursePointer(flags, navigating)) {
            return LocationAppearance(
                useCoursePointer = true,
                renderMode = RenderMode.GPS,
                applyGpsDrawable = true,
                applyBluePuckTint = false,
                pulseEnabled = false,
                pulseFadeEnabled = false,
                matchesHomeBluePuck = false,
                coursePointerDrawableRes = pointerRes,
            )
        }
        if (!isEnabled(flags)) {
            return LocationAppearance(
                useCoursePointer = false,
                renderMode = MapLocationFollow.followingRenderModeInt(headingUp),
                applyGpsDrawable = false,
                applyBluePuckTint = true,
                pulseEnabled = MapLocationPuck.pulseEnabled,
                pulseFadeEnabled = MapLocationPuck.pulseFadeEnabled,
                matchesHomeBluePuck = true,
                coursePointerDrawableRes = pointerRes,
            )
        }
        // Flag on, not navigating: home small blue puck.
        return LocationAppearance(
            useCoursePointer = false,
            renderMode = RenderMode.NORMAL,
            applyGpsDrawable = false,
            applyBluePuckTint = true,
            pulseEnabled = MapLocationPuck.pulseEnabled,
            pulseFadeEnabled = MapLocationPuck.pulseFadeEnabled,
            matchesHomeBluePuck = true,
            coursePointerDrawableRes = pointerRes,
        )
    }

    /**
     * Distinct course chevron bitmap (test / documentation aid).
     * Production MapLibre uses `R.drawable.map_location_course_pointer`
     * (or CabView navy variant when `ff_cabview_redesign` is on).
     */
    fun createCoursePointerBitmap(
        sizePx: Int = 64,
        colorHex: String = POINTER_COLOR_HEX,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(colorHex)
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.06f
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            // Tip at top (bearing 0); MapLibre rotates by GPS course.
            moveTo(sizePx * 0.50f, sizePx * 0.08f)
            lineTo(sizePx * 0.88f, sizePx * 0.88f)
            lineTo(sizePx * 0.50f, sizePx * 0.70f)
            lineTo(sizePx * 0.12f, sizePx * 0.88f)
            close()
        }
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)
        return bitmap
    }

    data class LocationAppearance(
        val useCoursePointer: Boolean,
        val renderMode: Int,
        val applyGpsDrawable: Boolean,
        val applyBluePuckTint: Boolean,
        val pulseEnabled: Boolean,
        val pulseFadeEnabled: Boolean,
        val matchesHomeBluePuck: Boolean,
        val coursePointerDrawableRes: Int = com.truckie1.app.R.drawable.map_location_course_pointer,
    )
}
