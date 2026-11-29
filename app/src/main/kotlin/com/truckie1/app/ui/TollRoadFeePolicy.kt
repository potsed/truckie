package com.truckie1.app.ui

/**
 * Estimates toll + admin extras for a pack toll point (ATNA-131 / ATNA-132).
 *
 * Public operator fee schedules (e.g. Linkt) are the amount SoT in the pack.
 * When [electronicTollTagSerial] is non-blank, video-matching extras are
 * omitted (tagged travel). When null / blank, video matching is included per
 * operator rules (`per_toll_point`, or `per_trip` for AirportlinkM7 exceptions).
 *
 * Gherkin: features/au_toll_roads_pack.feature,
 * features/vehicle_electronic_toll_tag.feature
 */
object TollRoadFeePolicy {
    const val VIDEO_MATCHING: String = "video_matching"
    const val APPLIES_WHEN_TAG_NOT_DETECTED: String = "electronic_tag_not_detected"
    const val VEHICLE_CLASS_HCV: String = "class_4_hcv"
    const val PERIOD_ALL_DAY: String = "all_day"
    const val PERIOD_PEAK: String = "peak"
    const val PERIOD_OFF_PEAK: String = "off_peak"

    data class LineItem(
        val type: String,
        val amountAud: Double,
        val label: String,
        val source: TollSource?,
    )

    data class PassageEstimate(
        val roadId: String,
        val tollPointId: String,
        val vehicleClass: String,
        val period: String,
        val electronicTollTagSerial: String?,
        val items: List<LineItem>,
        val totalAud: Double,
    ) {
        /** True when a non-blank serial was supplied (tagged rates). */
        val hasLinkedElectronicTollTag: Boolean
            get() = ElectronicTollTagCatalog.isTagged(electronicTollTagSerial)
    }

    fun estimatePassage(
        pack: TollRoadPack,
        roadId: String,
        tollPointId: String,
        vehicleClass: String = VEHICLE_CLASS_HCV,
        period: String = PERIOD_ALL_DAY,
        electronicTollTagSerial: String? = null,
    ): PassageEstimate {
        val road = pack.roads.firstOrNull { it.id == roadId }
            ?: error("Unknown toll road id: $roadId")
        val point = road.tollPoints.firstOrNull { it.id == tollPointId }
            ?: error("Unknown toll point id: $tollPointId on $roadId")
        val tollFee = selectTollFee(point.fees, vehicleClass, period)
            ?: error("No toll fee for $vehicleClass / $period on $roadId/$tollPointId")
        val amount = tollFee.amountAud
            ?: error("Toll fee missing amountAud on $roadId/$tollPointId")
        val items = mutableListOf(
            LineItem(
                type = tollFee.type,
                amountAud = amount,
                label = "Toll — ${point.name} ($vehicleClass, ${tollFee.period})",
                source = tollFee.source,
            ),
        )
        if (!ElectronicTollTagCatalog.isTagged(electronicTollTagSerial)) {
            videoMatchingExtra(pack, road)?.let { items += it }
        }
        val total = items.sumOf { it.amountAud }
        return PassageEstimate(
            roadId = roadId,
            tollPointId = tollPointId,
            vehicleClass = vehicleClass,
            period = tollFee.period,
            electronicTollTagSerial = electronicTollTagSerial?.trim()?.ifEmpty { null },
            items = items,
            totalAud = total,
        )
    }

    private fun selectTollFee(
        fees: List<TollFee>,
        vehicleClass: String,
        period: String,
    ): TollFee? {
        val forClass = fees.filter { it.type == "toll" && it.vehicleClass == vehicleClass }
        if (forClass.isEmpty()) return null
        forClass.firstOrNull { it.period == period }?.let { return it }
        // Peak/off-peak HCV: fall back to peak when "all_day" requested but only
        // peak/off_peak published (daytime dogfood).
        if (period == PERIOD_ALL_DAY) {
            forClass.firstOrNull { it.period == PERIOD_PEAK }?.let { return it }
            forClass.firstOrNull { it.period == PERIOD_OFF_PEAK }?.let { return it }
        }
        return forClass.firstOrNull()
    }

    private fun videoMatchingExtra(
        pack: TollRoadPack,
        road: TollRoad,
    ): LineItem? {
        val operator = pack.operators.firstOrNull { it.id == road.operatorId } ?: return null
        val fee = operator.adminFees.firstOrNull {
            it.type == VIDEO_MATCHING &&
                it.appliesWhen == APPLIES_WHEN_TAG_NOT_DETECTED
        } ?: return null
        val amount = fee.amountAud ?: return null
        val unit = fee.exceptions.firstOrNull { it.roadId == road.id }?.unit ?: fee.unit
        return LineItem(
            type = VIDEO_MATCHING,
            amountAud = amount,
            label = "Video matching ($unit)",
            source = fee.source,
        )
    }
}
