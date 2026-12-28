package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.casino.CasinoViewModel
import com.example.casino.PrefsCasinoChipStore
import com.example.platform.AnikaPlatformHubScreen
import com.example.platform.AnikaPlatformHubViewModel
import com.example.tokenization.PrefsTokenizationStore
import com.example.tokenization.TokenizationStudioViewModel
import com.example.ui.theme.AnikaTheme
import com.example.wallet.CoinbaseWalletManager
import com.example.wallet.HttpBaseRpcClient
import com.example.web3.PrefsIpCollateralWalletStore
import com.example.web3.Web3AutomationScheduler
import com.example.web3.Web3IpCollateralViewModel

class MainActivity : ComponentActivity() {

    private var walletManager: CoinbaseWalletManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

        val chipStore = PrefsCasinoChipStore(applicationContext)
        val web3Store = PrefsIpCollateralWalletStore(applicationContext)
        val tokenizationStore = PrefsTokenizationStore(applicationContext)
        val baseRpcClient = HttpBaseRpcClient()

        if (web3Store.loadAutomationConfig().autoReceiptPollingEnabled) {
            runCatching {
                Web3AutomationScheduler.schedulePeriodicSync(applicationContext)
            }
        }

        setContent {
            val hubViewModel: AnikaPlatformHubViewModel = viewModel(
                factory = AnikaPlatformHubViewModel.Factory(
                    appContext = applicationContext,
                    rpcClient = baseRpcClient,
                    walletClient = manager,
                    collateralStore = web3Store,
                    tokenizationStore = tokenizationStore,
                    chipStore = chipStore,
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
                ),
            )
            val tokenizationViewModel: TokenizationStudioViewModel = viewModel(
                factory = TokenizationStudioViewModel.Factory(
                    store = tokenizationStore,
                    walletClient = manager,
                ),
            )
            AnikaTheme(darkTheme = true) {
                AnikaPlatformHubScreen(
                    hubViewModel = hubViewModel,
                    web3ViewModel = web3ViewModel,
                    tokenizationViewModel = tokenizationViewModel,
                    casinoViewModel = casinoViewModel,
                )
            }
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
