package com.northfield.pielab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.pielab.R
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.domain.FlourBlendSolver
import com.northfield.pielab.domain.FlourItem
import com.northfield.pielab.domain.YeastType
import com.northfield.pielab.ui.PieLabUiState
import com.northfield.pielab.ui.components.YeastCurveCanvas
import com.northfield.pielab.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@Composable
fun FlourCurveScreen(
    uiState: PieLabUiState,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
    onStartFermentTimer: () -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FlourBlenderCard(uiState = uiState, onUpdateSpec = onUpdateSpec)
        YeastCurveCard(
            uiState = uiState,
            onUpdateSpec = onUpdateSpec,
            onStartFermentTimer = onStartFermentTimer,
        )
        BakeScheduleCard(uiState = uiState)
        StyleMatrixCard(
            isPro = uiState.billing.tier == AppTier.PRO,
            onOpenPaywall = onOpenPaywall,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun FlourBlenderCard(
    uiState: PieLabUiState,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
) {
    val spec = uiState.spec
    val blend = uiState.calculation.blendResult
    val flours = uiState.availableFlours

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
            Text(
                text = stringResource(R.string.flour_blender_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlourSelectorButton(
                    label = stringResource(R.string.flour_a_label),
                    selected = blend.flourA,
                    flours = flours,
                    tag = "btn_select_flour_a",
                    onSelect = { onUpdateSpec(spec.copy(flourAId = it.id)) },
                    modifier = Modifier.weight(1f),
                )
                FlourSelectorButton(
                    label = stringResource(R.string.flour_b_label),
                    selected = blend.flourB,
                    flours = flours,
                    tag = "btn_select_flour_b",
                    onSelect = { onUpdateSpec(spec.copy(flourBId = it.id)) },
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = stringResource(R.string.flour_target_w_fmt, spec.targetW),
                style = MaterialTheme.typography.titleMedium.merge(TabularMetricStyle),
                modifier = Modifier.testTag("txt_target_w"),
            )
            Slider(
                value = spec.targetW.toFloat(),
                onValueChange = { onUpdateSpec(spec.copy(targetW = it.roundToInt())) },
                valueRange = 200f..380f,
                modifier = Modifier.testTag("slider_target_w"),
            )

            Text(
                text =
                    stringResource(
                        R.string.flour_blend_result_fmt,
                        (blend.ratioA * 100).roundToInt(),
                        blend.flourA.name,
                        blend.flourAGrams,
                        (blend.ratioB * 100).roundToInt(),
                        blend.flourB.name,
                        blend.flourBGrams,
                    ),
                style = MaterialTheme.typography.bodyLarge.merge(TabularMetricStyle),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("txt_flour_blend_result"),
            )
            Text(
                text =
                    stringResource(
                        R.string.flour_achieved_metrics_fmt,
                        blend.achievedW,
                        blend.blendedProteinPct,
                        blend.recommendedMaxHydrationPct,
                    ),
                style = MaterialTheme.typography.bodyMedium.merge(TabularMetricStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!blend.isTargetReachable) {
                Text(
                    text = stringResource(R.string.flour_clamped_warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun FlourSelectorButton(
    label: String,
    selected: FlourItem,
    flours: List<FlourItem>,
    tag: String,
    onSelect: (FlourItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(tag),
        ) {
            Text(
                text = "$label: ${selected.name} (W${selected.wStrength})",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            for (flour in flours) {
                DropdownMenuItem(
                    text = { Text("${flour.name} (W${flour.wStrength})") },
                    onClick = {
                        expanded = false
                        onSelect(flour)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YeastCurveCard(
    uiState: PieLabUiState,
    onUpdateSpec: (DoughFormulaSpec) -> Unit,
    onStartFermentTimer: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.yeast_curve_title),
                style = MaterialTheme.typography.titleLarge,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (yt in YeastType.entries) {
                    val labelRes =
                        when (yt) {
                            YeastType.IDY -> R.string.yeast_idy
                            YeastType.ADY -> R.string.yeast_ady
                            YeastType.FRESH -> R.string.yeast_fresh
                            YeastType.BIGA -> R.string.yeast_biga
                            YeastType.POOLISH -> R.string.yeast_poolish
                        }
                    FilterChip(
                        selected = spec.yeastType == yt,
                        onClick = { onUpdateSpec(spec.copy(yeastType = yt)) },
                        label = { Text(stringResource(labelRes)) },
                        modifier =
                            Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_yeast_${yt.name.lowercase()}"),
                    )
                }
            }

            YeastCurveCanvas(
                curvePoints = calc.fermentCurve,
                selectedColdHours = spec.coldHours,
                onSelectColdHours = { onUpdateSpec(spec.copy(coldHours = it)) },
                accessibilityLabel = stringResource(R.string.yeast_curve_title),
            )

            Text(
                text = stringResource(R.string.yeast_dose_result_fmt, calc.yeastGrams, calc.yeastPct),
                style = MaterialTheme.typography.titleMedium.merge(TabularMetricStyle),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("txt_yeast_dose"),
            )

            Text(
                text = stringResource(R.string.yeast_cold_hours_fmt, spec.coldHours),
                style = MaterialTheme.typography.bodyMedium.merge(TabularMetricStyle),
            )
            Slider(
                value = spec.coldHours.toFloat(),
                onValueChange = { onUpdateSpec(spec.copy(coldHours = it.roundToInt())) },
                valueRange = 0f..96f,
                modifier = Modifier.testTag("slider_cold_hours"),
            )

            Text(
                text = stringResource(R.string.yeast_room_hours_fmt, spec.roomHours),
                style = MaterialTheme.typography.bodyMedium.merge(TabularMetricStyle),
            )
            Slider(
                value = spec.roomHours.toFloat(),
                onValueChange = { onUpdateSpec(spec.copy(roomHours = it.roundToInt())) },
                valueRange = 1f..24f,
                modifier = Modifier.testTag("slider_room_hours"),
            )

            Text(
                text = stringResource(R.string.yeast_room_temp_fmt, spec.roomTempC),
                style = MaterialTheme.typography.bodyMedium.merge(TabularMetricStyle),
            )
            Slider(
                value = spec.roomTempC.toFloat(),
                onValueChange = { onUpdateSpec(spec.copy(roomTempC = it.toDouble())) },
                valueRange = 16f..30f,
                modifier = Modifier.testTag("slider_room_temp"),
            )

            Button(
                onClick = onStartFermentTimer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_start_ferment_timer"),
            ) {
                Text(stringResource(R.string.yeast_start_timer))
            }
        }
    }
}

@Composable
private fun BakeScheduleCard(uiState: PieLabUiState) {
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
                text = stringResource(R.string.yeast_schedule_title),
                style = MaterialTheme.typography.titleLarge,
            )
            for (step in uiState.calculation.scheduleSteps) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "+${step.offsetHours.roundToInt()}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = step.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun StyleMatrixCard(
    isPro: Boolean,
    onOpenPaywall: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.matrix_pro_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (!isPro) {
                Text(
                    text = stringResource(R.string.matrix_pro_locked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenPaywall,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.pro_badge_upgrade))
                }
            } else {
                for (row in FlourBlendSolver.styleComparisonMatrix()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = row.style.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                        )
                        Text(
                            text =
                                "W${row.wRange.first}-${row.wRange.last} · " +
                                    "${row.hydrationRange.start.roundToInt()}-" +
                                    "${row.hydrationRange.endInclusive.roundToInt()}% · " +
                                    "${row.typicalColdHours}h",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}
