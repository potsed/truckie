package com.truckie1.app.ui

import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Snap / nested-scroll settle helpers for the map-home route sheet.
 *
 * Nested-scroll fling must settle through [FlingBehavior.performFling] (same contract as
 * Material3 `ConsumeSwipeWithinBottomSheetBoundsNestedScrollConnection`). Calling
 * `animateTo(closestAnchor)` from onPre/PostFling races [AnchoredDraggableDefaults.flingBehavior]
 * and can leave the sheet stuck between peek / half / full.
 *
 * Gherkin: features/route_sheet_snap_settle.feature
 */
object RouteSheetSnap {

    /**
     * Velocity-aware settle target for vertical sheet anchors where **larger Y offset =
     * more collapsed** (Peek > Half > Full).
     *
     * - |velocity| ≥ [velocityThresholdPx]: next anchor in fling direction
     * - otherwise: nearest anchor by distance (positional threshold at midpoints)
     */
    fun settleTarget(
        currentOffsetPx: Float,
        velocityY: Float,
        anchors: Map<RouteSheetValue, Float>,
        velocityThresholdPx: Float,
    ): RouteSheetValue {
        require(anchors.isNotEmpty()) { "anchors required" }
        val ordered = anchors.entries.sortedBy { it.value } // Full … Peek (ascending Y)
        if (kotlin.math.abs(velocityY) >= velocityThresholdPx) {
            // Negative velocity → expand (smaller Y); positive → collapse (larger Y).
            val searchUpwards = velocityY < 0f
            return if (searchUpwards) {
                ordered.lastOrNull { it.value < currentOffsetPx - 0.5f }?.key
                    ?: ordered.first().key
            } else {
                ordered.firstOrNull { it.value > currentOffsetPx + 0.5f }?.key
                    ?: ordered.last().key
            }
        }
        return anchors.minBy { (_, offset) -> kotlin.math.abs(offset - currentOffsetPx) }.key
    }

    /** Material3 sheet pre-fling expand gate (drag up while not fully expanded). */
    fun shouldConsumePreFling(
        velocityY: Float,
        currentOffsetPx: Float,
        minAnchorPx: Float,
    ): Boolean = velocityY < 0f && currentOffsetPx > minAnchorPx

    /**
     * Settle [state] via [flingBehavior] inside an [anchoredDrag] scope — the correct nested
     * fling path for Compose Foundation 1.8+ / Material3 sheets.
     */
    suspend fun flingToAnchor(
        state: AnchoredDraggableState<RouteSheetValue>,
        flingBehavior: FlingBehavior,
        initialVelocity: Float,
    ): Float {
        var consumedVelocity = 0f
        state.anchoredDrag {
            val scrollScope =
                object : ScrollScope {
                    override fun scrollBy(pixels: Float): Float {
                        val min = state.anchors.minPosition()
                        val max = state.anchors.maxPosition()
                        val current = if (state.offset.isNaN()) 0f else state.offset
                        val newOffset = (current + pixels).coerceIn(min, max)
                        val consumed = newOffset - current
                        dragTo(newOffset)
                        return consumed
                    }
                }
            consumedVelocity = with(flingBehavior) { scrollScope.performFling(initialVelocity) }
        }
        return consumedVelocity
    }

    /**
     * Nested-scroll bridge matching Material3 bottom sheets: edge drags move the sheet;
     * flings settle through [flingBehavior], not closest-anchor [animateTo].
     */
    fun nestedScrollConnection(
        state: AnchoredDraggableState<RouteSheetValue>,
        flingBehavior: FlingBehavior,
        orientation: Orientation = Orientation.Vertical,
    ): NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = offsetAxis(available)
            return if (delta < 0 && source == NestedScrollSource.UserInput) {
                dispatchDeltaAsOffset(delta)
            } else {
                Offset.Zero
            }
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val delta = offsetAxis(available)
            return if (source == NestedScrollSource.UserInput && delta != 0f) {
                dispatchDeltaAsOffset(delta)
            } else {
                Offset.Zero
            }
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            val toFling = velocityAxis(available)
            val currentOffset = if (state.offset.isNaN()) {
                state.anchors.positionOf(state.targetValue)
            } else {
                state.offset
            }
            val minAnchor = state.anchors.minPosition()
            return if (shouldConsumePreFling(toFling, currentOffset, minAnchor)) {
                flingToAnchor(state, flingBehavior, toFling)
                available
            } else {
                Velocity.Zero
            }
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val toFling = velocityAxis(available)
            val consumedAlongAxis = flingToAnchor(state, flingBehavior, toFling)
            return if (orientation == Orientation.Horizontal) {
                Velocity(consumedAlongAxis, consumed.y)
            } else {
                Velocity(consumed.x, consumedAlongAxis)
            }
        }

        private fun dispatchDeltaAsOffset(delta: Float): Offset {
            val consumed = state.dispatchRawDelta(delta)
            return Offset(
                x = if (orientation == Orientation.Horizontal) consumed else 0f,
                y = if (orientation == Orientation.Vertical) consumed else 0f,
            )
        }

        private fun velocityAxis(velocity: Velocity): Float =
            if (orientation == Orientation.Horizontal) velocity.x else velocity.y

        private fun offsetAxis(offset: Offset): Float =
            if (orientation == Orientation.Horizontal) offset.x else offset.y
    }
}
