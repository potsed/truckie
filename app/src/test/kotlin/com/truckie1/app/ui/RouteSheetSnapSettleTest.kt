package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/route_sheet_snap_settle.feature —
 * nested-scroll fling must settle via flingBehavior, not animateTo(closest).
 */
class RouteSheetSnapSettleTest {

    private val anchors = MapHomeCatalog.sheetAnchorOffsets(containerHeightPx = 1000f)

    @Test
    fun catalogUsesFlingBehaviorForNestedScrollSettle() {
        assertTrue(MapHomeCatalog.usesNestedScrollBridge)
        assertTrue(MapHomeCatalog.usesFlingBehaviorForNestedScrollSettle)
        assertFalse(MapHomeCatalog.nestedScrollFlingUsesClosestAnchorAnimateTo)
    }

    @Test
    fun strongUpwardFlingFromBetweenPeekAndHalfSettlesTowardHalfOrFull() {
        // Between Peek (880) and Half (500) — offset decreases when expanding.
        val mid = (anchors.getValue(RouteSheetValue.Peek) + anchors.getValue(RouteSheetValue.Half)) / 2f
        val target = RouteSheetSnap.settleTarget(
            currentOffsetPx = mid,
            velocityY = -800f,
            anchors = anchors,
            velocityThresholdPx = 125f,
        )
        assertTrue(
            "strong upward fling should expand toward Half/Full, got $target",
            target == RouteSheetValue.Half || target == RouteSheetValue.Full,
        )
    }

    @Test
    fun strongDownwardFlingFromBetweenHalfAndFullSettlesTowardPeekOrHalf() {
        val mid = (anchors.getValue(RouteSheetValue.Half) + anchors.getValue(RouteSheetValue.Full)) / 2f
        val target = RouteSheetSnap.settleTarget(
            currentOffsetPx = mid,
            velocityY = 800f,
            anchors = anchors,
            velocityThresholdPx = 125f,
        )
        assertTrue(
            "strong downward fling should collapse toward Half/Peek, got $target",
            target == RouteSheetValue.Half || target == RouteSheetValue.Peek,
        )
    }

    @Test
    fun negligibleVelocitySettlesToNearestAnchor() {
        // Closer to Half (500) than Peek (880) or Full (80).
        val nearHalf = 520f
        assertEquals(
            RouteSheetValue.Half,
            RouteSheetSnap.settleTarget(
                currentOffsetPx = nearHalf,
                velocityY = 0f,
                anchors = anchors,
                velocityThresholdPx = 125f,
            ),
        )
    }

    @Test
    fun preFlingExpandOnlyWhenDraggingUpAndSheetNotFullyExpanded() {
        val minAnchor = anchors.values.min()
        assertTrue(
            RouteSheetSnap.shouldConsumePreFling(
                velocityY = -400f,
                currentOffsetPx = anchors.getValue(RouteSheetValue.Half),
                minAnchorPx = minAnchor,
            ),
        )
        assertFalse(
            RouteSheetSnap.shouldConsumePreFling(
                velocityY = 400f,
                currentOffsetPx = anchors.getValue(RouteSheetValue.Half),
                minAnchorPx = minAnchor,
            ),
        )
        assertFalse(
            RouteSheetSnap.shouldConsumePreFling(
                velocityY = -400f,
                currentOffsetPx = minAnchor,
                minAnchorPx = minAnchor,
            ),
        )
    }
}
