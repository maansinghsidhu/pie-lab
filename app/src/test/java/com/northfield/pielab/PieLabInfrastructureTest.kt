package com.northfield.pielab

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.Purchase
import com.northfield.pielab.data.ai.CrustDiagnosticService
import com.northfield.pielab.data.billing.EntitlementRepository
import com.northfield.pielab.data.local.PieLabPreferencesRepository
import com.northfield.pielab.domain.AppTier
import com.northfield.pielab.domain.ExportEngine
import com.northfield.pielab.domain.PanScaler
import com.northfield.pielab.domain.PizzaStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PieLabInfrastructureTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun billingPendingNeverUnlocksProAndPurchasedUnlocksPro() =
        runTest(testDispatcher) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            val prefs = PieLabPreferencesRepository(ctx)
            val repo =
                EntitlementRepository(
                    context = ctx,
                    prefsRepo = prefs,
                    isDebugBuild = false,
                    autoConnectBilling = false,
                )
            advanceUntilIdle()
            assertEquals(AppTier.FREE, repo.state.value.tier)

            val pendingJson =
                "{\"orderId\":\"ord-1\",\"packageName\":\"com.northfield.pielab\"," +
                    "\"productId\":\"pielab_pro_yearly\",\"purchaseTime\":1700000000000," +
                    "\"purchaseState\":4,\"purchaseToken\":\"tok-pending\",\"acknowledged\":false}"
            val pendingPurchase = Purchase(pendingJson, "sig")
            repo.processTestPurchases(listOf(pendingPurchase), isSubs = true)
            assertTrue(repo.state.value.isPendingPurchase)
            assertEquals(AppTier.FREE, repo.state.value.tier)

            val completedJson =
                "{\"orderId\":\"ord-2\",\"packageName\":\"com.northfield.pielab\"," +
                    "\"productId\":\"pielab_pro_yearly\",\"purchaseTime\":1700000000000," +
                    "\"purchaseState\":0,\"purchaseToken\":\"tok-ok\",\"acknowledged\":true}"
            val completedPurchase = Purchase(completedJson, "sig")
            repo.processTestPurchases(listOf(completedPurchase), isSubs = true)
            assertFalse(repo.state.value.isPendingPurchase)
            assertEquals(AppTier.PRO, repo.state.value.tier)
        }

    @Test
    fun offlineDiagnosticAndGeminiParserProduceActionableDeltas() =
        runTest(testDispatcher) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            val service = CrustDiagnosticService(ctx)
            val spec = PanScaler.forStyle(PizzaStyle.NEAPOLITAN).copy(coldHours = 4)

            val offline = service.buildOfflineDiagnostic(spec, "dense tight crumb")
            assertFalse(offline.isLiveGemini)
            assertEquals("Under-proofed", offline.fermentationState)
            assertEquals(12, offline.coldHoursDelta)

            val parsed =
                service.parseGeminiReply(
                    """
                    FERMENT: Optimal
                    HEAT: Dome Hot / Deck Cool
                    HYDRATION_DELTA: +1.5
                    COLD_HOURS_DELTA: 6
                    ADVICE: Preheat steel longer for crisp bottom leoparding.
                    """.trimIndent(),
                    spec,
                    "",
                )
            assertTrue(parsed.isLiveGemini)
            assertEquals("Optimal", parsed.fermentationState)
            assertEquals(1.5, parsed.hydrationDeltaPct, 0.01)
            assertEquals(6, parsed.coldHoursDelta)
        }

    @Test
    fun pdfPrepSheetGeneratesValidHeader() {
        val spec = PanScaler.forStyle(PizzaStyle.DETROIT)
        val calc = PanScaler.calculate(spec)
        val out = ByteArrayOutputStream()
        ExportEngine.writePrepSheetPdf(spec, calc, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.size > 100)
        assertEquals("%PDF", String(bytes.copyOfRange(0, 4)))
    }
}
