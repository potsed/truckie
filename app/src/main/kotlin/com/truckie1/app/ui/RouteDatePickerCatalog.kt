package com.truckie1.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Create-route "Pick a date" uses a Material3 date picker. The chosen day
 * comes from the picker, never from a hardcoded today+7 offset.
 *
 * Gherkin: features/route_date_picker.feature
 * Ships with ff_map_home (no separate flag).
 */
object RouteDatePickerCatalog {
    const val DIALOG_TEST_TAG: String = "date_picker_dialog"
    const val CONFIRM_TEST_TAG: String = "date_picker_confirm"
    const val DISMISS_TEST_TAG: String = "date_picker_dismiss"

    /** Material3 DatePicker stores the selected day as UTC midnight millis. */
    fun pickerUtcMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun localDateFromPickerUtcMillis(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    fun canConfirmCustom(customDate: LocalDate?): Boolean = customDate != null

    fun chosenOrNull(customDate: LocalDate?): LocalDate? = customDate
}
