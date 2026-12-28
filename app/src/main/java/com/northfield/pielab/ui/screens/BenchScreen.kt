@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.northfield.pielab.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.pielab.R
import com.northfield.pielab.domain.CrustProfile
import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.domain.ExportEngine
import com.northfield.pielab.domain.PanShape
import com.northfield.pielab.domain.PizzaStyle
import com.northfield.pielab.ui.PieLabUiState
import com.northfield.pielab.ui.components.PanGeometryCanvas
import com.northfield.pielab.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BenchScreen(
    uiState: PieLabUiState,
    onSelectStyle: (PizzaStyle) -> Unit,
    onPanShapeChange: (PanShape) -> Unit,
    onGeometryDrag: (Double, Double) -> Unit,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
    onSaveFormula: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val spec = uiState.spec
    val calc = uiState.calculation
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StyleSwitcherRow(selected = spec.style, onSelect = onSelectStyle)

        BenchActionsBar(
            onSaveClick = { showSaveDialog = true },
            onShareClick = {
                val text = ExportEngine.formatShareSummary(spec, calc)
                val intent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, null))
                }
            },
            onExportCsv = onExportCsv,
            onExportPdf = onExportPdf,
        )

        PanGeometrySection(
            uiState = uiState,
            onPanShapeChange = onPanShapeChange,
            onGeometryDrag = onGeometryDrag,
            onUpdateSpec = onUpdateSpec,
        )

        BakersLedgerCard(
            uiState = uiState,
            onUpdateSpec = onUpdateSpec,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showSaveDialog) {
        SaveFormulaDialog(
            initialName = spec.name,
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                showSaveDialog = false
                onSaveFormula(name)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenchActionsBar(
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSaveClick,
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_save_formula"),
        ) {
            Text(stringResource(R.string.bench_action_save))
        }
        OutlinedButton(
            onClick = onShareClick,
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_share_text"),
        ) {
            Text(stringResource(R.string.bench_action_share))
        }
        OutlinedButton(
            onClick = onExportCsv,
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_export_csv"),
        ) {
            Text(stringResource(R.string.bench_action_csv))
        }
        OutlinedButton(
            onClick = onExportPdf,
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_export_pdf"),
        ) {
            Text(stringResource(R.string.bench_action_pdf))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleSwitcherRow(
    selected: PizzaStyle,
    onSelect: (PizzaStyle) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (style in PizzaStyle.entries) {
            val labelRes =
                when (style) {
                    PizzaStyle.NEAPOLITAN -> R.string.style_neapolitan
                    PizzaStyle.NEW_YORK -> R.string.style_ny
                    PizzaStyle.DETROIT -> R.string.style_detroit
                    PizzaStyle.ROMAN -> R.string.style_roman
                }
            FilterChip(
                selected = selected == style,
                onClick = { onSelect(style) },
                label = { Text(stringResource(labelRes)) },
                modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chip_style_${style.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun PanGeometrySection(
    uiState: PieLabUiState,
    onPanShapeChange: (PanShape) -> Unit,
    onGeometryDrag: (Double, Double) -> Unit,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
) {
    val spec = uiState.spec
    val calc = uiState.calculation
    val imperial = uiState.prefs.useImperialUnits

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.bench_pan_geometry_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                )
                Text(
                    text = stringResource(R.string.bench_ball_weight_fmt, calc.ballWeightGrams),
                    style = MaterialTheme.typography.titleMedium.merge(TabularMetricStyle),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("txt_ball_weight"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = spec.panShape == PanShape.ROUND,
                    onClick = { onPanShapeChange(PanShape.ROUND) },
                    label = { Text(stringResource(R.string.bench_pan_round)) },
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_pan_round"),
                )
                FilterChip(
                    selected = spec.panShape == PanShape.RECTANGULAR,
                    onClick = { onPanShapeChange(PanShape.RECTANGULAR) },
                    label = { Text(stringResource(R.string.bench_pan_rect)) },
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_pan_rect"),
                )
            }

            PanGeometryCanvas(
                panShape = spec.panShape,
                diameterCm = spec.diameterCm,
                lengthCm = spec.lengthCm,
                widthCm = spec.widthCm,
                thicknessFactor = spec.thicknessFactor,
                ballWeightGrams = calc.ballWeightGrams,
                onGeometryDrag = onGeometryDrag,
                accessibilityLabel = stringResource(R.string.bench_drag_hint),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                        stringResource(
                            R.string.bench_crust_profile_label,
                        ) + ": " + stringResource(profileStringRes(calc.crustProfile)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                )
                Text(
                    text = stringResource(R.string.bench_total_batch_fmt, calc.totalDoughWeightGrams),
                    style = MaterialTheme.typography.labelLarge.merge(TabularMetricStyle),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("txt_total_batch_weight"),
                )
            }

            if (spec.panShape == PanShape.ROUND) {
                val displayDim =
                    if (imperial) {
                        "${((spec.diameterCm / 2.54) * 10).roundToInt() / 10.0} in"
                    } else {
                        "${spec.diameterCm.roundToInt()} cm"
                    }
                LabeledSlider(
                    label = "${stringResource(R.string.bench_diameter_label)}: $displayDim",
                    value = spec.diameterCm.toFloat(),
                    range = 15f..55f,
                    tag = "slider_pan_diameter",
                    onValueChange = { onUpdateSpec(spec.copy(diameterCm = it.toDouble())) },
                )
            } else {
                val lText = "${spec.lengthCm.roundToInt()} cm"
                val wText = "${spec.widthCm.roundToInt()} cm"
                LabeledSlider(
                    label = "${stringResource(R.string.bench_length_label)}: $lText",
                    value = spec.lengthCm.toFloat(),
                    range = 15f..60f,
                    tag = "slider_pan_length",
                    onValueChange = { onUpdateSpec(spec.copy(lengthCm = it.toDouble())) },
                )
                LabeledSlider(
                    label = "${stringResource(R.string.bench_width_label)}: $wText",
                    value = spec.widthCm.toFloat(),
                    range = 15f..50f,
                    tag = "slider_pan_width",
                    onValueChange = { onUpdateSpec(spec.copy(widthCm = it.toDouble())) },
                )
            }

            LabeledSlider(
                label =
                    "${stringResource(R.string.bench_thickness_label)}: " +
                        "${(spec.thicknessFactor * 100).roundToInt() / 100.0}",
                value = spec.thicknessFactor.toFloat(),
                range = 0.32f..0.90f,
                tag = "slider_thickness_factor",
                onValueChange = { onUpdateSpec(spec.copy(thicknessFactor = it.toDouble())) },
            )

            BallCountStepper(
                ballCount = spec.ballCount,
                onDecrement = { onUpdateSpec(spec.copy(ballCount = (spec.ballCount - 1).coerceAtLeast(1))) },
                onIncrement = { onUpdateSpec(spec.copy(ballCount = (spec.ballCount + 1).coerceAtMost(24))) },
            )
        }
    }
}

@Composable
private fun BallCountStepper(
    ballCount: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.bench_balls_label),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.testTag("btn_balls_dec"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.cd_decrement))
            }
            Text(
                text = "$ballCount",
                style = MaterialTheme.typography.titleMedium.merge(TabularMetricStyle),
                modifier =
                    Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("txt_ball_count"),
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.testTag("btn_balls_inc"),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_increment))
            }
        }
    }
}

@Composable
private fun BakersLedgerCard(
    uiState: PieLabUiState,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
) {
    val spec = uiState.spec
    val calc = uiState.calculation

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.bench_bakers_ledger_title),
                style = MaterialTheme.typography.titleLarge,
            )

            LabeledSlider(
                label = "${stringResource(R.string.bench_hydration_label)}: ${spec.hydrationPct.roundToInt()}%",
                value = spec.hydrationPct.toFloat(),
                range = 52f..88f,
                tag = "slider_hydration",
                onValueChange = { onUpdateSpec(spec.copy(hydrationPct = it.toDouble())) },
            )
            LabeledSlider(
                label = "${stringResource(R.string.bench_salt_label)}: ${(spec.saltPct * 10).roundToInt() / 10.0}%",
                value = spec.saltPct.toFloat(),
                range = 1.5f..3.6f,
                tag = "slider_salt",
                onValueChange = { onUpdateSpec(spec.copy(saltPct = it.toDouble())) },
            )
            LabeledSlider(
                label = "${stringResource(R.string.bench_oil_label)}: ${(spec.oilPct * 10).roundToInt() / 10.0}%",
                value = spec.oilPct.toFloat(),
                range = 0f..6.0f,
                tag = "slider_oil",
                onValueChange = { onUpdateSpec(spec.copy(oilPct = it.toDouble())) },
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LedgerRow(stringResource(R.string.bench_ingredient_flour), "${calc.totalFlourGrams} g")
            LedgerRow(stringResource(R.string.bench_ingredient_water), "${calc.waterGrams} g")
            LedgerRow(stringResource(R.string.bench_ingredient_salt), "${calc.saltGrams} g")
            if (calc.oilGrams > 0.0) {
                LedgerRow(stringResource(R.string.bench_ingredient_oil), "${calc.oilGrams} g")
            }
            if (calc.sugarGrams > 0.0) {
                LedgerRow(stringResource(R.string.bench_ingredient_sugar), "${calc.sugarGrams} g")
            }
            LedgerRow(
                label = "${stringResource(R.string.bench_ingredient_yeast)} (${spec.yeastType.name})",
                value = "${calc.yeastGrams} g",
            )
            if (calc.prefermentFlourGrams > 0) {
                Text(
                    text =
                        stringResource(
                            R.string.bench_preferment_split_fmt,
                            spec.yeastType.name,
                            calc.prefermentFlourGrams,
                            calc.prefermentWaterGrams,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun LedgerRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.merge(TabularMetricStyle),
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.merge(TabularMetricStyle),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag(tag),
        )
    }
}

@Composable
private fun SaveFormulaDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.bench_action_save)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.dialog_formula_name_label)) },
                singleLine = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { testTagsAsResourceId = true }
                        .testTag("input_formula_name"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(name) },
                modifier =
                    Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("btn_confirm_save_formula"),
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

private fun profileStringRes(profile: CrustProfile): Int =
    when (profile) {
        CrustProfile.ULTRA_THIN -> R.string.profile_ultra_thin
        CrustProfile.NEAPOLITAN_CORNICIONE -> R.string.profile_neapolitan
        CrustProfile.NY_FOLD -> R.string.profile_ny_fold
        CrustProfile.ROMAN_TEGLIA -> R.string.profile_teglia
        CrustProfile.DETROIT_PAN -> R.string.profile_detroit_pan
    }
