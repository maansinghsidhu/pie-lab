@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.northfield.pielab.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.pielab.R
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.ui.components.PaywallSheet
import com.northfield.pielab.ui.screens.BakeLabScreen
import com.northfield.pielab.ui.screens.BenchScreen
import com.northfield.pielab.ui.screens.FlourCurveScreen
import com.northfield.pielab.ui.screens.PantrySyncScreen
import com.northfield.pielab.ui.theme.PieLabTheme

@Composable
fun PieLabApp(viewModel: PieLabViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    PieLabTheme(dynamicColor = uiState.prefs.dynamicColorEnabled) {
        Scaffold(
            modifier =
                Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                PieLabTopBar(
                    isPro = uiState.billing.tier == AppTier.PRO,
                    onProClick = { viewModel.setShowPaywall(true) },
                )
            },
            bottomBar = {
                PieLabDeckBar(
                    activeDeck = uiState.activeDeck,
                    onSelectDeck = viewModel::selectDeck,
                )
            },
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                when (uiState.activeDeck) {
                    PieLabDeck.BENCH ->
                        BenchScreen(
                            uiState = uiState,
                            onSelectStyle = viewModel::selectStyle,
                            onPanShapeChange = viewModel::updatePanShape,
                            onGeometryDrag = viewModel::adjustPanByDrag,
                            onUpdateSpec = viewModel::updateSpec,
                            onSaveFormula = viewModel::saveFormula,
                            onExportCsv = {
                                viewModel.exportCsvAndShare(context) { intent ->
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, null))
                                    }
                                }
                            },
                            onExportPdf = {
                                viewModel.exportPdfAndShare(context) { intent ->
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, null))
                                    }
                                }
                            },
                        )
                    PieLabDeck.FLOUR_CURVE ->
                        FlourCurveScreen(
                            uiState = uiState,
                            onUpdateSpec = viewModel::updateSpec,
                            onStartFermentTimer = viewModel::startFermentTimer,
                            onOpenPaywall = { viewModel.setShowPaywall(true) },
                        )
                    PieLabDeck.BAKE_LAB ->
                        BakeLabScreen(
                            uiState = uiState,
                            onSelectPhoto = viewModel::setSelectedPhoto,
                            onRunDiagnostic = viewModel::runCrustDiagnostic,
                            onApplyDiagnosis = viewModel::applyDiagnosisToBench,
                            onLogBake = viewModel::logBakeOutcome,
                            onOpenPaywall = { viewModel.setShowPaywall(true) },
                        )
                    PieLabDeck.PANTRY_SYNC ->
                        PantrySyncScreen(
                            uiState = uiState,
                            onLoadFormula = { spec ->
                                viewModel.updateSpec(spec)
                                viewModel.selectDeck(PieLabDeck.BENCH)
                            },
                            onDeleteFormula = viewModel::deleteFormula,
                            onAddCustomFlour = viewModel::addCustomFlour,
                            onSignInGoogle = { viewModel.signInWithGoogle(context) },
                            onSyncNow = viewModel::syncCloudNow,
                            onSignOut = viewModel::signOutCloud,
                            onDeleteCloudData = viewModel::deleteCloudData,
                            onToggleDynamicColor = viewModel::setDynamicColor,
                            onToggleImperial = viewModel::setImperialUnits,
                            onToggleFahrenheit = viewModel::setFahrenheit,
                            onToggleDebugProPreview = viewModel.entitlementRepo::setDebugProPreview,
                            onOpenPaywall = { viewModel.setShowPaywall(true) },
                        )
                }
            }
        }

        if (uiState.showPaywallSheet) {
            PaywallSheet(
                billing = uiState.billing,
                onDismiss = { viewModel.setShowPaywall(false) },
                onSelectProduct = viewModel.entitlementRepo::launchPurchase,
                onRestorePurchases = viewModel.entitlementRepo::refreshPurchases,
                onToggleDebugPreview = viewModel.entitlementRepo::setDebugProPreview,
            )
        }
    }
}

@Composable
private fun PieLabTopBar(
    isPro: Boolean,
    onProClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AssistChip(
                    onClick = onProClick,
                    label = {
                        Text(
                            text =
                                if (isPro) {
                                    stringResource(R.string.pro_badge_active)
                                } else {
                                    stringResource(R.string.pro_badge_upgrade)
                                },
                        )
                    },
                    modifier = Modifier.testTag("btn_pro_badge"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun PieLabDeckBar(
    activeDeck: PieLabDeck,
    onSelectDeck: (PieLabDeck) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        NavigationBarItem(
            selected = activeDeck == PieLabDeck.BENCH,
            onClick = { onSelectDeck(PieLabDeck.BENCH) },
            icon = { Icon(Icons.Default.PieChart, contentDescription = null) },
            label = {
                Text(
                    text = stringResource(R.string.nav_bench),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.testTag("nav_bench"),
        )
        NavigationBarItem(
            selected = activeDeck == PieLabDeck.FLOUR_CURVE,
            onClick = { onSelectDeck(PieLabDeck.FLOUR_CURVE) },
            icon = { Icon(Icons.Default.Science, contentDescription = null) },
            label = {
                Text(
                    text = stringResource(R.string.nav_flour_curve),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.testTag("nav_flour_curve"),
        )
        NavigationBarItem(
            selected = activeDeck == PieLabDeck.BAKE_LAB,
            onClick = { onSelectDeck(PieLabDeck.BAKE_LAB) },
            icon = { Icon(Icons.Default.Analytics, contentDescription = null) },
            label = {
                Text(
                    text = stringResource(R.string.nav_bake_lab),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.testTag("nav_bake_lab"),
        )
        NavigationBarItem(
            selected = activeDeck == PieLabDeck.PANTRY_SYNC,
            onClick = { onSelectDeck(PieLabDeck.PANTRY_SYNC) },
            icon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
            label = {
                Text(
                    text = stringResource(R.string.nav_pantry_sync),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.testTag("nav_pantry_sync"),
        )
    }
}
