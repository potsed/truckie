package com.truckie1.app.ui

import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses the AU toll-roads JSON envelope (ATNA-131).
 * Prefer null / omit over inventing. Fee [TollSource] is required on every fee.
 */
object TollRoadPackJson {
    const val ASSET_PATH: String = "tolls/au_toll_roads.json"

    fun parse(json: String): TollRoadPack {
        val root = JSONObject(json)
        val manifest = parseManifest(root.getJSONObject("manifest"))
        val operators = parseOperators(root.optJSONArray("operators"))
        val roads = parseRoads(root.optJSONArray("roads"))
        require(roads.isNotEmpty()) { "toll pack roads must not be empty" }
        return TollRoadPack(
            manifest = manifest,
            operators = operators,
            roads = roads,
            source = TollRoadPackSource.BUNDLED_SAMPLE,
        )
    }

    fun toJson(pack: TollRoadPack): String {
        val root = JSONObject()
        root.put("manifest", manifestToJson(pack.manifest))
        val operators = JSONArray()
        pack.operators.forEach { operators.put(operatorToJson(it)) }
        root.put("operators", operators)
        val roads = JSONArray()
        pack.roads.forEach { roads.put(roadToJson(it)) }
        root.put("roads", roads)
        return root.toString()
    }

    private fun parseManifest(obj: JSONObject): TollRoadPackManifest = TollRoadPackManifest(
        region = obj.getString("region").trim(),
        pack = obj.getString("pack").trim(),
        version = obj.getString("version").trim(),
        schemaVersion = obj.optInt("schemaVersion", 1),
        currency = obj.optString("currency", "AUD").ifBlank { "AUD" },
        amountsIncludeGst = obj.optBoolean("amountsIncludeGst", true),
        generatedAt = obj.optString("generatedAt").takeIf { it.isNotBlank() },
        coverage = obj.optString("coverage").takeIf { it.isNotBlank() },
        disclaimer = obj.optString("disclaimer").takeIf { it.isNotBlank() },
        sources = parseSources(obj.optJSONArray("sources")),
        notes = parseStringList(obj.optJSONArray("notes")),
        downloadUrl = obj.optString("downloadUrl").takeIf { it.isNotBlank() },
    )

    private fun parseOperators(array: JSONArray?): List<TollOperator> {
        if (array == null) return emptyList()
        val out = ArrayList<TollOperator>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            out += TollOperator(
                id = obj.getString("id").trim(),
                name = obj.getString("name").trim(),
                payment = obj.optString("payment", "electronic_only").ifBlank { "electronic_only" },
                accountUrl = obj.optString("accountUrl").takeIf { it.isNotBlank() },
                source = obj.optJSONObject("source")?.let { parseSource(it) },
                adminFees = parseAdminFees(obj.optJSONArray("adminFees")),
            )
        }
        return out
    }

    private fun parseAdminFees(array: JSONArray?): List<TollAdminFee> {
        if (array == null) return emptyList()
        val out = ArrayList<TollAdminFee>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val exceptions = ArrayList<TollAdminFeeException>()
            val exArr = obj.optJSONArray("exceptions")
            if (exArr != null) {
                for (j in 0 until exArr.length()) {
                    val ex = exArr.getJSONObject(j)
                    exceptions += TollAdminFeeException(
                        roadId = ex.getString("roadId").trim(),
                        unit = ex.getString("unit").trim(),
                        notes = ex.optString("notes").takeIf { it.isNotBlank() },
                    )
                }
            }
            out += TollAdminFee(
                type = obj.getString("type").trim(),
                amountAud = if (obj.has("amountAud") && !obj.isNull("amountAud")) {
                    obj.getDouble("amountAud")
                } else {
                    null
                },
                ratePercent = if (obj.has("ratePercent") && !obj.isNull("ratePercent")) {
                    obj.getDouble("ratePercent")
                } else {
                    null
                },
                currency = obj.optString("currency", "AUD").ifBlank { "AUD" },
                includesGst = obj.optBoolean("includesGst", true),
                unit = obj.getString("unit").trim(),
                appliesWhen = obj.getString("appliesWhen").trim(),
                exceptions = exceptions,
                source = parseSource(obj.getJSONObject("source")),
                notes = obj.optString("notes").takeIf { it.isNotBlank() },
            )
        }
        return out
    }

    private fun parseRoads(array: JSONArray?): List<TollRoad> {
        if (array == null) return emptyList()
        val out = ArrayList<TollRoad>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            out += TollRoad(
                id = obj.getString("id").trim(),
                name = obj.getString("name").trim(),
                state = obj.getString("state").trim(),
                operatorId = obj.getString("operatorId").trim(),
                concessionaire = obj.optString("concessionaire").takeIf { it.isNotBlank() },
                concessionWith = obj.optString("concessionWith").takeIf { it.isNotBlank() },
                tollingServices = obj.optString("tollingServices").takeIf { it.isNotBlank() },
                payment = obj.optString("payment", "electronic_only").ifBlank { "electronic_only" },
                refHints = parseStringList(obj.optJSONArray("refHints")),
                source = obj.optJSONObject("source")?.let { parseSource(it) },
                positions = parsePositions(obj.optJSONArray("positions")),
                tollPoints = parseTollPoints(obj.optJSONArray("tollPoints")),
            )
        }
        return out
    }

    private fun parsePositions(array: JSONArray?): List<TollPosition> {
        if (array == null) return emptyList()
        val out = ArrayList<TollPosition>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val osmObj = obj.optJSONObject("osm")
            out += TollPosition(
                id = obj.getString("id").trim(),
                name = obj.getString("name").trim(),
                latitude = obj.getDouble("lat"),
                longitude = obj.getDouble("lng"),
                role = obj.optString("role", "toll_point").ifBlank { "toll_point" },
                osm = osmObj?.let {
                    TollOsmRef(
                        type = it.getString("type").trim(),
                        id = it.getLong("id"),
                    )
                },
                source = obj.optJSONObject("source")?.let { parseSource(it) },
                notes = obj.optString("notes").takeIf { it.isNotBlank() },
                path = parsePath(obj.optJSONArray("path")),
            )
        }
        return out
    }

    private fun parsePath(array: JSONArray?): List<TollPathPoint> {
        if (array == null) return emptyList()
        val out = ArrayList<TollPathPoint>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            out += TollPathPoint(
                latitude = obj.getDouble("lat"),
                longitude = obj.getDouble("lng"),
            )
        }
        return out
    }

    private fun parseTollPoints(array: JSONArray?): List<TollPoint> {
        if (array == null) return emptyList()
        val out = ArrayList<TollPoint>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            out += TollPoint(
                id = obj.getString("id").trim(),
                name = obj.getString("name").trim(),
                positionId = obj.optString("positionId").takeIf { it.isNotBlank() },
                positionIds = parseStringList(obj.optJSONArray("positionIds")),
                fees = parseFees(obj.optJSONArray("fees")),
                notes = obj.optString("notes").takeIf { it.isNotBlank() },
            )
        }
        return out
    }

    private fun parseFees(array: JSONArray?): List<TollFee> {
        if (array == null) return emptyList()
        val out = ArrayList<TollFee>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            out += TollFee(
                type = obj.getString("type").trim(),
                vehicleClass = obj.optString("vehicleClass").takeIf { it.isNotBlank() },
                amountAud = if (obj.has("amountAud") && !obj.isNull("amountAud")) {
                    obj.getDouble("amountAud")
                } else {
                    null
                },
                ratePercent = if (obj.has("ratePercent") && !obj.isNull("ratePercent")) {
                    obj.getDouble("ratePercent")
                } else {
                    null
                },
                currency = obj.optString("currency", "AUD").ifBlank { "AUD" },
                includesGst = obj.optBoolean("includesGst", true),
                period = obj.optString("period", "all_day").ifBlank { "all_day" },
                unit = obj.optString("unit").takeIf { it.isNotBlank() },
                appliesWhen = obj.optString("appliesWhen").takeIf { it.isNotBlank() },
                effectiveFrom = obj.optString("effectiveFrom").takeIf { it.isNotBlank() },
                source = parseSource(obj.getJSONObject("source")),
                notes = obj.optString("notes").takeIf { it.isNotBlank() },
            )
        }
        return out
    }

    private fun parseSources(array: JSONArray?): List<TollSource> {
        if (array == null) return emptyList()
        val out = ArrayList<TollSource>(array.length())
        for (i in 0 until array.length()) {
            out += parseSource(array.getJSONObject(i))
        }
        return out
    }

    private fun parseSource(obj: JSONObject): TollSource = TollSource(
        name = obj.getString("name").trim(),
        url = obj.getString("url").trim(),
        retrievedAt = obj.getString("retrievedAt").trim(),
    )

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val out = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            val value = array.optString(i).trim()
            if (value.isNotEmpty()) out += value
        }
        return out
    }

    private fun manifestToJson(m: TollRoadPackManifest): JSONObject {
        val obj = JSONObject()
            .put("region", m.region)
            .put("pack", m.pack)
            .put("version", m.version)
            .put("schemaVersion", m.schemaVersion)
            .put("currency", m.currency)
            .put("amountsIncludeGst", m.amountsIncludeGst)
        m.generatedAt?.let { obj.put("generatedAt", it) }
        m.coverage?.let { obj.put("coverage", it) }
        m.disclaimer?.let { obj.put("disclaimer", it) }
        m.downloadUrl?.let { obj.put("downloadUrl", it) }
        if (m.sources.isNotEmpty()) {
            val arr = JSONArray()
            m.sources.forEach { arr.put(sourceToJson(it)) }
            obj.put("sources", arr)
        }
        if (m.notes.isNotEmpty()) {
            val arr = JSONArray()
            m.notes.forEach { arr.put(it) }
            obj.put("notes", arr)
        }
        return obj
    }

    private fun operatorToJson(op: TollOperator): JSONObject {
        val obj = JSONObject()
            .put("id", op.id)
            .put("name", op.name)
            .put("payment", op.payment)
        op.accountUrl?.let { obj.put("accountUrl", it) }
        op.source?.let { obj.put("source", sourceToJson(it)) }
        if (op.adminFees.isNotEmpty()) {
            val arr = JSONArray()
            op.adminFees.forEach { fee ->
                val f = JSONObject()
                    .put("type", fee.type)
                    .put("currency", fee.currency)
                    .put("includesGst", fee.includesGst)
                    .put("unit", fee.unit)
                    .put("appliesWhen", fee.appliesWhen)
                    .put("source", sourceToJson(fee.source))
                fee.amountAud?.let { f.put("amountAud", it) }
                fee.ratePercent?.let { f.put("ratePercent", it) }
                fee.notes?.let { f.put("notes", it) }
                if (fee.exceptions.isNotEmpty()) {
                    val exArr = JSONArray()
                    fee.exceptions.forEach { ex ->
                        val e = JSONObject()
                            .put("roadId", ex.roadId)
                            .put("unit", ex.unit)
                        ex.notes?.let { e.put("notes", it) }
                        exArr.put(e)
                    }
                    f.put("exceptions", exArr)
                }
                arr.put(f)
            }
            obj.put("adminFees", arr)
        }
        return obj
    }

    private fun roadToJson(road: TollRoad): JSONObject {
        val obj = JSONObject()
            .put("id", road.id)
            .put("name", road.name)
            .put("state", road.state)
            .put("operatorId", road.operatorId)
            .put("payment", road.payment)
        road.concessionaire?.let { obj.put("concessionaire", it) }
        road.concessionWith?.let { obj.put("concessionWith", it) }
        road.tollingServices?.let { obj.put("tollingServices", it) }
        road.source?.let { obj.put("source", sourceToJson(it)) }
        if (road.refHints.isNotEmpty()) {
            val arr = JSONArray()
            road.refHints.forEach { arr.put(it) }
            obj.put("refHints", arr)
        }
        if (road.positions.isNotEmpty()) {
            val arr = JSONArray()
            road.positions.forEach { p ->
                val po = JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("lat", p.latitude)
                    .put("lng", p.longitude)
                    .put("role", p.role)
                p.osm?.let {
                    po.put(
                        "osm",
                        JSONObject().put("type", it.type).put("id", it.id),
                    )
                }
                p.source?.let { po.put("source", sourceToJson(it)) }
                p.notes?.let { po.put("notes", it) }
                if (p.path.isNotEmpty()) {
                    val path = JSONArray()
                    p.path.forEach { point ->
                        path.put(
                            JSONObject()
                                .put("lat", point.latitude)
                                .put("lng", point.longitude),
                        )
                    }
                    po.put("path", path)
                }
                arr.put(po)
            }
            obj.put("positions", arr)
        }
        if (road.tollPoints.isNotEmpty()) {
            val arr = JSONArray()
            road.tollPoints.forEach { tp ->
                val tpo = JSONObject()
                    .put("id", tp.id)
                    .put("name", tp.name)
                tp.positionId?.let { tpo.put("positionId", it) }
                if (tp.positionIds.isNotEmpty()) {
                    val ids = JSONArray()
                    tp.positionIds.forEach { ids.put(it) }
                    tpo.put("positionIds", ids)
                }
                tp.notes?.let { tpo.put("notes", it) }
                if (tp.fees.isNotEmpty()) {
                    val fees = JSONArray()
                    tp.fees.forEach { fee ->
                        val f = JSONObject()
                            .put("type", fee.type)
                            .put("currency", fee.currency)
                            .put("includesGst", fee.includesGst)
                            .put("period", fee.period)
                            .put("source", sourceToJson(fee.source))
                        fee.vehicleClass?.let { f.put("vehicleClass", it) }
                        fee.amountAud?.let { f.put("amountAud", it) }
                        fee.ratePercent?.let { f.put("ratePercent", it) }
                        fee.unit?.let { f.put("unit", it) }
                        fee.appliesWhen?.let { f.put("appliesWhen", it) }
                        fee.effectiveFrom?.let { f.put("effectiveFrom", it) }
                        fee.notes?.let { f.put("notes", it) }
                        fees.put(f)
                    }
                    tpo.put("fees", fees)
                }
                arr.put(tpo)
            }
            obj.put("tollPoints", arr)
        }
        return obj
    }

    private fun sourceToJson(source: TollSource): JSONObject = JSONObject()
        .put("name", source.name)
        .put("url", source.url)
        .put("retrievedAt", source.retrievedAt)
}
