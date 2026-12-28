package com.truckie1.app.profiles

import android.content.Context
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.Locale

data class FluidSource(
    val title: String,
    val url: String,
    val pages: String,
    val appliesTo: String,
)

/** One Australian vehicle variant transcribed from an official manufacturer document. */
data class ManufacturerFluidEntry(
    val id: String,
    val make: String,
    val model: String,
    val variant: String,
    val years: Set<Int>,
    val source: FluidSource,
    val fluids: Map<String, String>,
    val matching: FluidMatching,
)

data class FluidMatching(
    val aliases: List<String>,
    val variantAliases: List<String> = emptyList(),
    val wheelbasesM: List<Double> = emptyList(),
)

data class FluidLookupQuery(
    val make: String,
    val model: String,
    val year: String = "",
    val wheelbaseM: String = "",
)

/** Offline manufacturer fluid reference data. Gherkin: features/manufacturer_fluid_data.feature */
class ManufacturerFluidDataset(val entries: List<ManufacturerFluidEntry>) {
    fun candidates(query: FluidLookupQuery): List<ManufacturerFluidEntry> {
        val make = normalize(query.make)
        val model = normalize(query.model).removePrefix("$make ")
        if (make.isEmpty() || model.isEmpty()) return emptyList()
        val matches = entries.mapNotNull { entry ->
            val suffix = modelSuffix(model, entry.matching.aliases)
            if (normalize(entry.make) == make && suffix != null && yearMatches(query.year, entry)) {
                entry to suffix
            } else {
                null
            }
        }
        val byVariant = narrowByVariantName(matches)
        val wheelbase = query.wheelbaseM.trim().toDoubleOrNull()
        val byWheelbase = byVariant.filter { wheelbase != null && wheelbase in it.matching.wheelbasesM }
        return byWheelbase.ifEmpty { byVariant }
    }

    /** Only values that every candidate publishes and agrees on are returned. */
    fun values(query: FluidLookupQuery, variantId: String? = null): Map<String, String> {
        val candidates = candidates(query)
        val selected = candidates.filter { it.id == variantId }.ifEmpty { candidates }
        if (selected.isEmpty()) return emptyMap()
        return selected.first().fluids.filter { (key, value) ->
            selected.all { it.fluids[key] == value }
        }
    }

    private fun yearMatches(
        year: String,
        entry: ManufacturerFluidEntry,
    ): Boolean {
        val entered = year.trim()
        return entered.isEmpty() || entered.toIntOrNull() in entry.years
    }

    private fun modelSuffix(model: String, aliases: List<String>): String? {
        val alias = aliases.map(::normalize)
            .sortedByDescending { it.length }
            .firstOrNull { model == it || model.startsWith("$it ") }
        return alias?.let { model.removePrefix(it).trim() }
    }

    private fun narrowByVariantName(
        matches: List<Pair<ManufacturerFluidEntry, String>>,
    ): List<ManufacturerFluidEntry> {
        val scores = matches.map { (entry, suffix) ->
            val score = entry.matching.variantAliases.map(::normalize)
                .filter { suffix == it || suffix.startsWith("$it ") }
                .maxOfOrNull { it.length } ?: 0
            entry to score
        }
        val best = scores.maxOfOrNull { it.second } ?: 0
        return scores.filter { it.second == best }.map { it.first }
    }

    companion object {
        const val ASSET_PATH = "manufacturer_fluids.json"
        const val DEFAULT_ENABLED = true

        @Volatile
        private var cached: ManufacturerFluidDataset? = null

        fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.MANUFACTURER_FLUID_DATA)

        fun seedDefault(flags: LocalFeatureFlags) {
            flags.seedIfAbsent(FlagKeys.MANUFACTURER_FLUID_DATA, DEFAULT_ENABLED)
        }

        fun load(context: Context): ManufacturerFluidDataset = cached ?: synchronized(this) {
            cached ?: parse(
                context.applicationContext.assets.open(ASSET_PATH).bufferedReader().use { it.readText() },
            ).also { cached = it }
        }

        fun parse(json: String): ManufacturerFluidDataset {
            val root = JSONObject(json)
            val sourcesJson = root.getJSONObject("sources")
            val sources = sourcesJson.keys().asSequence().associateWith { key ->
                val source = sourcesJson.getJSONObject(key)
                FluidSource(
                    title = source.getString("title"),
                    url = source.getString("url"),
                    pages = source.getString("pages"),
                    appliesTo = source.getString("appliesTo"),
                )
            }
            val vehicles = root.getJSONArray("vehicles")
            return ManufacturerFluidDataset(
                (0 until vehicles.length()).map { index ->
                    val row = vehicles.getJSONObject(index)
                    val fluids = row.getJSONObject("fluids")
                    ManufacturerFluidEntry(
                        id = row.getString("id"),
                        make = row.getString("make"),
                        model = row.getString("model"),
                        variant = row.getString("variant"),
                        years = row.getJSONArray("years").strings().map { it.toInt() }.toSet(),
                        source = sources.getValue(row.getString("source")),
                        fluids = fluids.keys().asSequence().associateWith { key ->
                            val value = fluids.get(key)
                            if (value is Number) {
                                BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
                            } else {
                                value.toString()
                            }
                        },
                        matching = FluidMatching(
                            aliases = row.getJSONArray("aliases").strings(),
                            variantAliases = row.optJSONArray("variantAliases")?.strings().orEmpty(),
                            wheelbasesM = row.optJSONArray("wheelbasesM")?.strings()?.map { it.toDouble() }.orEmpty(),
                        ),
                    )
                },
            )
        }

        private fun JSONArray.strings(): List<String> = (0 until length()).map { get(it).toString() }

        private fun normalize(value: String): String = value.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
    }
}
