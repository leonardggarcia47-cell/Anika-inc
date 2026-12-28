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
    private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
) : ViewModel() {

    private val initialPermissions = modulePermissionStore.ensureAutoActivated()

    private val _state = MutableStateFlow(
        PlatformHubUiState(
            checks = PlatformDiagnosticsEngine.defaultChecks(),
            modulePermissions = initialPermissions,
            statusMessage = if (initialPermissions.allReadWriteActive) {
                "Read & Write automatically activated for all ${initialPermissions.totalCount} modules."
            } else {
                "Consolidated Anika Inc workspace. ${initialPermissions.fullAccessCount}/${initialPermissions.totalCount} modules have full Read/Write access."
            },
        ),
    )
    val state: StateFlow<PlatformHubUiState> = _state.asStateFlow()

    fun selectTab(tab: PlatformTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun openIpLedger() {
        _state.update { it.copy(showIpLedger = true) }
    }

    fun closeIpLedger() {
        _state.update { it.copy(showIpLedger = false) }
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

    fun toggleModuleRead(moduleId: PlatformModuleId, enabled: Boolean) {
        val current = _state.value.modulePermissions
        val updatedList = current.permissions.map { perm ->
            if (perm.moduleId == moduleId) {
                perm.copy(
                    canRead = enabled,
                    canWrite = if (!enabled) false else perm.canWrite,
                )
            } else {
                perm
            }
        }
        val next = current.copy(permissions = updatedList)
        modulePermissionStore.save(next)
        _state.update {
            it.copy(
                modulePermissions = next,
                statusMessage = "${moduleId.title}: Read ${if (enabled) "enabled" else "disabled"}.",
            )
        }
    }

    fun toggleModuleWrite(moduleId: PlatformModuleId, enabled: Boolean) {
        val current = _state.value.modulePermissions
        val updatedList = current.permissions.map { perm ->
            if (perm.moduleId == moduleId) {
                perm.copy(
                    canRead = if (enabled) true else perm.canRead,
                    canWrite = enabled,
                )
            } else {
                perm
            }
        }
        val next = current.copy(permissions = updatedList)
        modulePermissionStore.save(next)
        _state.update {
            it.copy(
                modulePermissions = next,
                statusMessage = "${moduleId.title}: Write ${if (enabled) "enabled" else "disabled"}.",
            )
        }
    }

    fun activateAllReadWrite() {
        val next = modulePermissionStore.activateAll(keepAutoActivateSetting = false)
        _state.update {
            it.copy(
                modulePermissions = next,
                statusMessage = "Activated Read & Write permissions for all ${next.totalCount} modules.",
            )
        }
    }

    fun setAutoActivateOnLaunch(enabled: Boolean) {
        val current = _state.value.modulePermissions
        val next = if (enabled) {
            ModulePermissionSnapshot(
                autoActivateOnLaunch = true,
                permissions = ModulePermissionSnapshot.defaultAllEnabled(),
            )
        } else {
            current.copy(autoActivateOnLaunch = false)
        }
        modulePermissionStore.save(next)
        _state.update {
            it.copy(
                modulePermissions = next,
                statusMessage = if (enabled) {
                    "Auto-activation enabled: all ${next.totalCount} modules have Read & Write turned ON."
                } else {
                    "Auto-activation paused. Manual Read/Write toggles preserved."
                },
            )
        }
    }

    fun runAllConnectionChecks() {
        if (_state.value.isRunningChecks) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isRunningChecks = true,
                    checks = it.checks.map { c -> c.copy(status = ConnectionStatus.CHECKING, detail = "Testing...") },
                    statusMessage = "Testing all blockchain, wallet, cloud, storage, permissions, and integrity connections...",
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
                modulePermissionStore = modulePermissionStore,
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
        val permissions = modulePermissionStore.ensureAutoActivated()
        onAfterReset()
        _state.update {
            it.copy(
                activeTab = PlatformTab.HOME,
                showIpLedger = false,
                showResetDialog = false,
                showCasinoLounge = false,
                modulePermissions = permissions,
                checks = PlatformDiagnosticsEngine.defaultChecks(),
                lastCheckCompletedUtc = null,
                statusMessage = "$summary Built-in R/W: ${permissions.fullAccessCount}/${permissions.totalCount} active.",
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
        private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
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
                modulePermissionStore = modulePermissionStore,
            ) as T
        }
    }
}
