package com.example.platform

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.casino.CasinoChipStore
import com.example.tokenization.HttpTokenStatusRpcClient
import com.example.tokenization.TokenStatusRpcClient
import com.example.tokenization.TokenizationStore
import com.example.wallet.BaseRpcClient
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.WalletVerificationClient
import com.example.web3.IpCollateralWalletStore
import com.example.web3.Web3IpCollateralProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AnikaPlatformHubViewModel(
    private val appContext: Context,
    private val rpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val tokenRpcClient: TokenStatusRpcClient = HttpTokenStatusRpcClient(),
    private val walletClient: WalletVerificationClient? = null,
    private val collateralStore: IpCollateralWalletStore,
    private val tokenizationStore: TokenizationStore,
    private val chipStore: CasinoChipStore? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        PlatformHubUiState(checks = PlatformDiagnosticsEngine.defaultChecks()),
    )
    val state: StateFlow<PlatformHubUiState> = _state.asStateFlow()

    fun selectTab(tab: PlatformTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun openCasinoLounge() {
        _state.update { it.copy(showCasinoLounge = true) }
    }

    fun closeCasinoLounge() {
        _state.update { it.copy(showCasinoLounge = false) }
    }

    fun openResetDialog() {
        _state.update { it.copy(showResetDialog = true) }
    }

    fun dismissResetDialog() {
        _state.update { it.copy(showResetDialog = false) }
    }

    fun runAllConnectionChecks() {
        if (_state.value.isRunningChecks) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isRunningChecks = true,
                    checks = it.checks.map { c -> c.copy(status = ConnectionStatus.CHECKING, detail = "Testing...") },
                    statusMessage = "Testing all blockchain, wallet, cloud, storage, and integrity connections...",
                )
            }
            val results = PlatformDiagnosticsEngine.runAllChecks(
                context = appContext,
                rpcClient = rpcClient,
                tokenRpcClient = tokenRpcClient,
                walletClient = walletClient,
                collateralStore = collateralStore,
                tokenizationStore = tokenizationStore,
                chipStore = chipStore,
            )
            val ok = results.count { it.status == ConnectionStatus.OK }
            val warn = results.count { it.status == ConnectionStatus.WARN }
            val fail = results.count { it.status == ConnectionStatus.FAIL }
            _state.update {
                it.copy(
                    isRunningChecks = false,
                    checks = results,
                    lastCheckCompletedUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                    statusMessage = "Connection test complete: $ok connected, $warn warnings, $fail failed.",
                )
            }
        }
    }

    fun resetPlatformData(
        options: PlatformResetOptions,
        onAfterReset: () -> Unit = {},
    ) {
        val summary = PlatformResetEngine.resetLocalData(
            context = appContext,
            options = options,
            collateralStore = collateralStore,
            tokenizationStore = tokenizationStore,
            chipStore = chipStore,
        )
        onAfterReset()
        _state.update {
            it.copy(
                activeTab = PlatformTab.HOME,
                showResetDialog = false,
                showCasinoLounge = false,
                checks = PlatformDiagnosticsEngine.defaultChecks(),
                lastCheckCompletedUtc = null,
                statusMessage = summary,
            )
        }
    }

    fun setStatusMessage(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    class Factory(
        private val appContext: Context,
        private val rpcClient: BaseRpcClient = HttpBaseRpcClient(),
        private val tokenRpcClient: TokenStatusRpcClient = HttpTokenStatusRpcClient(),
        private val walletClient: WalletVerificationClient? = null,
        private val collateralStore: IpCollateralWalletStore,
        private val tokenizationStore: TokenizationStore,
        private val chipStore: CasinoChipStore? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnikaPlatformHubViewModel(
                appContext = appContext.applicationContext,
                rpcClient = rpcClient,
                tokenRpcClient = tokenRpcClient,
                walletClient = walletClient,
                collateralStore = collateralStore,
                tokenizationStore = tokenizationStore,
                chipStore = chipStore,
            ) as T
        }
    }
}
