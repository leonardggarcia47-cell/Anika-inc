package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.casino.CasinoViewModel
import com.example.casino.PrefsCasinoChipStore
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ledger.AiStudioIpLedgerViewModel
import com.example.ledger.PrefsAiStudioIpLedgerStore
import com.example.platform.AnikaPlatformHubScreen
import com.example.platform.AnikaPlatformHubViewModel
import com.example.platform.PrefsModulePermissionStore
import com.example.tokenization.PrefsTokenizationStore
import com.example.tokenization.TokenizationStudioViewModel
import com.example.ui.AnikaApp
import com.example.ui.AnikaViewModel
import com.example.ui.MeshBrowserViewModel
import com.example.wallet.AndroidPriceAlertNotifier
import com.example.wallet.BaseRpcPingScheduler
import com.example.wallet.CoinbaseWalletManager
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.configureAppCheck
import com.example.web3.PrefsIpCollateralWalletStore
import com.example.web3.Web3AutomationScheduler
import com.example.web3.Web3IpCollateralViewModel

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
        )
        val baseRpcClient = HttpBaseRpcClient()
        runCatching {
            BaseRpcPingScheduler.schedulePeriodicPing(applicationContext)
        }
        val priceAlertNotifier = AndroidPriceAlertNotifier(applicationContext)

        val chipStore = PrefsCasinoChipStore(applicationContext)
        val web3Store = PrefsIpCollateralWalletStore(applicationContext)
        val tokenizationStore = PrefsTokenizationStore(applicationContext)
        val ipLedgerStore = PrefsAiStudioIpLedgerStore(applicationContext)
        val modulePermissionStore = PrefsModulePermissionStore(applicationContext).also {
            it.ensureAutoActivated()
        }
        if (web3Store.loadAutomationConfig().autoReceiptPollingEnabled) {
            runCatching {
                Web3AutomationScheduler.schedulePeriodicSync(applicationContext)
            }
        }

        setContent {
            val viewModel: AnikaViewModel = viewModel(
                factory = AnikaViewModel.Factory(
                    repository = repository,
                    walletClient = manager,
                    baseRpcClient = baseRpcClient,
                    priceAlertNotifier = priceAlertNotifier,
                ),
            )
            val meshViewModel: MeshBrowserViewModel = viewModel(
                factory = MeshBrowserViewModel.Factory(
                    repository = repository,
                    walletClient = manager,
                ),
            )
            val hubViewModel: AnikaPlatformHubViewModel = viewModel(
                factory = AnikaPlatformHubViewModel.Factory(
                    appContext = applicationContext,
                    rpcClient = baseRpcClient,
                    walletClient = manager,
                    collateralStore = web3Store,
                    tokenizationStore = tokenizationStore,
                    chipStore = chipStore,
                    modulePermissionStore = modulePermissionStore,
                ),
            )
            val casinoViewModel: CasinoViewModel = viewModel(
                factory = CasinoViewModel.Factory(chipStore = chipStore),
            )
            val web3ViewModel: Web3IpCollateralViewModel = viewModel(
                factory = Web3IpCollateralViewModel.Factory(
                    store = web3Store,
                    walletClient = manager,
                    rpcClient = baseRpcClient,
                    modulePermissionStore = modulePermissionStore,
                ),
            )
            val tokenizationViewModel: TokenizationStudioViewModel = viewModel(
                factory = TokenizationStudioViewModel.Factory(
                    store = tokenizationStore,
                    walletClient = manager,
                    modulePermissionStore = modulePermissionStore,
                ),
            )
            val ipLedgerViewModel: AiStudioIpLedgerViewModel = viewModel(
                factory = AiStudioIpLedgerViewModel.Factory(
                    store = ipLedgerStore,
                    modulePermissionStore = modulePermissionStore,
                ),
            )

            AnikaApp(
                viewModel = viewModel,
                meshViewModel = meshViewModel,
                platformHubContent = {
                    AnikaPlatformHubScreen(
                        hubViewModel = hubViewModel,
                        web3ViewModel = web3ViewModel,
                        tokenizationViewModel = tokenizationViewModel,
                        casinoViewModel = casinoViewModel,
                        ipLedgerViewModel = ipLedgerViewModel,
                        embedded = true,
                    )
                },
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
