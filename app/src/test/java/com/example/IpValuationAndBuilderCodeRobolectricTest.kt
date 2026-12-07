package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.nexus.UniversalIpValuationEngine
import com.example.wallet.BaseBuilderCodeClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IpValuationAndBuilderCodeRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var engine: UniversalIpValuationEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = UniversalIpValuationEngine(db.ipValuationDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun ipValuationDomainModel_persistsOwnerValueIncomeEstimateAndComparables() = runBlocking {
        engine.ensureSeeded()
        val assets = db.ipValuationDao().getIpAssetsOnce()
        assertTrue(assets.isNotEmpty())
        val initial = assets.first()
        assertEquals(1250000.0, initial.ownerAssignedValueUsd, 0.01)
        assertEquals(1220000.0, initial.incomeBasedEstimateUsd, 0.01)
        assertEquals(1150000.0, initial.marketComparableEstimateUsd, 0.01)

        // Add comparable transaction and verify owner-assigned value is never overwritten
        engine.addMarketComparableTransaction(
            assetId = initial.id,
            title = "Catalog Benchmark Deal #2",
            category = "MUSIC",
            transactionType = "CATALOG_SALE",
            priceUsd = 1450000.0,
            sourceName = "Test Comparable Source",
            transactionDate = "2026-12-01",
            adjustments = "Parity adjustment",
            limitations = "Sample benchmark record",
        )
        val comps = db.ipValuationDao().getComparableTransactionsOnce()
        assertEquals(2, comps.size)

        engine.runAiAppraisal(initial.id)
        val updated = db.ipValuationDao().getIpAssetsOnce().first { it.id == initial.id }
        // Owner assigned value and asking price must stay intact
        assertEquals(1250000.0, updated.ownerAssignedValueUsd, 0.01)
        assertEquals(1500000.0, updated.askingPriceUsd, 0.01)
        // Market comparable average of 1,150,000 and 1,450,000 is 1,300,000
        assertEquals(1300000.0, updated.marketComparableEstimateUsd, 0.01)

        // Generate report snapshot
        val report = engine.generateValuationReport(initial.id)
        assertNotNull(report)
        assertTrue(report!!.reportJson.contains("ownerAssignedValueUsd"))
        assertTrue(report.reportJson.contains("incomeBasedEstimateUsd"))
        assertTrue(report.reportJson.contains("marketComparableEstimateUsd"))
        val savedReports = db.ipValuationDao().observeValuationReports().first()
        assertEquals(1, savedReports.size)
    }

    @Test
    fun baseBuilderCode_erc8021SuffixEncodingAndVerificationRoundTrips() {
        val originalCalldata = "0xa9059cbb000000000000000000000000742d35cc6634c0532925a3b844bc454e4438f44e"
        val builderCode = "bc_a1b2c3d4"

        val attributedCalldata = BaseBuilderCodeClient.appendErc8021BuilderCodeSuffix(originalCalldata, builderCode)
        assertTrue(attributedCalldata.endsWith(BaseBuilderCodeClient.ERC8021_MARKER_HEX))

        val verification = BaseBuilderCodeClient.verifyBuilderCodeAttribution(attributedCalldata)
        assertTrue(verification.isAttributed)
        assertEquals(builderCode, verification.builderCode)
        assertTrue(verification.estimatedCalldataGasOverhead > 0)
    }
}
