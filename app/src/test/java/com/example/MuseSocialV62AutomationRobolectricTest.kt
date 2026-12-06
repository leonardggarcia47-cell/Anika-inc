package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.musev6.social.MuseCampaignManager
import com.example.musev6.social.MuseGrowthIntelligenceEngine
import com.example.musev6.social.MuseKeystoreCredentialVault
import com.example.musev6.social.MusePlatformConnectorRegistry
import com.example.musev6.social.MuseSocialCommandEngine
import com.example.musev6.social.SocialPlatform
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MuseSocialV62AutomationRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private lateinit var vault: MuseKeystoreCredentialVault
    private lateinit var engine: MuseSocialCommandEngine
    private lateinit var growthEngine: MuseGrowthIntelligenceEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = androidx.room.Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = db.creatorLinkDao(),
            ledgerDao = db.ledgerAuditDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            recipeDeedDao = db.recipeDeedDao(),
            ownershipAttestationDao = db.ownershipAttestationDao(),
            ethPriceAlertDao = db.ethPriceAlertDao(),
            agentTradeProposalDao = db.agentTradeProposalDao(),
            rpcNodePingDao = db.rpcNodePingDao(),
            dataRevenueDisclosureDao = db.dataRevenueDisclosureDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
        )
        vault = MuseKeystoreCredentialVault(context)
        engine = MuseSocialCommandEngine(
            repository = repository,
            vault = vault,
            connectorRegistry = MusePlatformConnectorRegistry(),
        )
        growthEngine = MuseGrowthIntelligenceEngine()
    }

    @After
    fun tearDown() {
        runCatching { db.close() }
    }

    @Test
    fun testV62KeystoreVaultAndPlatformConnector() = runBlocking {
        val platform = SocialPlatform.INSTAGRAM
        val ref = vault.storeSecret(
            platform = platform.code,
            accountId = "ig_acc_992",
            handle = "anika_records_official",
            secretToken = "EAAG_TOKEN_SECURE_99",
            grantedScopesCsv = platform.requiredScopes,
            authMode = platform.authModeLabel,
        )
        repository.upsertCredentialRef(ref)

        val decrypted = vault.readSecret(ref)
        assertEquals("EAAG_TOKEN_SECURE_99", decrypted)

        val registry = MusePlatformConnectorRegistry()
        val connector = registry.connectorFor(platform)
        assertNotNull(connector)
    }

    @Test
    fun testV62ContentHashAndDuplicateDetection() = runBlocking {
        engine.ensureSeeded()
        val h1 = MuseCampaignManager.computeContentHash("TIKTOK", "Sound Healing Drop", "Stream now 432Hz")
        val h2 = MuseCampaignManager.computeContentHash("TIKTOK", "Sound Healing Drop", "Stream now 432Hz")
        val h3 = MuseCampaignManager.computeContentHash("TIKTOK", "Different Drop", "Stream now 432Hz")

        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertFalse(h1.isBlank())
    }

    @Test
    fun testV62GrowthIntelligenceOptimalWindowsAndReport() = runBlocking {
        engine.ensureSeeded()
        val windows = growthEngine.computeOptimalPostingWindows()
        assertEquals(5, windows.size)
        val tiktokWindow = windows.first { it.platform == SocialPlatform.TIKTOK }
        assertEquals("Thursday", tiktokWindow.bestDayOfWeek)
        assertEquals(19, tiktokWindow.peakHourUtc)

        val report = growthEngine.generateCrossPlatformReport(emptyList(), emptyList())
        assertNotNull(report)
        assertTrue(report.recommendations.isNotEmpty())
    }
}
