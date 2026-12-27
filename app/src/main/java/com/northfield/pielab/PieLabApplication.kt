package com.northfield.pielab

import android.app.Application
import com.northfield.pielab.data.ai.CrustDiagnosticService
import com.northfield.pielab.data.billing.EntitlementRepository
import com.northfield.pielab.data.local.PieLabDatabase
import com.northfield.pielab.data.local.PieLabPreferencesRepository
import com.northfield.pielab.data.sync.CloudSyncService

class PieLabApplication : Application() {
    val database: PieLabDatabase by lazy { PieLabDatabase.getInstance(this) }
    val preferencesRepository: PieLabPreferencesRepository by lazy {
        PieLabPreferencesRepository(this)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        EntitlementRepository(this, preferencesRepository)
    }
    val diagnosticService: CrustDiagnosticService by lazy {
        CrustDiagnosticService(this)
    }
    val cloudSyncService: CloudSyncService by lazy {
        CloudSyncService(this, database.pieLabDao(), preferencesRepository)
    }
}
