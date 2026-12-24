package com.truckie1.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.metrics.performance.JankStats
import com.truckie1.app.packs.PackUpdateScheduleGate
import com.truckie1.app.ui.JankStatsHook
import com.truckie1.app.ui.PrimaryNavigation
import com.truckie1.app.ui.TruckieRootApp
import com.truckie1.app.ui.TruckieRoutes
import com.truckie1.app.ui.setTruckieContent

/**
 * Sole launcher Activity. Always hosts the Compose NavHost shell
 * ([TruckieRootApp]) — no multi-Activity redirects (ATNA-74).
 */
class MainActivity : ComponentActivity() {
    private var pendingRoute by mutableStateOf(TruckieRoutes.HOME)
    private var jankStats: JankStats? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TruckieApp
        pendingRoute = PrimaryNavigation.resolveStartRoute(intent?.getStringExtra(EXTRA_ROUTE))
        setTruckieContent {
            TruckieRootApp(
                app = app,
                activity = this@MainActivity,
                startRoute = pendingRoute,
            )
        }
        // Optional dogfood jank listener (ff_jank_stats; default off).
        jankStats = JankStatsHook.maybeAttach(window, app.featureFlags)
    }

    override fun onResume() {
        super.onResume()
        // ATNA-187: enqueue pack-update periodic work after app is interactive —
        // never from Application.onCreate.
        val app = application as TruckieApp
        PackUpdateScheduleGate.ensureScheduledAfterAppLoad(
            context = this,
            flags = app.featureFlags,
            store = app.packUpdateScheduleStore,
        )
        app.startAddressPackImportAfterAppLoad()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = PrimaryNavigation.resolveStartRoute(intent.getStringExtra(EXTRA_ROUTE))
    }

    companion object {
        const val EXTRA_ROUTE = "truckie_route"
    }
}
