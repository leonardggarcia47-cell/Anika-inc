package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.AnikaSeedData
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionSnapshot
import com.example.platform.ModulePermissionState
import com.example.platform.PlatformModuleId
import com.example.tokenization.InMemoryTokenizationStore
import com.example.tokenization.TokenizationAdvancedToolsEngine
import com.example.tokenization.TokenizationStudioScreen
import com.example.tokenization.TokenizationStudioViewModel
import com.example.tokenization.TokenizedAssetCategory
import com.example.tokenization.TokenizedAssetStandard
import com.example.ui.theme.AnikaTheme
import com.example.web3.InMemoryIpCollateralWalletStore
import com.example.web3.IpCollateralCategory
import com.example.web3.IpTokenStandard
import com.example.web3.Web3IpCollateralViewModel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TokenizationAdvancedToolsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testWallet = "0x1111111111111111111111111111111111111111"
    private val testContract = AnikaSeedData.IP_VAULT_ADDRESS
    private val zeroAddress = "0x0000000000000000000000000000000000000000"

    @Test
    fun erc2981_buildsSelectorMathAndBlocksZeroAddress() {
        val res = TokenizationAdvancedToolsEngine.buildErc2981RoyaltySpec(
            tokenContract = testContract,
            tokenIdRaw = "7",
            receiverAddress = testWallet,
            salePriceUsd = 20_000.0,
            incomingRoyaltyPercent = 7.5,
            chainId = 8453L,
        )
        assertEquals("0x2a55205a", res.selectorHex)
        assertEquals(750, res.royaltyBps)
        assertEquals(1_500.0, res.incomingRoyaltyUsd, 0.001)
        assertEquals(0.0, res.creatorPaidOutUsd, 0.0)
        // selector (10 chars including 0x) + 2 * 64 hex chars = 138 chars
        assertEquals(138, res.calldataHex.length)
        assertTrue(res.eip681Uri.startsWith("ethereum:"))
        val json = JSONObject(res.configJson)
        assertEquals(0.0, json.getDouble("creatorPaidOutPercent"), 0.0)

        val zeroCheck = runCatching {
            TokenizationAdvancedToolsEngine.buildErc2981RoyaltySpec(
                tokenContract = testContract,
                tokenIdRaw = "1",
                receiverAddress = zeroAddress,
                salePriceUsd = 100.0,
                incomingRoyaltyPercent = 5.0,
            )
        }
        assertTrue(zeroCheck.isFailure)
    }

    @Test
    fun erc6551_usesCanonicalRegistryAndDeterministicBindingHash() {
        val a = TokenizationAdvancedToolsEngine.buildErc6551TbaSpec(
            tokenContract = testContract,
            tokenIdRaw = "42",
            saltLabel = "ANIKA-TBA-A",
            chainId = 8453L,
        )
        val b = TokenizationAdvancedToolsEngine.buildErc6551TbaSpec(
            tokenContract = testContract,
            tokenIdRaw = "42",
            saltLabel = "ANIKA-TBA-A",
            chainId = 8453L,
        )
        val c = TokenizationAdvancedToolsEngine.buildErc6551TbaSpec(
            tokenContract = testContract,
            tokenIdRaw = "42",
            saltLabel = "ANIKA-TBA-B",
            chainId = 8453L,
        )
        assertEquals("0x000000006551c19487814612e58FE06813775758", a.registryAddress)
        assertEquals(a.deterministicBindingHash, b.deterministicBindingHash)
        assertNotEquals(a.deterministicBindingHash, c.deterministicBindingHash)
        // selector (10) + 5 * 64 = 330 hex chars
        assertEquals(330, a.createAccountCalldataHex.length)
    }

    @Test
    fun eas_buildsValidBaseLegalWrapperJsonWithZeroCreatorPayout() {
        val res = TokenizationAdvancedToolsEngine.buildEasLegalAttestation(
            legalEntity = "Anika Incorporated",
            ipDocketRef = "DOCKET-2026-09",
            tokenContract = testContract,
            tokenIdRaw = "3",
            ownerWallet = testWallet,
            jurisdiction = "US-WA",
            documentReference = "ipfs://example-deed",
        )
        assertEquals("0x4200000000000000000000000000000000000021", res.easContractAddress)
        assertEquals("0x4200000000000000000000000000000000000020", res.schemaRegistryAddress)
        val json = JSONObject(res.attestationJson)
        assertEquals(0, json.getJSONObject("data").getInt("creatorPaidOutBps"))
        assertEquals("DOCKET-2026-09", json.getJSONObject("data").getString("docketRef"))
        assertTrue(res.documentSha256.startsWith("0x") && res.documentSha256.length == 66)

        val blankDocket = runCatching {
            TokenizationAdvancedToolsEngine.buildEasLegalAttestation(
                legalEntity = "Anika Incorporated",
                ipDocketRef = "   ",
                tokenContract = testContract,
                tokenIdRaw = "1",
                ownerWallet = testWallet,
            )
        }
        assertTrue(blankDocket.isFailure)
    }

    @Test
    fun erc1155_batchMintEncodesDynamicArraysAndRejectsMismatchedCounts() {
        val res = TokenizationAdvancedToolsEngine.buildErc1155BatchMintCalldata(
            contractAddress = testContract,
            recipientAddress = testWallet,
            tokenIdsCsv = "1, 2, 3",
            amountsCsv = "10, 20, 30",
        )
        assertEquals(BigInteger.valueOf(60), res.totalUnits)
        // head (4 words) + ids len+3 (4) + amounts len+3 (4) + empty bytes len (1) = 13 words
        val expectedLength = 10 + (13 * 64)
        assertEquals(expectedLength, res.calldataHex.length)

        val mismatch = runCatching {
            TokenizationAdvancedToolsEngine.buildErc1155BatchMintCalldata(
                contractAddress = testContract,
                recipientAddress = testWallet,
                tokenIdsCsv = "1,2",
                amountsCsv = "100",
            )
        }
        assertTrue(mismatch.isFailure)
    }

    @Test
    fun modulePermissionStore_ensureModuleAccessAutoActivatesOrBlocksGracefully() {
        val autoStore = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = true,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.TOKENIZE) {
                        ModulePermissionState(it, canRead = true, canWrite = false)
                    } else {
                        ModulePermissionState(it, canRead = true, canWrite = true)
                    }
                },
            ),
        )
        val upgraded = autoStore.ensureModuleAccess(PlatformModuleId.TOKENIZE, requiresWrite = true)
        assertTrue(upgraded.isSuccess)
        assertTrue(autoStore.load().forModule(PlatformModuleId.TOKENIZE).canWrite)

        val manualLockedStore = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = false,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.COLLATERAL) {
                        ModulePermissionState(it, canRead = true, canWrite = false)
                    } else {
                        ModulePermissionState(it, canRead = true, canWrite = true)
                    }
                },
            ),
        )
        val blocked = manualLockedStore.ensureModuleAccess(PlatformModuleId.COLLATERAL, requiresWrite = true)
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message.orEmpty().contains("Write permission"))
    }

    @Test
    fun viewModels_enforceModulePermissionsAndAutoActivate() {
        // Tokenization Studio blocked when autoActivate=false and Write=false
        val lockedTokPerms = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = false,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.TOKENIZE) ModulePermissionState(it, canRead = true, canWrite = false)
                    else ModulePermissionState(it, canRead = true, canWrite = true)
                },
            ),
        )
        val lockedTokVm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            modulePermissionStore = lockedTokPerms,
        )
        lockedTokVm.setInspectWalletInput(testWallet)
        val blockedDraft = lockedTokVm.createTokenizedAssetDraft(
            title = "Blocked Master",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = testContract,
            tokenId = "1",
            symbol = "BLK",
            valuationUsd = 5000.0,
            incomingRoyaltyPercent = 10.0,
        )
        assertFalse(blockedDraft)
        assertNotNull(lockedTokVm.state.value.errorMessage)

        // Tokenization Studio auto-activates when autoActivate=true
        val autoTokPerms = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = true,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.TOKENIZE) ModulePermissionState(it, canRead = false, canWrite = false)
                    else ModulePermissionState(it, canRead = true, canWrite = true)
                },
            ),
        )
        val autoTokVm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            modulePermissionStore = autoTokPerms,
        )
        autoTokVm.setInspectWalletInput(testWallet)
        val okDraft = autoTokVm.createTokenizedAssetDraft(
            title = "Auto Activated Master",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = testContract,
            tokenId = "1",
            symbol = "AUT",
            valuationUsd = 5000.0,
            incomingRoyaltyPercent = 10.0,
        )
        assertTrue(okDraft)
        assertTrue(autoTokPerms.load().forModule(PlatformModuleId.TOKENIZE).isFullAccess)

        // Web3 IP Collateral blocked when autoActivate=false and Write=false
        val lockedColPerms = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = false,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.COLLATERAL) ModulePermissionState(it, canRead = true, canWrite = false)
                    else ModulePermissionState(it, canRead = true, canWrite = true)
                },
            ),
        )
        val lockedColVm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            modulePermissionStore = lockedColPerms,
        )
        lockedColVm.setWatchAddress(testWallet)
        val blockedAdd = lockedColVm.addIpCollateralAndVerify(
            title = "Blocked IP",
            category = IpCollateralCategory.COPYRIGHT,
            contractAddress = testContract,
            tokenStandard = IpTokenStandard.ERC721,
            tokenId = "1",
            symbol = "CIP",
            decimals = 0,
            valuationUsd = 1000.0,
        )
        assertFalse(blockedAdd)
        assertTrue(lockedColVm.state.value.errorMessage.orEmpty().contains("Write permission"))
    }

    @Test
    fun builderTabUi_runsAllFourToolBuildersAndRendersOutputs() {
        val vm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            modulePermissionStore = InMemoryModulePermissionStore(),
        )
        vm.setInspectWalletInput(testWallet)

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                TokenizationStudioScreen(
                    viewModel = vm,
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("token_tab_TOOLS_BUILDER").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_standards_blueprint_card").assertIsDisplayed()

        composeRule.onNodeWithTag("tool_erc2981_receiver_input").performScrollTo().performTextReplacement(testWallet)
        composeRule.onNodeWithTag("tool_erc2981_build_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_erc2981_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tool_erc6551_build_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_erc6551_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tool_eas_build_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_eas_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tool_erc1155_build_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_erc1155_output").performScrollTo().assertIsDisplayed()
    }
}
