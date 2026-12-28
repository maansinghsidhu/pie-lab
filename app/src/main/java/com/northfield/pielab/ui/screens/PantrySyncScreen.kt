@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.northfield.pielab.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.northfield.pielab.BuildConfig
import com.northfield.pielab.R
import com.northfield.pielab.data.local.DoughFormulaEntity
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.ui.PieLabUiState
import kotlin.math.roundToInt

@Composable
fun PantrySyncScreen(
    uiState: PieLabUiState,
    onLoadFormula: (DoughFormulaSpec) -> Unit,
    onDeleteFormula: (String) -> Unit,
    onAddCustomFlour: (String, Int, Double) -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleImperial: (Boolean) -> Unit,
    onToggleFahrenheit: (Boolean) -> Unit,
    onToggleDebugProPreview: (Boolean) -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFlourDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteCloudDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SavedFormulasCard(
            formulas = uiState.savedFormulas,
            onLoad = onLoadFormula,
            onDelete = onDeleteFormula,
        )

        CustomFloursCard(
            uiState = uiState,
            onOpenAddFlour = { showFlourDialog = true },
        )

        CloudSyncCard(
            uiState = uiState,
            onSignInGoogle = onSignInGoogle,
            onSyncNow = onSyncNow,
            onSignOut = onSignOut,
            onDeleteCloudData = { showDeleteCloudDialog = true },
            onOpenPaywall = onOpenPaywall,
        )

        SettingsCard(
            uiState = uiState,
            onToggleDynamicColor = onToggleDynamicColor,
            onToggleImperial = onToggleImperial,
            onToggleFahrenheit = onToggleFahrenheit,
            onToggleDebugProPreview = onToggleDebugProPreview,
            onOpenPaywall = onOpenPaywall,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showFlourDialog) {
        AddFlourDialog(
            onDismiss = { showFlourDialog = false },
            onSave = { name, w, protein ->
                showFlourDialog = false
                onAddCustomFlour(name, w, protein)
            },
        )
    }

    if (showDeleteCloudDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteCloudDialog = false },
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            title = { Text(stringResource(R.string.sync_delete_cloud)) },
            text = { Text(stringResource(R.string.dialog_confirm_delete)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCloudDialog = false
                        onDeleteCloudData()
                    },
                    modifier = Modifier.testTag("btn_confirm_delete_cloud"),
                ) {
                    Text(stringResource(R.string.dialog_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCloudDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }
}

@Composable
private fun SavedFormulasCard(
    formulas: List<DoughFormulaEntity>,
    onLoad: (DoughFormulaSpec) -> Unit,
    onDelete: (String) -> Unit,
) {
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
                text = stringResource(R.string.pantry_saved_formulas_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (formulas.isEmpty()) {
                Text(
                    text = stringResource(R.string.pantry_saved_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (formula in formulas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = formula.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text =
                                    "${formula.styleName} · ${formula.hydrationPct.roundToInt()}% · " +
                                        "W${formula.targetW} · ${formula.coldHours}h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onLoad(formula.toSpec()) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.pantry_load_formula))
                            }
                            TextButton(
                                onClick = { onDelete(formula.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.pantry_delete_formula))
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun CustomFloursCard(
    uiState: PieLabUiState,
    onOpenAddFlour: () -> Unit,
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pantry_custom_flours_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                )
                Button(
                    onClick = onOpenAddFlour,
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_add_custom_flour"),
                ) {
                    Text(stringResource(R.string.pantry_add_flour))
                }
            }
            for (flour in uiState.availableFlours) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = flour.name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                    )
                    Text(
                        text = "W${flour.wStrength} · ${flour.proteinPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudSyncCard(
    uiState: PieLabUiState,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val sync = uiState.cloudSync
    val isPro = uiState.billing.tier == AppTier.PRO

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.sync_card_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = sync.signedInEmail ?: stringResource(R.string.sync_signed_out_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            sync.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("txt_sync_status"),
                )
            }

            if (sync.signedInUid == null) {
                OutlinedButton(
                    onClick = onSignInGoogle,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_sign_in_google"),
                ) {
                    Text(stringResource(R.string.sync_sign_in_google))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = if (isPro) onSyncNow else onOpenPaywall,
                        enabled = !sync.isSyncing,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_sync_now"),
                    ) {
                        Text(stringResource(R.string.sync_now))
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.sync_sign_out))
                    }
                }
                TextButton(
                    onClick = onDeleteCloudData,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sync_delete_cloud),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (!isPro) {
                Text(
                    text = stringResource(R.string.sync_pro_locked),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    uiState: PieLabUiState,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleImperial: (Boolean) -> Unit,
    onToggleFahrenheit: (Boolean) -> Unit,
    onToggleDebugProPreview: (Boolean) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val context = LocalContext.current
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
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
            SettingSwitchRow(
                label = stringResource(R.string.settings_dynamic_color),
                checked = uiState.prefs.dynamicColorEnabled,
                tag = "switch_dynamic_color",
                onCheckedChange = onToggleDynamicColor,
            )
            SettingSwitchRow(
                label = stringResource(R.string.settings_imperial_units),
                checked = uiState.prefs.useImperialUnits,
                tag = "switch_imperial_units",
                onCheckedChange = onToggleImperial,
            )
            SettingSwitchRow(
                label = stringResource(R.string.settings_fahrenheit),
                checked = uiState.prefs.useFahrenheit,
                tag = "switch_fahrenheit",
                onCheckedChange = onToggleFahrenheit,
            )
            if (BuildConfig.DEBUG) {
                SettingSwitchRow(
                    label = stringResource(R.string.settings_pro_preview_debug),
                    checked = uiState.billing.debugProPreview,
                    tag = "switch_settings_pro_preview",
                    onCheckedChange = onToggleDebugProPreview,
                )
            }
            OutlinedButton(
                onClick = onOpenPaywall,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_paywall_settings"),
            ) {
                Text(stringResource(R.string.paywall_title))
            }
            TextButton(
                onClick = {
                    val uri =
                        Uri.parse(
                            "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pie-lab",
                        )
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.settings_privacy_policy))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun AddFlourDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Double) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var wText by rememberSaveable { mutableStateOf("290") }
    var proteinText by rememberSaveable { mutableStateOf("12.8") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.pantry_add_flour)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.dialog_flour_name_label)) },
                    singleLine = true,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("input_flour_name"),
                )
                OutlinedTextField(
                    value = wText,
                    onValueChange = { wText = it },
                    label = { Text(stringResource(R.string.dialog_flour_w_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it },
                    label = { Text(stringResource(R.string.dialog_flour_protein_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        wText.toIntOrNull() ?: 290,
                        proteinText.toDoubleOrNull() ?: 12.8,
                    )
                },
                modifier = Modifier.testTag("btn_confirm_add_flour"),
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
