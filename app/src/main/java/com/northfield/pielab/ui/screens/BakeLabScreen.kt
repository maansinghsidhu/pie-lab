@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.northfield.pielab.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.northfield.pielab.data.ai.CrustDiagnosisResult
import com.northfield.pielab.data.local.BakeLogEntity
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.ui.PieLabUiState
import com.northfield.pielab.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@Composable
fun BakeLabScreen(
    uiState: PieLabUiState,
    onSelectPhoto: (Uri?) -> Unit,
    onRunDiagnostic: (Bitmap?, String) -> Unit,
    onApplyDiagnosis: () -> Unit,
    onLogBake: (Int, Int, Int, String) -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var symptoms by remember { mutableStateOf("") }
    var showLogDialog by remember { mutableStateOf(false) }

    val picker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            onSelectPhoto(uri)
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AiCrustCoachCard(
            uiState = uiState,
            symptoms = symptoms,
            onSymptomsChange = { symptoms = it },
            onPickPhoto = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onAnalyze = {
                val bmp =
                    uiState.selectedCrustPhotoUri?.let { uri ->
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }.getOrNull()
                    }
                onRunDiagnostic(bmp, symptoms)
            },
            onApplyDiagnosis = onApplyDiagnosis,
            onOpenPaywall = onOpenPaywall,
        )

        BakeAnalyticsCard(
            isPro = uiState.billing.tier == AppTier.PRO,
            logs = uiState.bakeLogs,
        )

        BakeLogSection(
            logs = uiState.bakeLogs,
            onOpenLogDialog = { showLogDialog = true },
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showLogDialog) {
        LogBakeDialog(
            onDismiss = { showLogDialog = false },
            onSave = { tempC, crumb, leopard, notes ->
                showLogDialog = false
                onLogBake(tempC, crumb, leopard, notes)
            },
        )
    }
}

@Composable
private fun AiCrustCoachCard(
    uiState: PieLabUiState,
    symptoms: String,
    onSymptomsChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onAnalyze: () -> Unit,
    onApplyDiagnosis: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val isPro = uiState.billing.tier == AppTier.PRO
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
                text = stringResource(R.string.ai_coach_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.ai_coach_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = symptoms,
                onValueChange = onSymptomsChange,
                label = { Text(stringResource(R.string.ai_symptoms_hint)) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("input_ai_symptoms"),
            )

            if (uiState.selectedCrustPhotoUri != null) {
                Text(
                    text = stringResource(R.string.ai_photo_selected),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_pick_crust_photo"),
                ) {
                    Text(stringResource(R.string.ai_pick_photo))
                }
                Button(
                    onClick = if (isPro) onAnalyze else onOpenPaywall,
                    enabled = !uiState.isAnalyzingCrust,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_run_ai_diagnostic"),
                ) {
                    if (uiState.isAnalyzingCrust) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.ai_run_diagnostic))
                    }
                }
            }

            if (!isPro) {
                Text(
                    text = stringResource(R.string.ai_pro_locked),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            uiState.latestDiagnosis?.let { diag ->
                DiagnosisResultBox(diagnosis = diag, onApply = onApplyDiagnosis)
            }
        }
    }
}

@Composable
private fun DiagnosisResultBox(
    diagnosis: CrustDiagnosisResult,
    onApply: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("box_ai_diagnosis"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text =
                if (diagnosis.isLiveGemini) {
                    stringResource(R.string.ai_source_live)
                } else {
                    stringResource(R.string.ai_source_preview)
                },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = "${stringResource(R.string.ai_ferment_state_label)}: ${diagnosis.fermentationState}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "${stringResource(R.string.ai_heat_balance_label)}: ${diagnosis.heatBalance}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = diagnosis.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onApply,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_apply_ai_adjustments"),
        ) {
            Text(stringResource(R.string.ai_apply_adjustments))
        }
    }
}

@Composable
private fun BakeAnalyticsCard(
    isPro: Boolean,
    logs: List<BakeLogEntity>,
) {
    if (!isPro) return
    val avgHydration = if (logs.isEmpty()) 0.0 else logs.map { it.hydrationPct }.average()
    val avgScore =
        if (logs.isEmpty()) {
            0.0
        } else {
            logs.map { (it.crumbScore + it.leopardingScore) / 2.0 }.average()
        }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.bake_analytics_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.bake_analytics_fmt, logs.size, avgHydration, avgScore),
                style = MaterialTheme.typography.bodyLarge.merge(TabularMetricStyle),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("txt_bake_analytics"),
            )
        }
    }
}

@Composable
private fun BakeLogSection(
    logs: List<BakeLogEntity>,
    onOpenLogDialog: () -> Unit,
) {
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
                    text = stringResource(R.string.bake_log_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Button(
                    onClick = onOpenLogDialog,
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_add_bake_log"),
                ) {
                    Text(stringResource(R.string.bake_log_add))
                }
            }

            if (logs.isEmpty()) {
                Text(
                    text = stringResource(R.string.bake_log_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (log in logs) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${log.formulaName} (${log.styleName}) · ${log.ovenTempC}°C",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                "Hydr ${log.hydrationPct.roundToInt()}% · W${log.targetW} · " +
                                    "Crumb ${log.crumbScore}/5 · Leopard ${log.leopardingScore}/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        if (log.notes.isNotBlank()) {
                            Text(text = log.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun LogBakeDialog(
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, String) -> Unit,
) {
    var ovenTemp by remember { mutableStateOf("430") }
    var crumb by remember { mutableFloatStateOf(4f) }
    var leopard by remember { mutableFloatStateOf(4f) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.bake_log_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ovenTemp,
                    onValueChange = { ovenTemp = it },
                    label = { Text(stringResource(R.string.dialog_bake_oven_temp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Crumb: ${crumb.roundToInt()}/5")
                Slider(value = crumb, onValueChange = { crumb = it }, valueRange = 1f..5f)
                Text("Leoparding: ${leopard.roundToInt()}/5")
                Slider(value = leopard, onValueChange = { leopard = it }, valueRange = 1f..5f)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.dialog_bake_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ovenTemp.toIntOrNull() ?: 430,
                        crumb.roundToInt(),
                        leopard.roundToInt(),
                        notes,
                    )
                },
                modifier = Modifier.testTag("btn_confirm_bake_log"),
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
