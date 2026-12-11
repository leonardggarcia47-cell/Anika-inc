package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.nexus.UccMaturityWorkScheduler
import com.example.ui.AnikaApp
import com.example.ui.AnikaViewModel
import com.example.ui.MeshBrowserViewModel
import com.example.wallet.AndroidPriceAlertNotifier
import com.example.wallet.BaseRpcPingScheduler
import com.example.wallet.CoinbaseWalletManager
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.configureAppCheck

class MainActivity : ComponentActivity() {

    private var walletManager: CoinbaseWalletManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val manager = CoinbaseWalletManager(applicationContext) { intent ->
            runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        }.also { walletManager = it }

        intent?.data?.let { uri ->
            manager.handleDeepLinkResponse(uri)
        }

        val database = AnikaDatabase.getInstance(applicationContext)
        val repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
            museSocialDao = database.museSocialDao(),
            autonomousDao = database.autonomousDao(),
            museAcademyDao = database.museAcademyDao(),
            universalConnectDao = database.universalConnectDao(),
            movieStudioDao = database.movieStudioDao(),
            blockchainDao = database.blockchainDao(),
            securityIntelligenceDao = database.securityIntelligenceDao(),
            ipValuationDao = database.ipValuationDao(),
            musicAssetDao = database.musicAssetDao(),
            nftAgentDao = database.nftAgentDao(),
            coinbaseControlDao = database.coinbaseControlDao(),
            masterIpCatalogDao = database.masterIpCatalogDao(),
            nexusToolboxDao = database.nexusToolboxDao(),
            garciaExchangeDao = database.garciaExchangeDao(),
            aiDevPlatformDao = database.aiDevPlatformDao(),
            museBusinessOpsDao = database.museBusinessOpsDao(),
            universalAssetMobilityDao = database.universalAssetMobilityDao(),
            uccProviderDao = database.uccProviderDao(),
            anikaFinOsDao = database.anikaFinOsDao(),
        )
        runCatching {
            BaseRpcPingScheduler.schedulePeriodicPing(applicationContext)
        }
        runCatching {
            UccMaturityWorkScheduler.schedulePeriodicMaturityMonitor(applicationContext)
        }
        val priceAlertNotifier = AndroidPriceAlertNotifier(applicationContext)

        setContent {
            val viewModel: AnikaViewModel = viewModel(
                factory = AnikaViewModel.Factory(
                    repository = repository,
                    walletClient = manager,
                    baseRpcClient = HttpBaseRpcClient(),
                    priceAlertNotifier = priceAlertNotifier,
                ),
            )
            val meshViewModel: MeshBrowserViewModel = viewModel(
                factory = MeshBrowserViewModel.Factory(
                    repository = repository,
                    walletClient = manager,
                ),
            )
            AnikaApp(
                viewModel = viewModel,
                meshViewModel = meshViewModel,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { uri ->
            walletManager?.handleDeepLinkResponse(uri)
        }
    }
}

