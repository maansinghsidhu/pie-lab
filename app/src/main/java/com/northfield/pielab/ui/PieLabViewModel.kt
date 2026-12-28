package com.northfield.pielab.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.pielab.PieLabApplication
import com.northfield.pielab.R
import com.northfield.pielab.data.ai.CrustDiagnosisResult
import com.northfield.pielab.data.billing.BillingUiState
import com.northfield.pielab.data.local.AiDiagnosticEntity
import com.northfield.pielab.data.local.BakeLogEntity
import com.northfield.pielab.data.local.DoughFormulaEntity
import com.northfield.pielab.data.local.FlourPantryEntity
import com.northfield.pielab.data.local.PieLabUserPrefs
import com.northfield.pielab.data.sync.CloudSyncState
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.domain.DoughCalculationResult
import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.domain.ExportEngine
import com.northfield.pielab.domain.FlourBlendSolver
import com.northfield.pielab.domain.FlourItem
import com.northfield.pielab.domain.PanScaler
import com.northfield.pielab.domain.PanShape
import com.northfield.pielab.domain.PizzaStyle
import com.northfield.pielab.widget.FermentCountdownWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

enum class PieLabDeck {
    BENCH,
    FLOUR_CURVE,
    BAKE_LAB,
    PANTRY_SYNC,
}

data class PieLabUiState(
    val activeDeck: PieLabDeck = PieLabDeck.BENCH,
    val spec: DoughFormulaSpec = PanScaler.forStyle(PizzaStyle.NEAPOLITAN),
    val calculation: DoughCalculationResult = PanScaler.calculate(PanScaler.forStyle(PizzaStyle.NEAPOLITAN)),
    val availableFlours: List<FlourItem> = FlourBlendSolver.defaultFlours,
    val savedFormulas: List<DoughFormulaEntity> = emptyList(),
    val bakeLogs: List<BakeLogEntity> = emptyList(),
    val aiHistory: List<AiDiagnosticEntity> = emptyList(),
    val latestDiagnosis: CrustDiagnosisResult? = null,
    val isAnalyzingCrust: Boolean = false,
    val selectedCrustPhotoUri: Uri? = null,
    val prefs: PieLabUserPrefs = PieLabUserPrefs(),
    val billing: BillingUiState = BillingUiState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val showPaywallSheet: Boolean = false,
    val snackbarMessage: String? = null,
)

class PieLabViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : AndroidViewModel(application) {
    private val app = application as PieLabApplication
    private val dao = app.database.pieLabDao()
    private val prefsRepo = app.preferencesRepository
    val entitlementRepo = app.entitlementRepository
    private val diagnosticService = app.diagnosticService
    private val cloudSyncService = app.cloudSyncService

    private val restoredDeck =
        savedStateHandle.get<String>(KEY_DECK)
            ?.let { raw -> runCatching { PieLabDeck.valueOf(raw) }.getOrNull() }
            ?: PieLabDeck.BENCH
    private val restoredSpec =
        savedStateHandle.get<String>(KEY_SPEC)
            ?.let { raw -> runCatching { Json.decodeFromString<DoughFormulaSpec>(raw) }.getOrNull() }
            ?: PanScaler.forStyle(PizzaStyle.NEAPOLITAN)

    private val _uiState =
        MutableStateFlow(
            PieLabUiState(
                activeDeck = restoredDeck,
                spec = restoredSpec,
                calculation = PanScaler.calculate(restoredSpec),
            ),
        )
    val uiState: StateFlow<PieLabUiState> = _uiState.asStateFlow()

    init {
        observeState()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                dao.observeFormulas(),
                dao.observeCustomFlours(),
                dao.observeBakeLogs(),
                dao.observeAiDiagnostics(),
                prefsRepo.prefsFlow,
            ) { formulas, customFlours, logs, aiLogs, prefs ->
                val mergedFlours = FlourBlendSolver.defaultFlours + customFlours.map { it.toFlourItem() }
                ObservedPieLabData(formulas, mergedFlours, logs, aiLogs, prefs)
            }.collect { observed ->
                _uiState.update { current ->
                    current.copy(
                        availableFlours = observed.flours,
                        savedFormulas = observed.formulas,
                        bakeLogs = observed.logs,
                        aiHistory = observed.aiLogs,
                        prefs = observed.prefs,
                        calculation = PanScaler.calculate(current.spec, observed.flours),
                    )
                }
            }
        }
        viewModelScope.launch {
            entitlementRepo.state.collect { billing ->
                _uiState.update { it.copy(billing = billing) }
            }
        }
        viewModelScope.launch {
            cloudSyncService.state.collect { sync ->
                _uiState.update { it.copy(cloudSync = sync) }
            }
        }
    }

    fun selectDeck(deck: PieLabDeck) {
        savedStateHandle[KEY_DECK] = deck.name
        _uiState.update { it.copy(activeDeck = deck) }
    }

    fun selectStyle(style: PizzaStyle) {
        val updated = PanScaler.forStyle(style)
        updateSpec(updated)
    }

    fun applyShortcutPreset(presetKey: String) {
        val preset = PanScaler.presetSpec(presetKey)
        updateSpec(preset)
        _uiState.update {
            it.copy(
                activeDeck = PieLabDeck.BENCH,
                snackbarMessage = app.getString(R.string.preset_applied_fmt, preset.name),
            )
        }
    }

    fun updateSpec(newSpec: DoughFormulaSpec) {
        savedStateHandle[KEY_SPEC] = Json.encodeToString(newSpec)
        _uiState.update { current ->
            current.copy(
                spec = newSpec,
                calculation = PanScaler.calculate(newSpec, current.availableFlours),
            )
        }
    }

    fun updatePanShape(shape: PanShape) {
        updateSpec(_uiState.value.spec.copy(panShape = shape))
    }

    fun adjustPanByDrag(
        deltaHorizontalCm: Double,
        deltaThickness: Double,
    ) {
        val s = _uiState.value.spec
        val nextThickness = (s.thicknessFactor + deltaThickness).coerceIn(0.32, 0.90)
        val updated =
            if (s.panShape == PanShape.ROUND) {
                s.copy(
                    diameterCm = (s.diameterCm + deltaHorizontalCm).coerceIn(15.0, 55.0),
                    thicknessFactor = nextThickness,
                )
            } else {
                s.copy(
                    lengthCm = (s.lengthCm + deltaHorizontalCm).coerceIn(15.0, 60.0),
                    thicknessFactor = nextThickness,
                )
            }
        updateSpec(updated)
    }

    fun saveFormula(name: String) {
        viewModelScope.launch {
            val current = _uiState.value
            val isPro = current.billing.tier == AppTier.PRO
            if (!isPro && dao.countFormulas() >= FREE_FORMULA_LIMIT) {
                _uiState.update {
                    it.copy(
                        showPaywallSheet = true,
                        snackbarMessage = app.getString(R.string.bench_free_limit_msg),
                    )
                }
                return@launch
            }
            val cleanName = name.trim().ifBlank { current.spec.name }
            val entity =
                DoughFormulaEntity.fromSpec(
                    spec = current.spec.copy(name = cleanName),
                    idOverride = UUID.randomUUID().toString(),
                    nowMs = System.currentTimeMillis(),
                )
            dao.upsertFormula(entity)
            _uiState.update {
                it.copy(snackbarMessage = app.getString(R.string.bench_formula_saved))
            }
        }
    }

    fun deleteFormula(id: String) {
        viewModelScope.launch {
            dao.deleteFormula(id)
        }
    }

    fun addCustomFlour(
        name: String,
        wStrength: Int,
        proteinPct: Double,
    ) {
        viewModelScope.launch {
            val clean = name.trim()
            if (clean.isEmpty()) return@launch
            val safeW = wStrength.coerceIn(150, 450)
            val safeProtein = proteinPct.coerceIn(8.0, 17.0)
            val absorption = (56.0 + (safeW - 180) * 0.11).coerceIn(55.0, 88.0)
            dao.upsertFlour(
                FlourPantryEntity(
                    id = "custom_${UUID.randomUUID()}",
                    name = clean,
                    wStrength = safeW,
                    proteinPct = safeProtein,
                    absorptionMaxPct = absorption,
                    isCustom = true,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun startFermentTimer() {
        viewModelScope.launch {
            val s = _uiState.value.spec
            val now = System.currentTimeMillis()
            val totalHours = (s.roomHours + s.coldHours).coerceAtLeast(1)
            val target = now + totalHours * 3_600_000L
            prefsRepo.setActiveFermentTimer(
                label = "${s.style.name} · ${s.ballCount} balls",
                startEpochMs = now,
                targetEpochMs = target,
            )
            runCatching { FermentCountdownWidget().updateAll(app) }
            _uiState.update {
                it.copy(snackbarMessage = app.getString(R.string.yeast_timer_started))
            }
        }
    }

    fun setSelectedPhoto(uri: Uri?) {
        _uiState.update { it.copy(selectedCrustPhotoUri = uri) }
    }

    fun runCrustDiagnostic(symptoms: String) {
        viewModelScope.launch {
            if (_uiState.value.billing.tier != AppTier.PRO) {
                _uiState.update {
                    it.copy(
                        showPaywallSheet = true,
                        snackbarMessage = app.getString(R.string.ai_pro_locked),
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isAnalyzingCrust = true) }
            val current = _uiState.value
            val result =
                diagnosticService.analyzeCrustFromUri(
                    spec = current.spec,
                    photoUri = current.selectedCrustPhotoUri,
                    symptomNotes = symptoms,
                )
            dao.upsertAiDiagnostic(
                AiDiagnosticEntity(
                    id = UUID.randomUUID().toString(),
                    fermentationState = result.fermentationState,
                    heatBalance = result.heatBalance,
                    summary = result.summary,
                    hydrationDeltaPct = result.hydrationDeltaPct,
                    coldHoursDelta = result.coldHoursDelta,
                    sourceMode = if (result.isLiveGemini) "LIVE_GEMINI" else "OFFLINE_PREVIEW",
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            _uiState.update {
                it.copy(
                    isAnalyzingCrust = false,
                    latestDiagnosis = result,
                )
            }
        }
    }

    fun applyDiagnosisToBench() {
        val diag = _uiState.value.latestDiagnosis ?: return
        val s = _uiState.value.spec
        val updated =
            s.copy(
                hydrationPct = (s.hydrationPct + diag.hydrationDeltaPct).coerceIn(52.0, 88.0),
                coldHours = (s.coldHours + diag.coldHoursDelta).coerceIn(0, 96),
            )
        updateSpec(updated)
        _uiState.update {
            it.copy(
                activeDeck = PieLabDeck.BENCH,
                snackbarMessage = app.getString(R.string.ai_adjustments_applied),
            )
        }
    }

    fun logBakeOutcome(
        ovenTempC: Int,
        crumbScore: Int,
        leopardingScore: Int,
        notes: String,
    ) {
        viewModelScope.launch {
            val s = _uiState.value.spec
            dao.upsertBakeLog(
                BakeLogEntity(
                    id = UUID.randomUUID().toString(),
                    formulaName = s.name,
                    styleName = s.style.name,
                    hydrationPct = s.hydrationPct,
                    targetW = s.targetW,
                    totalFermentHours = s.roomHours + s.coldHours,
                    ovenTempC = ovenTempC.coerceIn(180, 520),
                    crumbScore = crumbScore.coerceIn(1, 5),
                    leopardingScore = leopardingScore.coerceIn(1, 5),
                    notes = notes.trim().take(240),
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun exportCsvAndShare(
        context: Context,
        onReady: (Intent) -> Unit,
    ) {
        viewModelScope.launch {
            val intent =
                withContext(Dispatchers.IO) {
                    buildExportIntent(context, "pielab_schedule.csv", "text/csv") { file ->
                        val csv = ExportEngine.buildCsvSchedule(_uiState.value.spec, _uiState.value.calculation)
                        file.writeText(csv)
                    }
                }
            if (intent != null) onReady(intent)
        }
    }

    fun exportPdfAndShare(
        context: Context,
        onReady: (Intent) -> Unit,
    ) {
        if (_uiState.value.billing.tier != AppTier.PRO) {
            _uiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch {
            val intent =
                withContext(Dispatchers.IO) {
                    buildExportIntent(context, "pielab_prep_sheet.pdf", "application/pdf") { file ->
                        file.outputStream().use { out ->
                            ExportEngine.writePrepSheetPdf(_uiState.value.spec, _uiState.value.calculation, out)
                        }
                    }
                }
            if (intent != null) onReady(intent)
        }
    }

    fun setShowPaywall(show: Boolean) {
        _uiState.update { it.copy(showPaywallSheet = show) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }

    fun setImperialUnits(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setImperialUnits(enabled) }
    }

    fun setFahrenheit(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFahrenheit(enabled) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch { cloudSyncService.signInWithGoogle(activityContext) }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            if (_uiState.value.billing.tier != AppTier.PRO) {
                _uiState.update { it.copy(showPaywallSheet = true) }
                return@launch
            }
            cloudSyncService.syncNow()
        }
    }

    fun signOutCloud() {
        viewModelScope.launch { cloudSyncService.signOut() }
    }

    fun deleteCloudData() {
        viewModelScope.launch { cloudSyncService.deleteCloudData() }
    }

    private fun buildExportIntent(
        context: Context,
        filename: String,
        mimeType: String,
        writer: (File) -> Unit,
    ): Intent? =
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, filename)
            writer(file)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()

    private data class ObservedPieLabData(
        val formulas: List<DoughFormulaEntity>,
        val flours: List<FlourItem>,
        val logs: List<BakeLogEntity>,
        val aiLogs: List<AiDiagnosticEntity>,
        val prefs: PieLabUserPrefs,
    )

    companion object {
        private const val FREE_FORMULA_LIMIT = 5
        private const val KEY_DECK = "active_deck"
        private const val KEY_SPEC = "active_spec_json"
    }
}
