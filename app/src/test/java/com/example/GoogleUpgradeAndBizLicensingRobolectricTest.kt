package com.example

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.CloudBridgeClient
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.DeployArtifactKind
import com.example.bridge.GoogleDeploymentAndProbesEngine
import com.example.bridge.RawHttpResponse
import com.example.data.model.TradingSkill
import com.example.ucc.BizLicenseControlStatus
import com.example.ucc.BusinessLicensingAndUccEngine
import com.example.ucc.CommercialLicenseDraftInput
import com.example.ucc.CommercialLicenseGrantType
import com.example.ucc.ConstitutionalBizLicenseInput
import com.example.ui.components.BusinessLicensingUccPanel
import com.example.ui.components.GoogleDeploymentConsoleCard
import com.example.ui.theme.AnikaTheme
import com.example.wallet.FirebaseAiTradeAgentClient
import com.example.wallet.FirebasePredictiveAiAgent
import com.example.wallet.FirebaseSmartContractSkillGenerator
import com.example.wallet.FirebaseTradingSkillGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleUpgradeAndBizLicensingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeProbeTransport(
        private val failHealth: Boolean = false,
    ) : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            return if (failHealth && url.endsWith("/health")) {
                RawHttpResponse(code = 503, body = "", latencyMs = 19L, error = "Service Unavailable")
            } else {
                RawHttpResponse(code = 200, body = """{"status":"ok"}""", latencyMs = 14L)
            }
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse = RawHttpResponse(code = 405, body = "", latencyMs = 1L, error = "Method Not Allowed")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_business_licensing_ucc", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun upgradedGoogleModelBindings_useGemini4Hydrogen() {
        assertEquals("gemini-4-hydrogen", FirebaseAiTradeAgentClient.MODEL_ID)
        assertEquals("gemini-4-hydrogen", FirebasePredictiveAiAgent.MODEL_ID)
        assertEquals("gemini-4-hydrogen", FirebaseSmartContractSkillGenerator.MODEL_ID)
        assertEquals("gemini-4-hydrogen", FirebaseTradingSkillGenerator.MODEL_ID)
        assertEquals("gemini-4-hydrogen", TradingSkill().modelId)
        assertTrue(
            GoogleDeploymentAndProbesEngine.upgradedSystemsMatrix.all {
                it.upgradedSpec.contains("gemini-4-hydrogen")
            },
        )
    }

    @Test
    fun deployArtifactGenerator_producesAllKindsWithSha256AndNoHardcodedKeys() {
        DeployArtifactKind.entries.forEach { kind ->
            val artifact = GoogleDeploymentAndProbesEngine.generateDeployArtifact(
                kind = kind,
                projectId = "anika-test-project",
                region = "us-west2",
                serviceName = "anika-bridge",
                bridgeServiceAccount = "anika-bridge@anika-test-project.iam.gserviceaccount.com",
            )
            assertEquals(kind, artifact.kind)
            assertEquals(64, artifact.sha256.length)
            assertTrue(artifact.content.contains("anika-test-project"))
            assertFalse(artifact.content.contains("AIza"))
            assertFalse(artifact.content.contains("sk-"))

            when (kind) {
                DeployArtifactKind.GCLOUD_DEPLOY_SH -> {
                    assertTrue(artifact.content.contains("gcloud run deploy"))
                    assertTrue(artifact.content.contains("gemini-4-hydrogen"))
                    assertTrue(artifact.content.contains("--set-secrets"))
                }
                DeployArtifactKind.CLOUD_RUN_YAML -> {
                    assertTrue(artifact.content.contains("secretKeyRef"))
                    assertTrue(artifact.content.contains("gemini-4-hydrogen"))
                }
                DeployArtifactKind.IAM_WIF_JSON -> {
                    assertTrue(artifact.content.contains("workload_identity_federation"))
                    assertTrue(artifact.content.contains("roles/secretmanager.secretAccessor"))
                }
                DeployArtifactKind.ENV_EXAMPLE -> {
                    assertTrue(artifact.content.contains("DEFAULT_GEMINI_MODEL=gemini-4-hydrogen"))
                }
            }
        }
    }

    @Test
    fun liveConnectionProbes_reportReachableAndPartialFailureCounts() = runBlocking {
        val allOk = GoogleDeploymentAndProbesEngine.runLiveConnectionProbes(
            bridgeBaseUrl = "https://anika-bridge.example.run.app",
            transport = FakeProbeTransport(failHealth = false),
        )
        assertEquals(3, allOk.size)
        assertTrue(allOk.all { it.ok })
        assertEquals("3/3 Google endpoints reachable", GoogleDeploymentAndProbesEngine.formatProbeSummary(allOk))

        val partial = GoogleDeploymentAndProbesEngine.runLiveConnectionProbes(
            bridgeBaseUrl = "https://anika-bridge.example.run.app/",
            transport = FakeProbeTransport(failHealth = true),
        )
        assertEquals(2, partial.count { it.ok })
        assertEquals(503, partial.last().httpCode)
        assertEquals("2/3 Google endpoints reachable", GoogleDeploymentAndProbesEngine.formatProbeSummary(partial))
    }

    @Test
    fun businessLicensingEngine_persistsControlsDraftsAndEvaluatesConstitution() {
        val initial = BusinessLicensingAndUccEngine.loadControls(context)
        assertEquals(8, initial.size)
        val firstId = initial.first().id
        assertEquals(BizLicenseControlStatus.PENDING, initial.first().status)

        val toPass = BusinessLicensingAndUccEngine.cycleControlStatus(context, firstId)
        assertEquals(BizLicenseControlStatus.PASS, toPass.first().status)
        assertEquals(BizLicenseControlStatus.PASS, BusinessLicensingAndUccEngine.loadControls(context).first().status)

        val toDeficient = BusinessLicensingAndUccEngine.cycleControlStatus(context, firstId)
        assertEquals(BizLicenseControlStatus.DEFICIENT, toDeficient.first().status)

        val draft = BusinessLicensingAndUccEngine.buildLicenseAgreement(
            CommercialLicenseDraftInput(
                licensorName = "Anika Inc.",
                licenseeName = "Studio Alpha LLC",
                ipOrBusinessAsset = "Audio DSP Core",
                grantType = CommercialLicenseGrantType.NON_EXCLUSIVE,
                territory = "North America",
                termMonths = 24,
                upfrontFeeUsd = 2500.0,
                royaltyRatePct = 7.5,
                governingState = "Washington",
                includeUcc9321OrdinaryCourse = true,
                includeUcc9408CarveOut = true,
                includeUcc2316WarrantyNotice = true,
                includeBankruptcy365n = true,
            ),
        )
        assertEquals(64, draft.sha256.length)
        assertTrue(draft.agreementText.contains("UCC § 9-321"))
        assertTrue(draft.agreementText.contains("UCC § 9-408"))
        assertTrue(draft.agreementText.contains("UCC § 2-316"))
        assertTrue(draft.agreementText.contains("11 U.S.C. § 365(n)"))

        BusinessLicensingAndUccEngine.saveLicenseAgreement(context, draft)
        assertEquals(1, BusinessLicensingAndUccEngine.loadSavedLicenses(context).size)

        val compliant = BusinessLicensingAndUccEngine.evaluateConstitutionalBizLicense(
            ConstitutionalBizLicenseInput(
                businessName = "Anika Inc.",
                stateOrMunicipality = "Washington",
                treatsInStateAndOutOfStateEqually = true,
                providesNoticeAndHearingOnRevocation = true,
                involvesProtectedSpeechOrMedia = false,
                imposesPriorRestraintOrDiscretionaryVeto = false,
                federalPreemptionApplies = false,
                rationalHealthSafetyWelfarePurpose = true,
            ),
        )
        assertEquals("COMPLIANT", compliant.verdict)
        assertTrue(compliant.citations.any { it.contains("Nebbia v. New York") })

        val reviewNeeded = BusinessLicensingAndUccEngine.evaluateConstitutionalBizLicense(
            ConstitutionalBizLicenseInput(
                businessName = "Anika Carrier LLC",
                stateOrMunicipality = "Oregon",
                treatsInStateAndOutOfStateEqually = true,
                providesNoticeAndHearingOnRevocation = true,
                involvesProtectedSpeechOrMedia = false,
                imposesPriorRestraintOrDiscretionaryVeto = false,
                federalPreemptionApplies = true,
                rationalHealthSafetyWelfarePurpose = true,
            ),
        )
        assertEquals("REVIEW_RECOMMENDED", reviewNeeded.verdict)
        assertTrue(reviewNeeded.citations.any { it.contains("art. VI, cl. 2") })

        val flagged = BusinessLicensingAndUccEngine.evaluateConstitutionalBizLicense(
            ConstitutionalBizLicenseInput(
                businessName = "Garcia Press",
                stateOrMunicipality = "City X",
                treatsInStateAndOutOfStateEqually = false,
                providesNoticeAndHearingOnRevocation = false,
                involvesProtectedSpeechOrMedia = true,
                imposesPriorRestraintOrDiscretionaryVeto = true,
                federalPreemptionApplies = false,
                rationalHealthSafetyWelfarePurpose = false,
            ),
        )
        assertEquals("CONSTITUTIONAL_FLAG", flagged.verdict)
        assertTrue(flagged.citations.any { it.contains("Pike v. Bruce Church") })
        assertTrue(flagged.citations.any { it.contains("Schware v. Board of Bar Examiners") })
        assertTrue(flagged.citations.any { it.contains("Thomas v. Collins") })
    }

    @Test
    fun googleDeploymentConsoleCard_probesGeneratesAndCopies() {
        var copiedLabel: String? = null
        var copiedBody: String? = null

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GoogleDeploymentConsoleCard(
                        bridgeBaseUrl = "https://anika-bridge.example.run.app",
                        onCopyText = { label, text ->
                            copiedLabel = label
                            copiedBody = text
                        },
                        transport = FakeProbeTransport(),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("google_deploy_console_card").assertIsDisplayed()
        composeRule.onNodeWithTag("google_probe_connections_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_deploy_status").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("deploy_kind_cloud_run_yaml").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_generate_deploy_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_deploy_artifact_preview").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("google_copy_deploy_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("cloudrun.service.yaml", copiedLabel)
        assertTrue(copiedBody?.contains("secretKeyRef") == true)
    }

    @Test
    fun businessLicensingPanel_navigatesAcrossAllTabsAndSavesDraft() {
        var copiedTitle: String? = null
        lateinit var scrollState: ScrollState

        composeRule.setContent {
            AnikaTheme {
                scrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(scrollState)) {
                    BusinessLicensingUccPanel(
                        onCopyText = { title, _ -> copiedTitle = title },
                        onOpenUrl = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("biz_licensing_panel").assertIsDisplayed()

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("biz_lic_sub_draft").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biz_lic_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biz_lic_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("biz_lic_copy_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(copiedTitle?.contains("Garcia Sounds") == true)

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("biz_lic_sub_const").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biz_lic_const_verdict").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("biz_lic_sub_links").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biz_licensing_panel").assertIsDisplayed()
    }
}
