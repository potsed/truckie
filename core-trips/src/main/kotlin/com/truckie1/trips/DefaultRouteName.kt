package com.truckie1.trips

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Default create-route name: `"d MMM yyyy - Route [L]"`.
 *
 * [L] is A for the first route on that date, B for the second, … then AA after Z.
 * Gherkin: features/default_route_name.feature
 */
object DefaultRouteName {
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    /**
     * Excel-style column letters: 0 → A, 25 → Z, 26 → AA, 27 → AB.
     */
    fun letterForIndex(index: Int): String {
        require(index >= 0) { "index must be >= 0" }
        var n = index
        val chars = ArrayList<Char>()
        while (true) {
            chars.add('A' + (n % 26))
            n = n / 26 - 1
            if (n < 0) break
        }
        return chars.asReversed().joinToString("")
    }

    fun format(date: LocalDate, existingCountOnDate: Int): String {
        require(existingCountOnDate >= 0) { "existingCountOnDate must be >= 0" }
        val letter = letterForIndex(existingCountOnDate)
        return "${date.format(dateFormatter)} - Route $letter"
    }

    fun resolveDate(
        dateChoice: RouteDateChoice,
        today: LocalDate,
        customDate: LocalDate?,
    ): LocalDate = when (dateChoice) {
        RouteDateChoice.TODAY -> today
        RouteDateChoice.TOMORROW -> today.plusDays(1)
        RouteDateChoice.CUSTOM -> requireNotNull(customDate) {
            "customDate required when dateChoice is CUSTOM"
        }
    }

    /** Refresh the field from the chosen date only while the driver has not typed. */
    fun shouldApplyDefault(nameEditedByUser: Boolean): Boolean = !nameEditedByUser
}
