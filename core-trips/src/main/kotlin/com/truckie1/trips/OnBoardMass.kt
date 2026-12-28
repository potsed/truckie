package com.truckie1.trips

/**
 * Operating weight along a trip: vehicle baseline + on-board cargo + trailer
 * after each stop. The baseline is ready-to-work weight when kerb is saved,
 * otherwise the legacy tare. Kerb already includes full fuel and fluids.
 */
object OnBoardMass {
    fun operatingMassAfterStopT(
        baselineT: Double,
        stops: List<TripStop>,
        throughIndexInclusive: Int,
        trailerT: Double = 0.0,
    ): Double {
        require(baselineT > 0) { "baselineT must be positive" }
        require(trailerT >= 0) { "trailerT cannot be negative" }
        val cargoMass = OnBoardCargo.afterStops(stops, throughIndexInclusive).sumOf { it.massT }
        return baselineT + cargoMass + trailerT
    }

    fun peakOperatingMassT(
        baselineT: Double,
        stops: List<TripStop>,
        trailerT: Double = 0.0,
    ): Double {
        require(baselineT > 0) { "baselineT must be positive" }
        require(trailerT >= 0) { "trailerT cannot be negative" }
        val base = baselineT + trailerT
        if (stops.isEmpty()) return base
        var peak = base
        for (i in stops.indices) {
            val atStop = operatingMassAfterStopT(baselineT, stops, i, trailerT)
            if (atStop > peak) peak = atStop
        }
        return peak
    }

    fun exceedsGvm(
        baselineT: Double,
        gvmT: Double,
        stops: List<TripStop>,
        trailerT: Double = 0.0,
    ): Boolean = peakOperatingMassT(baselineT, stops, trailerT) > gvmT
}
