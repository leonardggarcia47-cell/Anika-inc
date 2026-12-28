package com.example.platform

enum class PlatformTab(
    val label: String,
    val testTag: String,
) {
    HOME(label = "Home", testTag = "platform_tab_home"),
    COLLATERAL(label = "Collateral", testTag = "platform_tab_collateral"),
    TOKENIZE(label = "Tokenize", testTag = "platform_tab_tokenize"),
    EXPORT(label = "Export", testTag = "platform_tab_export"),
    TEST(label = "Test", testTag = "platform_tab_test"),
}

enum class ConnectionStatus(val label: String) {
    IDLE("READY"),
    CHECKING("TESTING"),
    OK("CONNECTED"),
    WARN("WARNING"),
    FAIL("FAILED"),
}

data class ConnectionCheckResult(
    val id: String,
    val title: String,
    val category: String,
    val status: ConnectionStatus = ConnectionStatus.IDLE,
    val latencyMs: Long? = null,
    val endpointOrTarget: String,
    val detail: String,
    val checkedAtUtc: String? = null,
)

data class PlatformResetOptions(
    val resetCollateralRecords: Boolean = true,
    val resetTokenizationDrafts: Boolean = true,
    val resetAutomationConfig: Boolean = true,
    val resetCasinoSession: Boolean = false,
)

data class PlatformHubUiState(
    val activeTab: PlatformTab = PlatformTab.HOME,
    val isRunningChecks: Boolean = false,
    val checks: List<ConnectionCheckResult> = emptyList(),
    val modulePermissions: ModulePermissionSnapshot = ModulePermissionSnapshot(),
    val lastCheckCompletedUtc: String? = null,
    val showIpLedger: Boolean = false,
    val showCasinoLounge: Boolean = false,
    val showResetDialog: Boolean = false,
    val statusMessage: String = "Consolidated Anika Inc workspace. Everything is one tap away.",
) {
    val okCount: Int get() = checks.count { it.status == ConnectionStatus.OK }
    val warnCount: Int get() = checks.count { it.status == ConnectionStatus.WARN }
    val failCount: Int get() = checks.count { it.status == ConnectionStatus.FAIL }
    val hasRunChecks: Boolean get() = checks.any { it.status != ConnectionStatus.IDLE && it.status != ConnectionStatus.CHECKING }
}
