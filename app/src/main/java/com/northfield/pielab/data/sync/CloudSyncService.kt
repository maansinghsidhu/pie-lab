package com.northfield.pielab.data.sync

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.pielab.BuildConfig
import com.northfield.pielab.data.local.AiDiagnosticEntity
import com.northfield.pielab.data.local.BakeLogEntity
import com.northfield.pielab.data.local.DoughFormulaEntity
import com.northfield.pielab.data.local.FlourPantryEntity
import com.northfield.pielab.data.local.PieLabDao
import com.northfield.pielab.data.local.PieLabPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val statusMessage: String? = null,
)

class CloudSyncService(
    context: Context,
    private val dao: PieLabDao,
    private val prefsRepo: PieLabPreferencesRepository,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshAuthState()
    }

    fun refreshAuthState() {
        val configured = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        val user =
            if (configured) {
                runCatching { tenantAuth().currentUser }.getOrNull()
            } else {
                null
            }
        _state.update {
            it.copy(
                isFirebaseConfigured = configured,
                signedInEmail = user?.email ?: user?.displayName,
                signedInUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activityContext: Context) {
        val configured = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        if (!configured) {
            _state.update { it.copy(statusMessage = "Firebase is not configured in this build.") }
            return
        }
        val webClientId = resolveDefaultWebClientId()
        if (webClientId.isNullOrBlank()) {
            _state.update {
                it.copy(
                    statusMessage =
                    "Google OAuth web client ID not configured yet; local offline mode active.",
                )
            }
            return
        }
        try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption =
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
            val request =
                GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
            val response = credentialManager.getCredential(activityContext, request)
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                tenantAuth().signInWithCredential(firebaseCred).await()
                refreshAuthState()
                _state.update { it.copy(statusMessage = "Signed in to PieLab Cloud.") }
            }
        } catch (_: NoCredentialException) {
            _state.update { it.copy(statusMessage = "No Google account available on device.") }
        } catch (err: GetCredentialException) {
            _state.update { it.copy(statusMessage = err.localizedMessage ?: "Sign-in cancelled.") }
        } catch (err: GoogleIdTokenParsingException) {
            _state.update { it.copy(statusMessage = err.localizedMessage ?: "Invalid Google ID token.") }
        } catch (err: FirebaseException) {
            _state.update { it.copy(statusMessage = err.localizedMessage ?: "Sign-in failed.") }
        }
    }

    suspend fun syncNow() {
        withContext(Dispatchers.IO) {
            val user =
                runCatching {
                    if (FirebaseApp.getApps(appContext).isEmpty()) null else tenantAuth().currentUser
                }.getOrNull()
            if (user == null) {
                _state.update { it.copy(statusMessage = "Sign in first to sync formulas across devices.") }
                return@withContext
            }
            _state.update { it.copy(isSyncing = true, statusMessage = null) }
            runCatching {
                val db = namedFirestore()
                val uid = user.uid
                pushLocalCollections(db, uid)
                pullRemoteCollections(db, uid)
                val now = System.currentTimeMillis()
                prefsRepo.setLastSyncEpochMs(now)
                _state.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncEpochMs = now,
                        statusMessage = "Cloud sync complete.",
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = err.localizedMessage ?: "Cloud sync failed.",
                    )
                }
            }
        }
    }

    suspend fun signOut() {
        withContext(Dispatchers.IO) {
            runCatching {
                if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                    tenantAuth().signOut()
                }
            }
            refreshAuthState()
            _state.update { it.copy(statusMessage = "Signed out.") }
        }
    }

    suspend fun deleteCloudData() {
        withContext(Dispatchers.IO) {
            val user =
                runCatching {
                    if (FirebaseApp.getApps(appContext).isEmpty()) null else tenantAuth().currentUser
                }.getOrNull() ?: return@withContext
            runCatching {
                val db = namedFirestore()
                val uid = user.uid
                for (collection in listOf("dough_formulas", "flour_blends", "bake_logs")) {
                    val snap = db.collection("users").document(uid)
                        .collection("records").document(collection)
                        .collection("items").get().await()
                    for (doc in snap.documents) {
                        doc.reference.delete().await()
                    }
                }
            }.onSuccess {
                _state.update { it.copy(statusMessage = "Cloud records deleted.") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = err.localizedMessage ?: "Delete failed.") }
            }
        }
    }

    private suspend fun pushLocalCollections(
        db: FirebaseFirestore,
        uid: String,
    ) {
        val formulas = dao.getFormulasOnce()
        for (f in formulas) {
            db.collection("users").document(uid)
                .collection("records").document("dough_formulas")
                .collection("items").document(f.id)
                .set(formulaToMap(f)).await()
        }
        val flours = dao.getCustomFloursOnce()
        for (fl in flours) {
            db.collection("users").document(uid)
                .collection("records").document("flour_blends")
                .collection("items").document(fl.id)
                .set(flourToMap(fl)).await()
        }
        val logs = dao.getBakeLogsOnce()
        for (log in logs) {
            db.collection("users").document(uid)
                .collection("records").document("bake_logs")
                .collection("items").document(log.id)
                .set(bakeLogToMap(log)).await()
        }
    }

    private suspend fun pullRemoteCollections(
        db: FirebaseFirestore,
        uid: String,
    ) {
        val remoteFormulas =
            db.collection("users").document(uid)
                .collection("records").document("dough_formulas")
                .collection("items").get().await()
        for (doc in remoteFormulas.documents) {
            mapToFormula(doc.id, doc.data ?: continue)?.let { dao.upsertFormula(it) }
        }
        val remoteFlours =
            db.collection("users").document(uid)
                .collection("records").document("flour_blends")
                .collection("items").get().await()
        for (doc in remoteFlours.documents) {
            mapToFlour(doc.id, doc.data ?: continue)?.let { dao.upsertFlour(it) }
        }
        val remoteLogs =
            db.collection("users").document(uid)
                .collection("records").document("bake_logs")
                .collection("items").get().await()
        for (doc in remoteLogs.documents) {
            mapToBakeLog(doc.id, doc.data ?: continue)?.let { dao.upsertBakeLog(it) }
        }
    }

    private fun tenantAuth(): FirebaseAuth =
        FirebaseAuth.getInstance().apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }

    private fun namedFirestore(): FirebaseFirestore =
        FirebaseFirestore.getInstance(
            FirebaseApp.getInstance(),
            BuildConfig.FIRESTORE_DATABASE_ID,
        )

    private fun resolveDefaultWebClientId(): String? {
        val resId =
            appContext.resources.getIdentifier(
                "default_web_client_id",
                "string",
                appContext.packageName,
            )
        if (resId == 0) return null
        return runCatching { appContext.getString(resId) }.getOrNull()
    }

    private fun formulaToMap(f: DoughFormulaEntity): Map<String, Any> =
        mapOf(
            "name" to f.name,
            "styleName" to f.styleName,
            "panShape" to f.panShape,
            "diameterCm" to f.diameterCm,
            "lengthCm" to f.lengthCm,
            "widthCm" to f.widthCm,
            "thicknessFactor" to f.thicknessFactor,
            "ballCount" to f.ballCount,
            "hydrationPct" to f.hydrationPct,
            "saltPct" to f.saltPct,
            "oilPct" to f.oilPct,
            "sugarPct" to f.sugarPct,
            "targetW" to f.targetW,
            "flourAId" to f.flourAId,
            "flourBId" to f.flourBId,
            "roomTempC" to f.roomTempC,
            "roomHours" to f.roomHours,
            "coldHours" to f.coldHours,
            "yeastType" to f.yeastType,
            "updatedAtEpochMs" to f.updatedAtEpochMs,
        )

    private fun mapToFormula(
        id: String,
        m: Map<String, Any>,
    ): DoughFormulaEntity? {
        val name = m["name"] as? String ?: return null
        return DoughFormulaEntity(
            id = id,
            name = name,
            styleName = m.str("styleName", "NEAPOLITAN"),
            panShape = m.str("panShape", "ROUND"),
            diameterCm = m.dbl("diameterCm", 30.0),
            lengthCm = m.dbl("lengthCm", 35.0),
            widthCm = m.dbl("widthCm", 25.0),
            thicknessFactor = m.dbl("thicknessFactor", 0.45),
            ballCount = m.intVal("ballCount", 4),
            hydrationPct = m.dbl("hydrationPct", 62.0),
            saltPct = m.dbl("saltPct", 2.8),
            oilPct = m.dbl("oilPct", 0.0),
            sugarPct = m.dbl("sugarPct", 0.0),
            targetW = m.intVal("targetW", 280),
            flourAId = m.str("flourAId", "caputo_pizzeria"),
            flourBId = m.str("flourBId", "caputo_nuvola_super"),
            roomTempC = m.dbl("roomTempC", 22.0),
            roomHours = m.intVal("roomHours", 4),
            coldHours = m.intVal("coldHours", 24),
            yeastType = m.str("yeastType", "IDY"),
            updatedAtEpochMs = m.lng("updatedAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun Map<String, Any>.str(
        key: String,
        fallback: String,
    ): String = this[key] as? String ?: fallback

    private fun Map<String, Any>.dbl(
        key: String,
        fallback: Double,
    ): Double = (this[key] as? Number)?.toDouble() ?: fallback

    private fun Map<String, Any>.intVal(
        key: String,
        fallback: Int,
    ): Int = (this[key] as? Number)?.toInt() ?: fallback

    private fun Map<String, Any>.lng(
        key: String,
        fallback: Long,
    ): Long = (this[key] as? Number)?.toLong() ?: fallback

    private fun flourToMap(fl: FlourPantryEntity): Map<String, Any> =
        mapOf(
            "name" to fl.name,
            "wStrength" to fl.wStrength,
            "proteinPct" to fl.proteinPct,
            "absorptionMaxPct" to fl.absorptionMaxPct,
            "isCustom" to fl.isCustom,
            "updatedAtEpochMs" to fl.updatedAtEpochMs,
        )

    private fun mapToFlour(
        id: String,
        m: Map<String, Any>,
    ): FlourPantryEntity? {
        val name = m["name"] as? String ?: return null
        return FlourPantryEntity(
            id = id,
            name = name,
            wStrength = (m["wStrength"] as? Number)?.toInt() ?: 260,
            proteinPct = (m["proteinPct"] as? Number)?.toDouble() ?: 12.0,
            absorptionMaxPct = (m["absorptionMaxPct"] as? Number)?.toDouble() ?: 65.0,
            isCustom = m["isCustom"] as? Boolean ?: true,
            updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
        )
    }

    private fun bakeLogToMap(b: BakeLogEntity): Map<String, Any> =
        mapOf(
            "formulaName" to b.formulaName,
            "styleName" to b.styleName,
            "hydrationPct" to b.hydrationPct,
            "targetW" to b.targetW,
            "totalFermentHours" to b.totalFermentHours,
            "ovenTempC" to b.ovenTempC,
            "crumbScore" to b.crumbScore,
            "leopardingScore" to b.leopardingScore,
            "notes" to b.notes,
            "createdAtEpochMs" to b.createdAtEpochMs,
        )

    private fun mapToBakeLog(
        id: String,
        m: Map<String, Any>,
    ): BakeLogEntity? {
        val formulaName = m["formulaName"] as? String ?: return null
        return BakeLogEntity(
            id = id,
            formulaName = formulaName,
            styleName = m.str("styleName", "NEAPOLITAN"),
            hydrationPct = m.dbl("hydrationPct", 62.0),
            targetW = m.intVal("targetW", 280),
            totalFermentHours = m.intVal("totalFermentHours", 24),
            ovenTempC = m.intVal("ovenTempC", 430),
            crumbScore = m.intVal("crumbScore", 4),
            leopardingScore = m.intVal("leopardingScore", 4),
            notes = m.str("notes", ""),
            createdAtEpochMs = m.lng("createdAtEpochMs", System.currentTimeMillis()),
        )
    }
}
