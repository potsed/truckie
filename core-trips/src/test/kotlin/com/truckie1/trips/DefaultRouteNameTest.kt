package com.truckie1.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Gherkin: features/default_route_name.feature
 * Default create-route name: "d MMM yyyy - Route [L]" from date letter index.
 */
class DefaultRouteNameTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 14)

    @Test
    fun firstRouteOfDateUsesLetterAAndDMmmYyyy() {
        assertEquals(
            "14 Dec 2026 - Route A",
            DefaultRouteName.format(date = today, existingCountOnDate = 0),
        )
    }

    @Test
    fun letterAdvancesWithExistingCountOnThatDate() {
        assertEquals("B", DefaultRouteName.letterForIndex(1))
        assertEquals("C", DefaultRouteName.letterForIndex(2))
        assertEquals(
            "14 Dec 2026 - Route B",
            DefaultRouteName.format(date = today, existingCountOnDate = 1),
        )
        assertEquals(
            "15 Dec 2026 - Route C",
            DefaultRouteName.format(date = today.plusDays(1), existingCountOnDate = 2),
        )
    }

    @Test
    fun letterContinuesPastZAsAaThenAb() {
        assertEquals("Z", DefaultRouteName.letterForIndex(25))
        assertEquals("AA", DefaultRouteName.letterForIndex(26))
        assertEquals("AB", DefaultRouteName.letterForIndex(27))
        assertEquals(
            "14 Dec 2026 - Route AA",
            DefaultRouteName.format(date = today, existingCountOnDate = 26),
        )
    }

    @Test
    fun resolveDateMapsChoiceToCalendarDay() {
        assertEquals(
            today,
            DefaultRouteName.resolveDate(RouteDateChoice.TODAY, today, customDate = null),
        )
        assertEquals(
            today.plusDays(1),
            DefaultRouteName.resolveDate(RouteDateChoice.TOMORROW, today, customDate = null),
        )
        val custom = today.plusDays(7)
        assertEquals(
            custom,
            DefaultRouteName.resolveDate(RouteDateChoice.CUSTOM, today, customDate = custom),
        )
    }

    @Test
    fun shouldApplyDefaultOnlyWhenNameNotEditedByUser() {
        assertTrue(DefaultRouteName.shouldApplyDefault(nameEditedByUser = false))
        assertFalse(DefaultRouteName.shouldApplyDefault(nameEditedByUser = true))
    }
}
