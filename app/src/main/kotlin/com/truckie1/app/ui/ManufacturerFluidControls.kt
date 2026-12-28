package com.truckie1.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.profiles.FluidSource
import com.truckie1.app.profiles.ManufacturerFluidDataset
import com.truckie1.app.profiles.ManufacturerFluidEntry

@Composable
internal fun ManufacturerFluidControls(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
) {
    val context = LocalContext.current
    val dataset = remember(context) { ManufacturerFluidDataset.load(context) }
    val candidates = ManufacturerFluidAutofill.candidates(state, dataset)
    TruckieBody(text = stringResource(R.string.manufacturer_fluid_help))
    if (candidates.isEmpty()) {
        if (state.make.isNotBlank() && state.model.isNotBlank()) {
            TruckieBody(text = stringResource(R.string.manufacturer_fluid_none))
        }
        return
    }
    val selected = candidates.firstOrNull { it.id == state.manufacturerFluids.variantId }
    if (candidates.distinctBy { it.fluids }.size > 1) {
        VariantMenu(candidates, selected) { id ->
            onChange(state.copy(manufacturerFluids = state.manufacturerFluids.copy(variantId = id)))
        }
    }
    val sources = (selected?.let { listOf(it) } ?: candidates).map { it.source }.distinct()
    sources.forEach { FluidSourceLink(it) }
}

@Composable
private fun VariantMenu(
    candidates: List<ManufacturerFluidEntry>,
    selected: ManufacturerFluidEntry?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TruckieTextButton(
            text = selected?.let { stringResource(R.string.manufacturer_fluid_variant, it.variant) }
                ?: stringResource(R.string.manufacturer_fluid_choose_variant),
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.manufacturer_fluid_all_variants)) },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            candidates.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.variant) },
                    onClick = {
                        expanded = false
                        onSelect(entry.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun FluidSourceLink(source: FluidSource) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    TruckieTextButton(
        text = stringResource(R.string.manufacturer_fluid_source, source.title, source.pages),
        onClick = {
            try {
                uriHandler.openUri(source.url)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, R.string.manufacturer_fluid_source_unavailable, Toast.LENGTH_SHORT).show()
            }
        },
    )
    TruckieBody(text = source.appliesTo)
}

@Composable
internal fun rememberManufacturerFluidChange(
    state: VehicleEditFormState,
    onChange: (VehicleEditFormState) -> Unit,
): (VehicleEditFormState) -> Unit {
    val context = LocalContext.current
    val enabled = ManufacturerFluidAutofill.enabled(state)
    val dataset = remember(context, enabled) {
        if (enabled) ManufacturerFluidDataset.load(context) else null
    }
    return { next ->
        onChange(if (dataset != null) ManufacturerFluidAutofill.update(state, next, dataset) else next)
    }
}
