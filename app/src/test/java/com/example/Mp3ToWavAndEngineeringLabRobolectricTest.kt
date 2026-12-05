package com.example

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioConversionConfig
import com.example.audio.AudioConversionException
import com.example.audio.AudioConversionRecord
import com.example.audio.AudioDecoderSource
import com.example.audio.BitDepthOption
import com.example.audio.ChannelOption
import com.example.audio.ConversionProgressState
import com.example.audio.ConversionStatus
import com.example.audio.DecodedAudioMetadata
import com.example.audio.ImportedAudioFileInfo
import com.example.audio.MediaCodecAudioDecoderSource
import com.example.audio.Mp3ToWavConversionEngine
import com.example.audio.PcmChunkSink
import com.example.audio.RiffWavStreamWriter
import com.example.audio.SampleRateOption
import com.example.audio.WavFileValidator
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.SunoCatalogAuditClient
import com.example.bridge.TrackReleaseAuditResult
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.SoundLabSection
import com.example.ui.SoundLabState
import com.example.ui.screens.AudioConverterUiState
import com.example.ui.screens.EngineeringLabScreen
import com.example.ui.screens.SoundLabScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class Mp3ToWavAndEngineeringLabRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()
    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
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
        runBlocking { repository.ensureSeeded() }
    }

    @After
    fun tearDown() {
        viewModelStores.forEach { it.clear() }
        viewModelStores.clear()
        tempFiles.forEach { runCatching { it.deleteRecursively() } }
        tempFiles.clear()
        repeat(3) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        database.close()
    }

    private fun createTrackedViewModel(
        decoderSource: AudioDecoderSource = FakeSyntheticMp3DecoderSource(),
        minFreeStorageMarginBytes: Long = 1024L,
    ): AnikaViewModel {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val engine = Mp3ToWavConversionEngine(
            decoderSource = decoderSource,
            minFreeStorageMarginBytes = minFreeStorageMarginBytes,
        )
        val fakeSuno = object : SunoCatalogAuditClient {
            override suspend fun auditTrackForRelease(
                trackTitle: String,
                lyricsOrNotes: String,
                frequencyHz: Int,
                bpm: Int,
            ): Result<TrackReleaseAuditResult> = Result.success(
                TrackReleaseAuditResult(
                    trackTitle = trackTitle,
                    frequencyHz = frequencyHz,
                    bpm = bpm,
                    vocalArrangementCheck = "Clean high register master verified ($frequencyHz Hz)",
                    dspMetadataChecklist = listOf("RIFF header verified", "ISRC ready"),
                    socialHookLine = "Anika Inc 24-bit WAV studio master ready.",
                    releaseReadyScore = 94,
                    modelUsed = "test-double",
                    auditedAtUtc = "2026-12-05T00:00:00Z",
                ),
            )
        }
        val factory = AnikaViewModel.Factory(
            repository = repository,
            sunoCatalogAuditTool = fakeSuno,
            mp3ToWavConverter = engine,
        )
        return ViewModelProvider(store, factory)[AnikaViewModel::class.java]
    }

    private fun createTempDir(name: String): File =
        File(context.cacheDir, "test_${name}_${System.nanoTime()}").apply {
            mkdirs()
            tempFiles.add(this)
        }

    private fun createDummyMp3File(dir: File, name: String = "track.mp3", bytes: Int = 4096): File {
        return File(dir, name).apply {
            writeBytes(ByteArray(bytes) { (it % 251).toByte() })
        }
    }

    // -------------------------------------------------------------------------
    // 1. RIFF Header Validity & PCM 16-bit / 24-bit Encoding
    // -------------------------------------------------------------------------

    @Test
    fun riffWavWriter_createsValid16BitAnd24BitHeaders_andValidatesByteAlignment() {
        val outDir = createTempDir("riff_headers")

        val wav16 = File(outDir, "pcm16_stereo.wav")
        RiffWavStreamWriter(wav16, sampleRateHz = 44_100, channels = 2, bitsPerSample = 16).use { writer ->
            val samples = ShortArray(44_100 * 2) { ((it % 100) * 150).toShort() }
            writer.writePcm16Interleaved(samples)
        }
        val res16 = WavFileValidator.validate(
            wav16,
            AudioConversionConfig(
                sampleRate = SampleRateOption.RATE_44100,
                bitDepth = BitDepthOption.PCM_16,
                channels = ChannelOption.STEREO,
            ),
        )
        assertTrue(res16.failureReason ?: "ok", res16.isValid)
        val hdr16 = res16.header!!
        assertEquals("RIFF", hdr16.riffTag)
        assertEquals("WAVE", hdr16.waveTag)
        assertEquals("fmt ", hdr16.fmtTag)
        assertEquals("data", hdr16.dataTag)
        assertEquals(1, hdr16.audioFormatCode)
        assertEquals(4, hdr16.blockAlign)
        assertEquals(44_100 * 4, hdr16.byteRate)
        assertEquals(44_100 * 4 + 44L, wav16.length())
        assertEquals(1000L, hdr16.computedDurationMs)

        // Signed 24-bit PCM Stereo @ 48 kHz
        val wav24 = File(outDir, "pcm24_stereo.wav")
        RiffWavStreamWriter(wav24, sampleRateHz = 48_000, channels = 2, bitsPerSample = 24).use { writer ->
            val samples = ShortArray(48_000 * 2) { 0x1234.toShort() }
            writer.writePcm16Interleaved(samples)
        }
        val res24 = WavFileValidator.validate(
            wav24,
            AudioConversionConfig(
                sampleRate = SampleRateOption.RATE_48000,
                bitDepth = BitDepthOption.PCM_24,
                channels = ChannelOption.STEREO,
            ),
        )
        assertTrue(res24.failureReason ?: "ok", res24.isValid)
        val hdr24 = res24.header!!
        assertEquals(6, hdr24.blockAlign) // 2 ch * 3 bytes
        assertEquals(48_000 * 6, hdr24.byteRate)
        assertEquals(48_000 * 6 + 44L, wav24.length())
        assertEquals(1000L, hdr24.computedDurationMs)

        // Verify exact little-endian 24-bit promotion: 0x1234 << 8 = 0x123400 -> [0x00, 0x34, 0x12]
        val firstSampleBytes = wav24.inputStream().use { ins ->
            ins.skip(44L)
            ByteArray(3).also { ins.read(it) }
        }
        assertEquals(0x00.toByte(), firstSampleBytes[0])
        assertEquals(0x34.toByte(), firstSampleBytes[1])
        assertEquals(0x12.toByte(), firstSampleBytes[2])
    }

    // -------------------------------------------------------------------------
    // 2. Duration Preservation, Resampling (44.1 <-> 48 kHz), Mono/Stereo & Large Streaming
    // -------------------------------------------------------------------------

    @Test
    fun mp3ToWavEngine_preservesDurationAcrossSampleRateAndChannelConversions() = runBlocking {
        val workDir = createTempDir("resample_channels")
        val srcFile = createDummyMp3File(workDir, "revolution_master.mp3")
        val engine = Mp3ToWavConversionEngine(
            decoderSource = FakeSyntheticMp3DecoderSource(
                sourceSampleRateHz = 44_100,
                sourceChannels = 2,
                durationMs = 2_000L,
            ),
            minFreeStorageMarginBytes = 1024L,
        )
        val info = engine.inspectLocalFile(context, srcFile).getOrThrow()

        // A: 44.1 kHz Stereo -> 48 kHz Mono 24-bit
        val resMono48 = engine.convertSingleFile(
            context = context,
            input = info,
            config = AudioConversionConfig(
                sampleRate = SampleRateOption.RATE_48000,
                bitDepth = BitDepthOption.PCM_24,
                channels = ChannelOption.MONO,
            ),
            outputDirectory = workDir,
        ).getOrThrow()

        assertTrue(resMono48.validatedWav)
        assertEquals(48_000, resMono48.sampleRateHz)
        assertEquals(24, resMono48.bitDepth)
        assertEquals(1, resMono48.channels)
        assertTrue("Expected ~2000ms duration, got ${resMono48.durationMs}", abs(resMono48.durationMs - 2000L) <= 25L)
        assertTrue(resMono48.outputFile.exists())

        // B: Source Mono 48 kHz -> Target Stereo 44.1 kHz 16-bit
        val monoEngine = Mp3ToWavConversionEngine(
            decoderSource = FakeSyntheticMp3DecoderSource(
                sourceSampleRateHz = 48_000,
                sourceChannels = 1,
                durationMs = 2_000L,
            ),
            minFreeStorageMarginBytes = 1024L,
        )
        val resStereo44 = monoEngine.convertSingleFile(
            context = context,
            input = info.copy(sourceSampleRateHz = 48_000, sourceChannelCount = 1),
            config = AudioConversionConfig(
                sampleRate = SampleRateOption.RATE_44100,
                bitDepth = BitDepthOption.PCM_16,
                channels = ChannelOption.STEREO,
            ),
            outputDirectory = workDir,
        ).getOrThrow()

        assertTrue(resStereo44.validatedWav)
        assertEquals(44_100, resStereo44.sampleRateHz)
        assertEquals(16, resStereo44.bitDepth)
        assertEquals(2, resStereo44.channels)
        assertTrue("Expected ~2000ms duration, got ${resStereo44.durationMs}", abs(resStereo44.durationMs - 2000L) <= 25L)

        // Verify Left == Right channel duplication when upsampling Mono -> Stereo
        val firstFrame = resStereo44.outputFile.inputStream().use { ins ->
            ins.skip(44L)
            ByteArray(4).also { ins.read(it) }
        }
        val buf = ByteBuffer.wrap(firstFrame).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(buf.getShort(0), buf.getShort(2))

        // Source file must remain completely preserved and untouched
        assertTrue(srcFile.exists())
        assertEquals(4096L, srcFile.length())
    }

    @Test
    fun mp3ToWavEngine_streamsLarge30SecondAudioInChunks() = runBlocking {
        val workDir = createTempDir("large_stream")
        val srcFile = createDummyMp3File(workDir, "long_mix.mp3")
        val progressEvents = mutableListOf<Float>()
        val engine = Mp3ToWavConversionEngine(
            decoderSource = FakeSyntheticMp3DecoderSource(
                sourceSampleRateHz = 44_100,
                sourceChannels = 2,
                durationMs = 30_000L,
                chunkDurationMs = 1_000L, // 30 sequential chunks
            ),
            minFreeStorageMarginBytes = 1024L,
        )
        val info = engine.inspectLocalFile(context, srcFile).getOrThrow()
        val record = engine.convertSingleFile(
            context = context,
            input = info,
            config = AudioConversionConfig(
                sampleRate = SampleRateOption.RATE_44100,
                bitDepth = BitDepthOption.PCM_16,
                channels = ChannelOption.STEREO,
            ),
            outputDirectory = workDir,
            onProgress = { frac, _ -> progressEvents.add(frac) },
        ).getOrThrow()

        assertTrue(record.validatedWav)
        assertTrue(progressEvents.size >= 10)
        // 30s * 44100 * 4 bytes + 44 header = ~5.29 MB
        assertTrue("Expected > 5MB streamed output, got ${record.outputSizeBytes}", record.outputSizeBytes > 5_000_000L)
        assertTrue(WavFileValidator.validate(record.outputFile).isValid)
    }

    // -------------------------------------------------------------------------
    // 3. Invalid Inputs, Unsupported Codecs & Insufficient Storage Error Handling
    // -------------------------------------------------------------------------

    @Test
    fun mediaCodecDecoderAndEngine_handleCorruptUnsupportedAndInsufficientStorage() = runBlocking {
        val workDir = createTempDir("error_handling")
        val engine = Mp3ToWavConversionEngine(
            decoderSource = MediaCodecAudioDecoderSource(),
            minFreeStorageMarginBytes = 1024L,
        )

        // Corrupt bytes fed to MediaCodecAudioDecoderSource
        val corruptFile = File(workDir, "corrupt_payload.mp3").apply {
            writeBytes("NOT_A_VALID_MP3_STREAM_00000".toByteArray())
        }
        val inspectCorrupt = engine.inspectLocalFile(context, corruptFile)
        assertTrue(inspectCorrupt.isFailure)
        assertTrue(inspectCorrupt.exceptionOrNull() is AudioConversionException)

        // Empty missing file
        val missingInspect = engine.inspectLocalFile(context, File(workDir, "does_not_exist.mp3"))
        assertTrue(missingInspect.isFailure)

        // Insufficient storage enforcement
        val tightEngine = Mp3ToWavConversionEngine(
            decoderSource = FakeSyntheticMp3DecoderSource(durationMs = 2_000L),
            minFreeStorageMarginBytes = Long.MAX_VALUE / 4L,
        )
        val dummy = createDummyMp3File(workDir, "valid_stub.mp3")
        val info = tightEngine.inspectLocalFile(context, dummy).getOrThrow()
        val storageRes = tightEngine.convertSingleFile(
            context = context,
            input = info,
            config = AudioConversionConfig(),
            outputDirectory = workDir,
        )
        assertTrue(storageRes.isFailure)
        assertTrue(storageRes.exceptionOrNull() is AudioConversionException.InsufficientStorage)

        // Unsupported codec propagation
        val unsupportedEngine = Mp3ToWavConversionEngine(
            decoderSource = object : AudioDecoderSource {
                override suspend fun inspectMetadata(context: Context, input: ImportedAudioFileInfo) =
                    throw AudioConversionException.UnsupportedCodec("Unsupported codec audio/ac4")
                override suspend fun decodeToPcmStream(
                    context: Context,
                    input: ImportedAudioFileInfo,
                    sink: PcmChunkSink,
                    onProgress: (Float) -> Unit,
                ) = throw AudioConversionException.UnsupportedCodec("Unsupported codec audio/ac4")
            },
            minFreeStorageMarginBytes = 1024L,
        )
        val unsupportedInspect = unsupportedEngine.inspectLocalFile(context, dummy)
        assertTrue(unsupportedInspect.exceptionOrNull() is AudioConversionException.UnsupportedCodec)
    }

    // -------------------------------------------------------------------------
    // 4. Batch Processing, Cancellation Cleanup, SAF Export, Room Audit & Sound Lab Flow
    // -------------------------------------------------------------------------

    @Test
    fun viewModel_batchConverts_cancelsCleanly_exportsSaf_auditsRoom_andIntegratesSoundLab() = runBlocking {
        val vm = createTrackedViewModel(
            decoderSource = FakeSyntheticMp3DecoderSource(durationMs = 1_000L, perChunkDelayMs = 15L),
        )
        val collectJob = launch(Dispatchers.Unconfined) { vm.uiState.collect { } }
        try {
            // 1. Export Sound Lab Harmonic Stem and import it into Converter
            vm.selectFrequency(528)
            vm.exportHarmonicWavStem(context, trackSlug = "batch_alpha")
            composeRule.waitUntil(timeoutMillis = 4_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.lastExportedStem != null
            }
            val stem = vm.uiState.value.soundLab.lastExportedStem!!
            vm.importHarmonicStemIntoConverter(context, stem)
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.audioConverter.importedFiles.size == 1
            }

            // 2. Register second file via SAF ContentProvider for batch conversion
            val workDir = createTempDir("saf_provider")
            val mp3Second = createDummyMp3File(workDir, "one_time_second.mp3", bytes = 2048)
            val safOutWav = File(workDir, "exported_master.wav")
            TestAudioDocumentProvider.backingSourceFile = mp3Second
            TestAudioDocumentProvider.backingExportFile = safOutWav
            Robolectric.buildContentProvider(TestAudioDocumentProvider::class.java)
                .create("com.example.test.audioprovider")

            vm.importAudioSafUris(context, listOf(Uri.parse("content://com.example.test.audioprovider/input/one_time_second.mp3")))
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.audioConverter.importedFiles.size == 2
            }

            // Configure 48 kHz, 24-bit, Mono and run Batch Conversion
            vm.updateAudioConverterSampleRate(SampleRateOption.RATE_48000)
            vm.updateAudioConverterBitDepth(BitDepthOption.PCM_24)
            vm.updateAudioConverterChannels(ChannelOption.MONO)
            vm.startBatchAudioConversion(context)

            composeRule.waitUntil(timeoutMillis = 8_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                !vm.uiState.value.soundLab.audioConverter.progress.isConverting &&
                    vm.uiState.value.soundLab.audioConverter.conversionHistory.size >= 2
            }

            val completed = vm.uiState.value.soundLab.audioConverter.conversionHistory
                .filter { it.status == ConversionStatus.COMPLETED }
            assertEquals(2, completed.size)
            assertTrue(completed.all { it.validatedWav && it.sampleRateHz == 48_000 && it.bitDepth == 24 && it.channels == 1 })

            // Verify Room ledger_audit_entries persisted AUDIO_CONVERSION events
            val auditAfterConvert = database.ledgerAuditDao().observeLedgerAuditEntries().first()
            assertTrue(auditAfterConvert.count { it.category == "AUDIO_CONVERSION" && it.status == "COMPLETED" } >= 2)

            // 3. SAF Export WAV and verify file bytes + AUDIO_CONVERSION_EXPORT ledger entry
            val firstRecord = completed.first()
            vm.exportConvertedWavToSafUri(
                context = context,
                record = firstRecord,
                destinationUri = Uri.parse("content://com.example.test.audioprovider/export/out.wav"),
            )
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val entries = runBlocking { database.ledgerAuditDao().observeLedgerAuditEntries().first() }
                safOutWav.exists() &&
                    safOutWav.length() == firstRecord.outputSizeBytes &&
                    entries.any { it.category == "AUDIO_CONVERSION_EXPORT" && it.status == "EXPORTED" }
            }
            assertTrue(WavFileValidator.validate(safOutWav).isValid)

            val auditAfterExport = database.ledgerAuditDao().observeLedgerAuditEntries().first()
            assertTrue(auditAfterExport.any { it.category == "AUDIO_CONVERSION_EXPORT" && it.status == "EXPORTED" })

            // 4. AnikaOperatorTools Royalty Split & Suno Release Audit downstream wiring
            vm.computeConvertedWavRoyaltySplit(firstRecord)
            assertTrue(
                vm.uiState.value.soundLab.audioConverter.lastRoyaltySummary.orEmpty()
                    .contains("AnikaOperatorTools Split"),
            )
            vm.sendConvertedWavToSunoAudit(firstRecord)
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.lastSunoAuditResult != null
            }
            assertEquals(SoundLabSection.FREQUENCY_LAB, vm.uiState.value.soundLab.activeSection)
            assertNotNull(vm.uiState.value.soundLab.lastSunoAuditResult)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun viewModel_cancelConversion_removesPartialTempFile_andLogsCancelledAudit() = runBlocking {
        val slowDecoder = FakeSyntheticMp3DecoderSource(
            durationMs = 5_000L,
            chunkDurationMs = 250L,
            perChunkDelayMs = 80L,
        )
        val vm = createTrackedViewModel(decoderSource = slowDecoder)
        val collectJob = launch(Dispatchers.Unconfined) { vm.uiState.collect { } }
        try {
            val outDir = File(context.filesDir, "anika_converted_wav")
            outDir.deleteRecursively()

            val srcDir = createTempDir("cancel_src")
            val mp3 = createDummyMp3File(srcDir, "cancel_track.mp3")
            val engine = Mp3ToWavConversionEngine(slowDecoder, 1024L)
            val info = engine.inspectLocalFile(context, mp3).getOrThrow()

            // Enqueue via SoundLab stem helper or direct import: use SAF provider
            TestAudioDocumentProvider.backingSourceFile = mp3
            Robolectric.buildContentProvider(TestAudioDocumentProvider::class.java)
                .create("com.example.test.cancelprovider")
            vm.importAudioSafUris(context, listOf(Uri.parse("content://com.example.test.cancelprovider/input/cancel_track.mp3")))
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.audioConverter.importedFiles.isNotEmpty()
            }

            vm.startBatchAudioConversion(context)
            delay(150L)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.cancelAudioConversion()

            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                !vm.uiState.value.soundLab.audioConverter.progress.isConverting &&
                    vm.uiState.value.soundLab.audioConverter.conversionHistory.any { it.status == ConversionStatus.CANCELLED }
            }

            val tmpFilesLeft = outDir.listFiles()?.filter { it.name.endsWith(".tmp") }.orEmpty()
            assertTrue("Expected no partial .tmp files remaining after cancellation", tmpFilesLeft.isEmpty())
            assertTrue("Source file must stay untouched", mp3.exists())
            assertTrue(info.sizeBytes == mp3.length())
        } finally {
            collectJob.cancel()
        }
    }

    // -------------------------------------------------------------------------
    // 5. EngineeringLabScreen & AudioConverterScreen Compose UI Acceptance Tests
    // -------------------------------------------------------------------------

    @Test
    fun engineeringLabScreen_displaysAllRegisteredToolCards_andTriggersExecution() {
        val infraState = mutableStateOf(AnikaToolsInfraUiState())
        val triggeredTools = mutableListOf<String>()

        composeRule.setContent {
            AnikaTheme {
                EngineeringLabScreen(
                    state = infraState.value,
                    onTriggerTool = { toolId ->
                        triggeredTools.add(toolId)
                        infraState.value = infraState.value.copy(
                            agentTools = infraState.value.agentTools.map {
                                if (it.id == toolId) it.copy(lastRunSummary = "Executed $toolId") else it
                            },
                            statusBanner = "Triggered $toolId",
                        )
                    },
                    onToggleTool = { toolId ->
                        infraState.value = infraState.value.copy(
                            agentTools = infraState.value.agentTools.map {
                                if (it.id == toolId) it.copy(isEnabled = !it.isEnabled) else it
                            },
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithTag("engineering_lab_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("eng_lab_header_card").assertIsDisplayed()

        // Scroll to MP3-to-WAV converter tool card and trigger it
        composeRule.onNodeWithTag("engineering_lab_screen")
            .performScrollToNode(hasTestTag("eng_lab_tool_card_tool_mp3_to_wav_converter"))
        composeRule.onNodeWithTag("eng_lab_status_tool_mp3_to_wav_converter").assertIsDisplayed()
        composeRule.onNodeWithTag("eng_lab_tier_tool_mp3_to_wav_converter").assertIsDisplayed()
        composeRule.onNodeWithTag("eng_lab_trigger_tool_mp3_to_wav_converter")
            .assertIsEnabled()
            .performClick()

        assertTrue(triggeredTools.contains("tool_mp3_to_wav_converter"))

        // Pausing the tool disables its Trigger button cleanly
        composeRule.onNodeWithTag("eng_lab_toggle_tool_mp3_to_wav_converter").performClick()
        composeRule.onNodeWithTag("eng_lab_trigger_tool_mp3_to_wav_converter").assertIsNotEnabled()
    }

    @Test
    fun soundLabAudioConverterUi_configuresOptions_showsProgressCancel_previewAndHistory() {
        val dummyFile = ImportedAudioFileInfo(
            id = "imp-ui-01",
            localFilePath = "/tmp/studio_mix.mp3",
            displayName = "studio_mix.mp3",
            mimeType = "audio/mpeg",
            sizeBytes = 1_240_000L,
            durationMs = 185_000L,
            sourceSampleRateHz = 44_100,
            sourceChannelCount = 2,
            codecMime = "audio/mpeg",
        )
        val completedRecord = AudioConversionRecord(
            id = "wav-ui-01",
            sourceFileName = "studio_mix.mp3",
            outputFileName = "studio_mix_48000hz_24bit_mono.wav",
            outputFilePath = "/tmp/studio_mix_48000hz_24bit_mono.wav",
            sampleRateHz = 48_000,
            bitDepth = 24,
            channels = 1,
            durationMs = 185_000L,
            outputSizeBytes = 26_640_044L,
            status = ConversionStatus.COMPLETED,
            validatedWav = true,
            timestampUtc = "2026-12-05T00:00:00Z",
            auditTxId = "anika-wav-ui-test",
        )

        val soundLabState = mutableStateOf(
            SoundLabState(
                activeSection = SoundLabSection.AUDIO_CONVERTER,
                audioConverter = AudioConverterUiState(
                    importedFiles = listOf(dummyFile),
                    conversionHistory = listOf(completedRecord),
                ),
            ),
        )
        var convertClicked = false
        var cancelClicked = false
        var royaltyClicked = false

        composeRule.setContent {
            AnikaTheme {
                SoundLabScreen(
                    soundLab = soundLabState.value,
                    onSelectFrequency = {},
                    onTogglePulse = {},
                    onTogglePlayback = {},
                    onOpenUrl = {},
                    onSelectSoundSection = { sec ->
                        soundLabState.value = soundLabState.value.copy(activeSection = sec)
                    },
                    onSelectAudioSampleRate = { rate ->
                        val conv = soundLabState.value.audioConverter
                        soundLabState.value = soundLabState.value.copy(
                            audioConverter = conv.copy(config = conv.config.copy(sampleRate = rate)),
                        )
                    },
                    onSelectAudioBitDepth = { depth ->
                        val conv = soundLabState.value.audioConverter
                        soundLabState.value = soundLabState.value.copy(
                            audioConverter = conv.copy(config = conv.config.copy(bitDepth = depth)),
                        )
                    },
                    onSelectAudioChannels = { ch ->
                        val conv = soundLabState.value.audioConverter
                        soundLabState.value = soundLabState.value.copy(
                            audioConverter = conv.copy(config = conv.config.copy(channels = ch)),
                        )
                    },
                    onStartAudioConversion = {
                        convertClicked = true
                        val conv = soundLabState.value.audioConverter
                        soundLabState.value = soundLabState.value.copy(
                            audioConverter = conv.copy(
                                progress = ConversionProgressState(
                                    isConverting = true,
                                    currentFileIndex = 1,
                                    totalFiles = 1,
                                    currentFileName = "studio_mix.mp3",
                                    progressFraction = 0.55f,
                                    stageLabel = "Streaming PCM -> WAV (55%)",
                                ),
                            ),
                        )
                    },
                    onCancelAudioConversion = {
                        cancelClicked = true
                        val conv = soundLabState.value.audioConverter
                        soundLabState.value = soundLabState.value.copy(
                            audioConverter = conv.copy(progress = ConversionProgressState(isConverting = false)),
                        )
                    },
                    onComputeConvertedWavRoyaltySplit = {
                        royaltyClicked = true
                    },
                )
            }
        }

        composeRule.onNodeWithTag("sound_tab_FREQUENCY_LAB").assertIsDisplayed()
        composeRule.onNodeWithTag("sound_tab_AUDIO_CONVERTER").assertIsDisplayed()
        composeRule.onNodeWithTag("imported_file_imp-ui-01").assertIsDisplayed()

        // Scroll to configuration chips and select 48 kHz / 24-bit / Mono
        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("sample_rate_48000_chip"))
        composeRule.onNodeWithTag("sample_rate_48000_chip").performClick()
        composeRule.onNodeWithTag("bit_depth_24_chip").performClick()
        composeRule.onNodeWithTag("channel_mono_chip").performClick()

        val updatedCfg = soundLabState.value.audioConverter.config
        assertEquals(SampleRateOption.RATE_48000, updatedCfg.sampleRate)
        assertEquals(BitDepthOption.PCM_24, updatedCfg.bitDepth)
        assertEquals(ChannelOption.MONO, updatedCfg.channels)

        // Start conversion -> verify progress bar + cancel button -> click Cancel
        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("convert_audio_btn"))
        composeRule.onNodeWithTag("convert_audio_btn").performClick()
        assertTrue(convertClicked)

        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("conversion_progress_bar"))
        composeRule.onNodeWithTag("conversion_progress_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("cancel_conversion_btn"))
        composeRule.onNodeWithTag("cancel_conversion_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(cancelClicked)
        assertFalse(soundLabState.value.audioConverter.progress.isConverting)

        // Verify Latest Output preview/export + Conversion History card
        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("preview_wav_btn"))
        composeRule.onNodeWithTag("preview_wav_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("export_converted_wav_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("audio_converter_screen")
            .performScrollToNode(hasTestTag("royalty_history_wav-ui-01"))
        composeRule.onNodeWithTag("royalty_history_wav-ui-01").performClick()
        assertTrue(royaltyClicked)
        composeRule.onNodeWithTag("conversion_history_wav-ui-01").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("studio_mix_48000hz_24bit_mono.wav")
                .fetchSemanticsNodes().isNotEmpty(),
        )
    }
}

private class FakeSyntheticMp3DecoderSource(
    private val sourceSampleRateHz: Int = 44_100,
    private val sourceChannels: Int = 2,
    private val durationMs: Long = 1_000L,
    private val chunkDurationMs: Long = 200L,
    private val perChunkDelayMs: Long = 0L,
) : AudioDecoderSource {

    override suspend fun inspectMetadata(
        context: Context,
        input: ImportedAudioFileInfo,
    ): DecodedAudioMetadata = DecodedAudioMetadata(
        mimeType = "audio/mpeg",
        sampleRateHz = sourceSampleRateHz,
        channelCount = sourceChannels,
        durationMs = durationMs,
    )

    override suspend fun decodeToPcmStream(
        context: Context,
        input: ImportedAudioFileInfo,
        sink: PcmChunkSink,
        onProgress: (Float) -> Unit,
    ) {
        sink.onFormatDetermined(sourceSampleRateHz, sourceChannels)
        val totalFrames = ((sourceSampleRateHz.toLong() * durationMs) / 1000L).toInt().coerceAtLeast(1)
        val framesPerChunk = ((sourceSampleRateHz.toLong() * chunkDurationMs) / 1000L).toInt().coerceAtLeast(256)
        var emittedFrames = 0
        var phaseIdx = 0

        while (emittedFrames < totalFrames) {
            coroutineContext.ensureActive()
            if (perChunkDelayMs > 0L) {
                delay(perChunkDelayMs)
            }
            val chunkFrames = minOf(framesPerChunk, totalFrames - emittedFrames)
            val samples = ShortArray(chunkFrames * sourceChannels)
            for (f in 0 until chunkFrames) {
                val sampleVal = (sin(2.0 * Math.PI * 432.0 * (phaseIdx++) / sourceSampleRateHz) * 14_000.0)
                    .toInt()
                    .toShort()
                val base = f * sourceChannels
                for (ch in 0 until sourceChannels) {
                    samples[base + ch] = sampleVal
                }
            }
            val ptsUs = (emittedFrames.toLong() * 1_000_000L) / sourceSampleRateHz.toLong()
            sink.onPcm16Chunk(samples, samples.size, ptsUs)
            emittedFrames += chunkFrames
            onProgress((emittedFrames.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f))
        }
    }
}

class TestAudioDocumentProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(cols)
        val file = backingSourceFile
        val row = Array<Any?>(cols.size) { i ->
            when (cols[i]) {
                OpenableColumns.DISPLAY_NAME -> file?.name ?: uri.lastPathSegment ?: "audio.mp3"
                OpenableColumns.SIZE -> file?.length() ?: 0L
                else -> null
            }
        }
        cursor.addRow(row)
        return cursor
    }

    override fun getType(uri: Uri): String = "audio/mpeg"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val target = if (mode.contains("w")) {
            backingExportFile ?: error("No export target configured")
        } else {
            backingSourceFile ?: error("No source file configured")
        }
        val pfdMode = if (mode.contains("w")) {
            ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_TRUNCATE
        } else {
            ParcelFileDescriptor.MODE_READ_ONLY
        }
        return ParcelFileDescriptor.open(target, pfdMode)
    }

    companion object {
        var backingSourceFile: File? = null
        var backingExportFile: File? = null
    }
}
