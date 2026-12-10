package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioConversionRecord
import com.example.audio.AudioWavMasterDsp
import com.example.audio.ConversionStatus
import com.example.audio.RiffWavStreamWriter
import com.example.audio.WavFileValidator
import com.example.audio.WavMasterProcessConfig
import com.example.data.model.AnikaSeedData
import com.example.ui.components.BaseWalletToolsPanel
import com.example.ui.components.BaseWalletToolsUiState
import com.example.ui.screens.AudioConverterScreen
import com.example.ui.screens.AudioConverterUiState
import com.example.ui.screens.VideoProductionScreen
import com.example.ui.screens.VideoProductionUiState
import com.example.ui.theme.AnikaTheme
import com.example.video.VideoAspectPreset
import com.example.video.VideoGradePreset
import com.example.video.VideoProductionConfig
import com.example.video.VideoProductionEngine
import com.example.video.VideoStoryboardSlide
import com.example.wallet.BaseCalldataPreset
import com.example.wallet.BaseWalletCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigInteger
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class BaseWalletAndVideoMakerRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun baseWalletCodec_checksums_and_encodes_decodes_erc20_calldata() {
        val rawLower = "0x2e85106e70b556bc88dd36131a2650b1bd81df16"
        val checksummed = BaseWalletCodec.toEip55Checksum(rawLower).getOrThrow()
        assertEquals("0x2E85106E70B556bc88dd36131A2650b1bd81dF16", checksummed)
        assertTrue(BaseWalletCodec.toEip55Checksum("not_an_address").isFailure)

        val units = BaseWalletCodec.decimalToTokenUnits("2.5", 18).getOrThrow()
        assertEquals(BigInteger("2500000000000000000"), units)

        val encodedTransfer = BaseWalletCodec.encodeErc20Calldata(
            preset = BaseCalldataPreset.ERC20_TRANSFER,
            targetAddress = checksummed,
            rawAmountUnits = units,
        ).getOrThrow()
        assertTrue(encodedTransfer.startsWith("0xa9059cbb"))
        assertEquals(2 + 8 + 64 + 64, encodedTransfer.length)

        val decoded = BaseWalletCodec.decodeCalldata(encodedTransfer).getOrThrow()
        assertEquals("0xa9059cbb", decoded.selectorHex)
        assertEquals(2, decoded.wordCount)
        assertTrue(decoded.decodedSummary.contains(checksummed))
        assertTrue(decoded.decodedSummary.contains("2500000000000000000"))

        val mintDecoded = BaseWalletCodec.decodeCalldata(
            "0x40c10f19" +
                "0000000000000000000000002e85106e70b556bc88dd36131a2650b1bd81df16" +
                "0000000000000000000000000000000000000000000000000000000000000003",
        ).getOrThrow()
        assertEquals("0x40c10f19", mintDecoded.selectorHex)
        assertTrue(mintDecoded.knownSignature.contains("mint(address to, uint256 amount)"))
    }

    @Test
    fun audioWavMasterDsp_analyzes_normalizes_and_writes_valid_riff_wav() {
        val workDir = File(context.cacheDir, "dsp_test").apply { mkdirs() }
        val srcWav = File(workDir, "quiet_432hz.wav")
        val dstWav = File(workDir, "mastered_432hz.wav")

        // Write 0.5 sec 44.1kHz stereo 16-bit PCM sine wave at ~20% amplitude (-14 dBFS)
        val writer = RiffWavStreamWriter(
            targetFile = srcWav,
            sampleRateHz = 44_100,
            channels = 2,
            bitsPerSample = 16,
        )
        val totalFrames = 22_050
        val pcm = ShortArray(totalFrames * 2)
        for (f in 0 until totalFrames) {
            val s = (sin(2.0 * PI * 432.0 * f / 44_100.0) * 6_500.0).toInt().toShort()
            pcm[f * 2] = s
            pcm[f * 2 + 1] = s
        }
        writer.writePcm16Interleaved(pcm, pcm.size)
        writer.close()

        val initialReport = AudioWavMasterDsp.analyzeWav(srcWav).getOrThrow()
        assertEquals(44_100, initialReport.sampleRateHz)
        assertEquals(16, initialReport.bitDepth)
        assertEquals(0, initialReport.clippedSamplesCount)
        assertTrue("Initial peak should be below -10 dBFS, got ${initialReport.peakDbfs}", initialReport.peakDbfs < -10.0)

        val masterReport = AudioWavMasterDsp.processAndMasterWav(
            sourceWav = srcWav,
            destWav = dstWav,
            config = WavMasterProcessConfig(
                normalizeToTargetDbfs = true,
                targetPeakDbfs = -1.0,
                fadeInMs = 50,
                fadeOutMs = 100,
                trackTitle = "432 Hz Studio Master",
            ),
        ).getOrThrow()

        val validation = WavFileValidator.validate(dstWav)
        assertTrue("Mastered WAV must pass canonical RIFF validator: ${validation.failureReason}", validation.isValid)
        assertTrue(
            "Normalized peak should be near -1.0 dBFS, got ${masterReport.peakDbfs}",
            masterReport.peakDbfs in -1.25..-0.75,
        )
        assertEquals(0, masterReport.clippedSamplesCount)
        val sidecar = File(workDir, "mastered_432hz.riffmeta.txt")
        assertTrue(sidecar.exists())
        assertTrue(sidecar.readText().contains("432 Hz Studio Master"))
    }

    @Test
    fun videoProductionEngine_computes_timeline_and_draws_storyboard_frame() {
        val slides = listOf(
            VideoStoryboardSlide(titleOverlay = "INTRO", subtitleOverlay = "Base 8453", durationSec = 3),
            VideoStoryboardSlide(titleOverlay = "OUTRO", subtitleOverlay = "GarciaSound", durationSec = 4),
        )
        val config = VideoProductionConfig(
            projectTitle = "Anika Reel",
            aspectPreset = VideoAspectPreset.VERTICAL_9_16,
            fps = 24,
            gradePreset = VideoGradePreset.NEON_EMERALD,
            audioLocalPath = "/tmp/master.wav",
        )
        val summary = VideoProductionEngine.computeTimelineSummary(slides, config)
        assertEquals(2, summary.slideCount)
        assertEquals(7, summary.totalDurationSec)
        assertEquals(168, summary.totalFrameCount)
        assertEquals(720, summary.width)
        assertEquals(1280, summary.height)
        assertTrue(summary.hasAudioAttached)
        assertTrue(summary.readyToRender)

        val bmp = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        VideoProductionEngine.drawStoryboardFrame(
            canvas = canvas,
            width = 360,
            height = 640,
            slide = slides.first(),
            slideBitmap = null,
            nextSlideBitmap = null,
            slideProgress = 0.5f,
            grade = VideoGradePreset.NEON_EMERALD,
            globalTimeSec = 1.5f,
            totalDurationSec = 7,
        )
        assertNotNull(bmp)
        assertEquals(360, bmp.width)
        assertEquals(640, bmp.height)
        assertFalse(bmp.isRecycled)
    }

    @Test
    fun baseWalletToolsPanel_ui_encodes_and_decodes_calldata() {
        val toolsState = mutableStateOf(BaseWalletToolsUiState())
        var inspectedAddress = ""

        composeRule.setContent {
            AnikaTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    BaseWalletToolsPanel(
                        toolsState = toolsState.value,
                        activeWalletAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                        ethUsdPrice = 3000.0,
                        onInspectAddress = { inspectedAddress = it },
                        onFormatChecksum = { addr ->
                            val cs = BaseWalletCodec.toEip55Checksum(addr).getOrNull()
                            toolsState.value = toolsState.value.copy(checksumPreview = cs)
                        },
                        onQueryErc20Balance = { _, _, _ -> },
                        onEncodeCalldata = { preset, target, amount, dec ->
                            val units = BaseWalletCodec.decimalToTokenUnits(amount, dec).getOrThrow()
                            val hex = BaseWalletCodec.encodeErc20Calldata(preset, target, units).getOrThrow()
                            val decoded = BaseWalletCodec.decodeCalldata(hex).getOrNull()
                            toolsState.value = toolsState.value.copy(
                                encodedCalldataHex = hex,
                                decodedCalldataResult = decoded,
                            )
                        },
                        onDecodeCalldata = {},
                        onEstimateGas = { _, _, _, _ -> },
                        onSendEncodedTx = { _, _, _, _ -> },
                        onCopyText = { _, _ -> },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("bw_tool_inspect_btn").performScrollTo().performClick()
        assertEquals(AnikaSeedData.ANIKA_TOKEN_ADDRESS, inspectedAddress)

        composeRule.onNodeWithTag("bw_tool_encode_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bw_tool_decoded_summary").performScrollTo().assertIsDisplayed()
        assertTrue(toolsState.value.encodedCalldataHex.startsWith("0xa9059cbb"))
    }

    @Test
    fun videoProductionScreen_and_audioConverter_dsp_handoff_ui() {
        val vpState = mutableStateOf(VideoProductionUiState())
        var renderClicked = false

        composeRule.setContent {
            AnikaTheme {
                VideoProductionScreen(
                    state = vpState.value,
                    latestConvertedWav = AudioConversionRecord(
                        id = "wav-1",
                        sourceFileName = "track.mp3",
                        outputFileName = "track.wav",
                        outputFilePath = "/tmp/track.wav",
                        sampleRateHz = 44_100,
                        bitDepth = 16,
                        channels = 2,
                        durationMs = 4000L,
                        outputSizeBytes = 705_644L,
                        status = ConversionStatus.COMPLETED,
                        validatedWav = true,
                        timestampUtc = "2026-12-10T00:00:00Z",
                        auditTxId = "tx-1",
                    ),
                    onAddTitleSlide = {
                        vpState.value = vpState.value.copy(
                            slides = vpState.value.slides + VideoStoryboardSlide(
                                id = "slide-new",
                                displayName = "Title Card 3",
                                durationSec = 4,
                            ),
                        )
                    },
                    onAttachConvertedWav = { rec ->
                        vpState.value = vpState.value.copy(
                            config = vpState.value.config.copy(
                                audioLocalPath = rec.outputFilePath,
                                audioDisplayName = rec.outputFileName,
                            ),
                        )
                    },
                    onSelectAspectPreset = { preset ->
                        vpState.value = vpState.value.copy(
                            config = vpState.value.config.copy(aspectPreset = preset),
                        )
                    },
                    onRenderMp4 = { renderClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("video_production_screen").performScrollToNode(hasTestTag("vp_add_title_slide_btn"))
        composeRule.onNodeWithTag("vp_add_title_slide_btn").performClick()
        assertEquals(3, vpState.value.slides.size)

        composeRule.onNodeWithTag("video_production_screen").performScrollToNode(hasTestTag("vp_attach_latest_wav_btn"))
        composeRule.onNodeWithTag("vp_attach_latest_wav_btn").performClick()
        assertEquals("/tmp/track.wav", vpState.value.config.audioLocalPath)

        composeRule.onNodeWithTag("video_production_screen").performScrollToNode(hasTestTag("vp_render_mp4_btn"))
        composeRule.onNodeWithTag("vp_render_mp4_btn").assertIsEnabled().performClick()
        assertTrue(renderClicked)
    }

    @Test
    fun audioConverterScreen_exposes_dsp_and_video_maker_handoff_buttons() {
        var analyzed = false
        var mastered = false
        var sentToVideo = false
        val record = AudioConversionRecord(
            id = "wav-ready",
            sourceFileName = "beat.mp3",
            outputFileName = "beat.wav",
            outputFilePath = "/tmp/beat.wav",
            sampleRateHz = 44_100,
            bitDepth = 16,
            channels = 2,
            durationMs = 3000L,
            outputSizeBytes = 529_244L,
            status = ConversionStatus.COMPLETED,
            validatedWav = true,
            timestampUtc = "2026-12-10T00:00:00Z",
            auditTxId = "tx-wav",
        )

        composeRule.setContent {
            AnikaTheme {
                AudioConverterScreen(
                    state = AudioConverterUiState(conversionHistory = listOf(record)),
                    onAnalyzeWav = { analyzed = true },
                    onMasterWavDsp = { _, _ -> mastered = true },
                    onSendWavToVideoMaker = { sentToVideo = true },
                )
            }
        }

        composeRule.onNodeWithTag("audio_converter_screen").performScrollToNode(hasTestTag("converter_latest_output_card"))
        composeRule.onNodeWithTag("analyze_wav_btn").performClick()
        composeRule.onNodeWithTag("master_wav_btn").performClick()
        composeRule.onNodeWithTag("send_wav_to_video_btn").performClick()
        assertTrue(analyzed)
        assertTrue(mastered)
        assertTrue(sentToVideo)
    }
}
