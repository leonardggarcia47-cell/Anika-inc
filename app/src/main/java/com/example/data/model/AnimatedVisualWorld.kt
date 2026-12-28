package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class WorldMediaType(val label: String, val badge: String) {
    ANIMATED_GIF("Animated GIF", "GIF"),
    ANIMATED_WEBP("Kinetic WebP", "WEBP"),
    KEYFRAME_RENDER("Keyframe Concept", "RENDER"),
}

enum class VisualWorldFilter(val label: String) {
    ALL("All Realms"),
    ANIMATED_GIFS("Animated GIFs"),
    KEYFRAMES("Keyframes"),
    FREQ_432HZ("432 Hz Spires"),
    FREQ_528HZ("528 Hz Healing"),
}

enum class VisualWorldGridLayoutMode(val label: String, val iconName: String) {
    ADAPTIVE_GRID("Adaptive Grid", "grid_view"),
    TWO_COLUMN("2-Column Focus", "view_column"),
    CINEMATIC_HERO("Cinematic Hero", "featured_play_list"),
}

data class AnimatedVisualWorld(
    val id: String,
    val title: String,
    val arcLabel: String,
    val synopsis: String,
    val harmonicFrequency: String,
    val solfeggioBenefit: String,
    val mediaType: WorldMediaType,
    val firebaseStorageUrl: String,
    val firebaseStoragePath: String,
    val fallbackGradient: List<Long>,
    val aspectRatio: Float = 1.0f,
    val durationSec: Int = 8,
    val resolution: String = "1080×1080",
    val baseVaultProof: String = "0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55",
    val fileSizeBytes: Long = 2_450_000L,
    val bpm: Int = 92,
    val tags: List<String> = listOf("Animation", "Base IP", "Solfeggio"),
) {
    val formattedFileSize: String
        get() = "${"%.1f".format(fileSizeBytes / 1_048_576.0)} MB"
}

data class FirebaseStorageCdnStatus(
    val bucketName: String = "anika-inc-unified.appspot.com",
    val isConnected: Boolean = true,
    val remoteAssetCount: Int = 6,
    val cachedAssetBytes: Long = 18_420_000L,
    val averageLatencyMs: Long = 38L,
    val lastVerifiedUtc: String = "Live CDN Active",
)

data class VisualWorldsUiState(
    val worlds: List<AnimatedVisualWorld> = defaultVisualWorlds(),
    val activeFilter: VisualWorldFilter = VisualWorldFilter.ALL,
    val layoutMode: VisualWorldGridLayoutMode = VisualWorldGridLayoutMode.ADAPTIVE_GRID,
    val selectedWorld: AnimatedVisualWorld? = null,
    val isPlaying: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val tunedFrequency: String? = null,
    val cdnStatus: FirebaseStorageCdnStatus = FirebaseStorageCdnStatus(),
    val isSyncingCdn: Boolean = false,
    val syncNotice: String? = null,
    val refreshNonce: Int = 0,
) {
    val filteredWorlds: List<AnimatedVisualWorld>
        get() = worlds.filter { world ->
            val matchesFilter = when (activeFilter) {
                VisualWorldFilter.ALL -> true
                VisualWorldFilter.ANIMATED_GIFS -> world.mediaType == WorldMediaType.ANIMATED_GIF
                VisualWorldFilter.KEYFRAMES -> world.mediaType == WorldMediaType.KEYFRAME_RENDER
                VisualWorldFilter.FREQ_432HZ -> world.harmonicFrequency.contains("432")
                VisualWorldFilter.FREQ_528HZ -> world.harmonicFrequency.contains("528")
            }
            val matchesFrequencyTuning = tunedFrequency == null || world.harmonicFrequency == tunedFrequency
            matchesFilter && matchesFrequencyTuning
        }

    companion object {
        fun defaultVisualWorlds(): List<AnimatedVisualWorld> = listOf(
            AnimatedVisualWorld(
                id = "citadel_432hz",
                title = "The Resonance Citadel",
                arcLabel = "Arc I • Celestial Orbital Spire",
                synopsis = "A floating acoustic sanctuary suspended above an obsidian sea, where 432 Hz standing sound waves crystallize monumental architecture.",
                harmonicFrequency = "432 Hz",
                solfeggioBenefit = "Natural Harmonic Resonance & Deep Cognitive Focus",
                mediaType = WorldMediaType.ANIMATED_GIF,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Fcitadel_orbital_432hz.gif?alt=media",
                firebaseStoragePath = "visual_worlds/citadel_orbital_432hz.gif",
                fallbackGradient = listOf(0xFF0F1E2EL, 0xFF0B6E5DL, 0xFF2EC4A6L),
                aspectRatio = 1.0f,
                durationSec = 8,
                resolution = "1080×1080",
                fileSizeBytes = 3_420_000L,
                bpm = 92,
                tags = listOf("Citadel", "432Hz", "Looping Spire", "Orbital"),
            ),
            AnimatedVisualWorld(
                id = "codex_autonomous_anika",
                title = "Anika Character Codex: Autonomous Keyframe",
                arcLabel = "Original Character Series • Frame 01",
                synopsis = "Kinetic silhouettes and luminous cyber-mythic robes pulsating to 92 BPM basslines, defining the autonomous protagonist of Anika Inc.",
                harmonicFrequency = "528 Hz",
                solfeggioBenefit = "Cellular Transformation & Creative Breakthrough",
                mediaType = WorldMediaType.ANIMATED_GIF,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Fanika_codex_autonomous.gif?alt=media",
                firebaseStoragePath = "visual_worlds/anika_codex_autonomous.gif",
                fallbackGradient = listOf(0xFF2A163CL, 0xFF7C3AEDL, 0xFFA78BFAL),
                aspectRatio = 0.85f,
                durationSec = 6,
                resolution = "1080×1350",
                fileSizeBytes = 4_150_000L,
                bpm = 92,
                tags = listOf("Protagonist", "Character Codex", "Kinetic", "528Hz"),
            ),
            AnimatedVisualWorld(
                id = "emerald_frequency_drift",
                title = "Frequency Drift: Emerald Soundscape",
                arcLabel = "Arc II • Spatial Nebula Drift",
                synopsis = "Cross-media spatial storytelling navigating deep green crystalline valleys where 528 Hz transformation tones guide wandering explorers.",
                harmonicFrequency = "528 Hz",
                solfeggioBenefit = "DNA Harmonic Restoration & Clarity",
                mediaType = WorldMediaType.ANIMATED_GIF,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Femerald_frequency_drift.gif?alt=media",
                firebaseStoragePath = "visual_worlds/emerald_frequency_drift.gif",
                fallbackGradient = listOf(0xFF0A2E24L, 0xFF059669L, 0xFF34D399L),
                aspectRatio = 1.33f,
                durationSec = 10,
                resolution = "1440×1080",
                fileSizeBytes = 5_210_000L,
                bpm = 92,
                tags = listOf("Emerald Drift", "Nebula", "528Hz", "Spatial"),
            ),
            AnimatedVisualWorld(
                id = "chrono_acoustic_temple",
                title = "Chrono-Synthesizer Temple",
                arcLabel = "Arc III • Celestial Sound Relics",
                synopsis = "An ancient mechanical organ carved into a celestial asteroid, synchronizing galactic orbital periods with 639 Hz relationship harmonics.",
                harmonicFrequency = "639 Hz",
                solfeggioBenefit = "Interpersonal Harmony & Unified Consciousness",
                mediaType = WorldMediaType.ANIMATED_GIF,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Fchrono_acoustic_temple.gif?alt=media",
                firebaseStoragePath = "visual_worlds/chrono_acoustic_temple.gif",
                fallbackGradient = listOf(0xFF1E1B4BL, 0xFF4338CAL, 0xFF818CF8L),
                aspectRatio = 1.0f,
                durationSec = 12,
                resolution = "1080×1080",
                fileSizeBytes = 3_890_000L,
                bpm = 92,
                tags = listOf("Temple", "639Hz", "Orbital Organ", "Relic"),
            ),
            AnimatedVisualWorld(
                id = "obsidian_neon_coast",
                title = "Obsidian Neon Coastline",
                arcLabel = "Arc IV • Cyber-Mythic Shore",
                synopsis = "Volcanic glass shores meeting an emerald bioluminescent ocean under dual moons, echoing low-frequency 432 Hz bass reflections.",
                harmonicFrequency = "432 Hz",
                solfeggioBenefit = "Inner Stillness & Harmonic Alignment",
                mediaType = WorldMediaType.KEYFRAME_RENDER,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Fobsidian_neon_coast.webp?alt=media",
                firebaseStoragePath = "visual_worlds/obsidian_neon_coast.webp",
                fallbackGradient = listOf(0xFF090D16L, 0xFF1E293BL, 0xFF38BDF8L),
                aspectRatio = 1.77f,
                durationSec = 0,
                resolution = "1920×1080",
                fileSizeBytes = 1_820_000L,
                bpm = 92,
                tags = listOf("Coastline", "Keyframe", "432Hz", "Obsidian"),
            ),
            AnimatedVisualWorld(
                id = "solfeggio_crown_gate",
                title = "Solfeggio 963 Hz Crown Gateway",
                arcLabel = "Arc V • Higher Dimension Portal",
                synopsis = "A prismatic torus gate rotating in zero gravity, vibrating at 963 Hz pure tone frequency to awaken visionary memory.",
                harmonicFrequency = "963 Hz",
                solfeggioBenefit = "Awakening Cosmic Order & Spiritual Vision",
                mediaType = WorldMediaType.ANIMATED_GIF,
                firebaseStorageUrl = "https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2Fsolfeggio_crown_gate.gif?alt=media",
                firebaseStoragePath = "visual_worlds/solfeggio_crown_gate.gif",
                fallbackGradient = listOf(0xFF3B0764L, 0xFF9333EAL, 0xFFE879F9L),
                aspectRatio = 1.0f,
                durationSec = 8,
                resolution = "1080×1080",
                fileSizeBytes = 4_700_000L,
                bpm = 92,
                tags = listOf("Portal", "963Hz", "Prismatic", "Crown Gate"),
            ),
        )
    }
}
