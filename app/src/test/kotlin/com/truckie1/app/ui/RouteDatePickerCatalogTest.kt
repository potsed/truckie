package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Gherkin: features/route_date_picker.feature — picker millis and chosen day.
 */
class RouteDatePickerCatalogTest {

    @Test
    fun pickerUtcMillisRoundTripKeepsCalendarDay() {
        val chosen = LocalDate.of(2026, 12, 31)
        val millis = RouteDatePickerCatalog.pickerUtcMillis(chosen)
        assertEquals(chosen, RouteDatePickerCatalog.localDateFromPickerUtcMillis(millis))
        assertEquals(
            chosen.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            millis,
        )
    }

    @Test
    fun customChoiceRequiresADayFromThePicker() {
        assertFalse(RouteDatePickerCatalog.canConfirmCustom(customDate = null))
        assertTrue(RouteDatePickerCatalog.canConfirmCustom(LocalDate.of(2026, 12, 24)))
    }

    @Test
    fun plusSevenIsNotAChosenDate() {
        val today = LocalDate.of(2026, 12, 24)
        assertNull(RouteDatePickerCatalog.chosenOrNull(customDate = null))
        assertEquals(
            LocalDate.of(2026, 12, 26),
            RouteDatePickerCatalog.chosenOrNull(LocalDate.of(2026, 12, 26)),
        )
        assertFalse(
            RouteDatePickerCatalog.chosenOrNull(null) == today.plusDays(7),
        )
    }
}
