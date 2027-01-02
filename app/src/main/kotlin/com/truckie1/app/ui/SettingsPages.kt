package com.truckie1.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.truckie1.app.R
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Every Settings page. To add a page, add an entry here and a [SettingsItem.Page]
 * in [SettingsTree]. Navigation, titles and back behaviour follow automatically.
 */
enum class SettingsPage(
    val id: String,
    @param:StringRes val titleRes: Int,
    val icon: ImageVector? = null,
) {
    ROOT("root", R.string.settings),
    TRIP("trip", R.string.settings_group_trip, Icons.Filled.Route),
    DEFAULT_STOPS("default_stops", R.string.settings_daily_default_label),
    TOLLS("tolls", R.string.settings_toll_label),
    ALLOWED_TOLLS("allowed_tolls", R.string.settings_allowed_tolls),
    NAVIGATION_APP("navigation_app", R.string.settings_nav_app_label),
    PACKS("packs", R.string.settings_group_packs, Icons.Filled.Download),
    ADDRESS_PACKS("address_packs", R.string.settings_address_packs),
    PACK_UPDATES("pack_updates", R.string.settings_pack_update_section),
    ADVANCED("advanced", R.string.settings_group_advanced, Icons.Filled.Tune),
    LEGAL("legal", R.string.settings_group_legal, Icons.Filled.Gavel),
    ;

    val linkTag: String get() = "settings_open_$id"

    val route: String get() = "${SettingsPagesCatalog.ROUTE}/$id"

    companion object {
        fun fromId(id: String?): SettingsPage = entries.firstOrNull { it.id == id } ?: ROOT
    }
}

/**
 * Multi-page Settings (`ff_settings_pages`). Off shows the same content on one page.
 * Gherkin: features/settings_pages.feature
 */
object SettingsPagesCatalog {
    const val FLAG_KEY: String = FlagKeys.SETTINGS_PAGES
    const val DEFAULT_ENABLED: Boolean = true
    const val ROUTE: String = "settings_page"
    const val ARG_PAGE: String = "page"
    const val ROUTE_PATTERN: String = "$ROUTE/{$ARG_PAGE}"

    private val chromeRoutes =
        setOf(
            TruckieRoutes.SETTINGS,
            SettingsPagesCatalog.ROUTE,
            TruckieRoutes.LICENSES,
            PackDownloadTermsNoticeCatalog.ROUTE,
        )

    fun isEnabled(flags: FeatureFlags?): Boolean = flags?.isEnabled(FLAG_KEY) == true

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    /** True when [route] uses the Settings top bar and page frame. */
    fun usesSettingsChrome(
        flags: FeatureFlags,
        route: String?,
    ): Boolean = isEnabled(flags) && TruckieRoutes.baseRoute(route) in chromeRoutes

    fun pageFor(entry: NavBackStackEntry?): SettingsPage = SettingsPage.fromId(entry?.arguments?.getString(SettingsPagesCatalog.ARG_PAGE))
}

/** Registers the Settings root and every sub-page on the NavHost. */
fun NavGraphBuilder.settingsDestinations(
    navController: NavHostController,
    content: @Composable (page: SettingsPage, open: (SettingsPage) -> Unit) -> Unit,
) {
    val open: (SettingsPage) -> Unit = { page ->
        // Sub-pages share one destination, so launchSingleTop would replace the parent page.
        if (SettingsPagesCatalog.pageFor(navController.currentBackStackEntry) != page) {
            navController.navigate(page.route)
        }
    }
    composable(TruckieRoutes.SETTINGS) { content(SettingsPage.ROOT, open) }
    composable(
        route = SettingsPagesCatalog.ROUTE_PATTERN,
        arguments = listOf(navArgument(SettingsPagesCatalog.ARG_PAGE) { type = NavType.StringType }),
    ) { entry -> content(SettingsPagesCatalog.pageFor(entry), open) }
}

/** One entry in the Settings tree. */
sealed interface SettingsItem {
    /** Opens [page]. Hidden when [items] is empty. [summary] shows the current value. */
    class Page(
        val page: SettingsPage,
        val items: List<SettingsItem>,
        val summary: String? = null,
    ) : SettingsItem

    /** A row grouped into one card with the rows beside it. */
    class Row(
        val content: SettingsGroupRow,
    ) : SettingsItem

    /** A standalone block that draws its own cards. */
    class Block(
        val content: SettingsGroupRow,
    ) : SettingsItem
}

/** Builds a page, skipping hidden (null) items and empty sub-pages. */
fun settingsPage(
    page: SettingsPage,
    items: List<SettingsItem?>,
    summary: String? = null,
): SettingsItem.Page = SettingsItem.Page(page, visible(items), summary)

fun settingsPage(
    page: SettingsPage,
    vararg items: SettingsItem?,
    summary: String? = null,
): SettingsItem.Page = settingsPage(page, items.toList(), summary)

private fun visible(items: List<SettingsItem?>): List<SettingsItem> = items.filterNotNull().filterNot(::isEmptyPage)

private fun isEmptyPage(item: SettingsItem): Boolean = item is SettingsItem.Page && item.items.isEmpty()

/** Finds the items shown on [page]. */
fun List<SettingsItem>.itemsFor(page: SettingsPage): List<SettingsItem> {
    if (page == SettingsPage.ROOT) return this
    return findPage(page)?.items.orEmpty()
}

private fun List<SettingsItem>.findPage(page: SettingsPage): SettingsItem.Page? {
    val pages = filterIsInstance<SettingsItem.Page>()
    return pages.firstNotNullOfOrNull { if (it.page == page) it else it.items.findPage(page) }
}
