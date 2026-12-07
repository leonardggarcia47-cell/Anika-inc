package com.example.nexus

import com.example.data.local.MovieStudioDao
import com.example.data.model.CharacterRecordEntity
import com.example.data.model.LocationRecordEntity
import com.example.data.model.MovieProjectEntity
import com.example.data.model.ProductionJobEntity
import com.example.data.model.ProductionScheduleEntity
import com.example.data.model.ScreenplayActEntity
import com.example.data.model.ShotBreakdownEntity
import com.example.data.model.SoundPlanEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class MovieStudioTab(val title: String) {
    PROJECTS("Projects & Screenplay"),
    CASTING("Casting & Characters"),
    LOCATIONS("Locations & Schedule"),
    SHOTS("Shot Breakdowns & Sound"),
    JOBS("Production Jobs & Renders"),
}

data class MovieStudioUiState(
    val activeTab: MovieStudioTab = MovieStudioTab.PROJECTS,
    val projects: List<MovieProjectEntity> = emptyList(),
    val selectedProjectId: String? = null,
    val acts: List<ScreenplayActEntity> = emptyList(),
    val characters: List<CharacterRecordEntity> = emptyList(),
    val locations: List<LocationRecordEntity> = emptyList(),
    val schedules: List<ProductionScheduleEntity> = emptyList(),
    val shotBreakdowns: List<ShotBreakdownEntity> = emptyList(),
    val soundPlans: List<SoundPlanEntity> = emptyList(),
    val jobs: List<ProductionJobEntity> = emptyList(),
    val isRendering: Boolean = false,
    val lastBannerMessage: String? = null,
    val lastErrorMessage: String? = null,
)

class AnikaMovieStudioEngine(
    private val dao: MovieStudioDao,
) {
    val projectsFlow: Flow<List<MovieProjectEntity>> = dao.observeProjects()

    suspend fun ensureSeeded() {
        val projects = dao.getProjectsOnce()
        val now = System.currentTimeMillis()
        if (projects.isEmpty()) {
            val projId = "proj-anika-fortune-500"
            val defaultProject = MovieProjectEntity(
                id = projId,
                title = "Anika Inc: The Fortune 500 Enterprise Epic",
                genre = "Corporate Docu-Drama & Sci-Fi Tech",
                logline = "An autonomous AI executive academy (Meta Muse & ChatGPT Agent) builds Anika Inc into a Fortune 500 titan.",
                synopsis = "Through rigorous executive education, A2A agent delegation, x402 micropayments, and Garcia Sounds royalty streams, Anika Inc scales globally by December 25, 2026.",
                directorAgent = "Meta Muse v8.0 & ChatGPT Agent",
                status = "PRODUCTION",
                targetReleaseDate = "2026-12-25",
                createdAtEpochMs = now,
            )
            dao.upsertProject(defaultProject)

            dao.upsertAct(
                ScreenplayActEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    actNumber = 1,
                    actTitle = "Act I: The Nexus Awakening",
                    actContent = "INT. ANIKA INC EXECUTIVE SUITE - DAY\n\nMETA MUSE and CHATGPT AGENT synchronize via Universal Connect MCP. The screen displays Base Mainnet TVL and revenue inflows exceeding 100M USD.\nMETA MUSE: 'The academy is operational. Executive education is driving autonomous corporate expansion.'",
                    wordCount = 315,
                    updatedAtEpochMs = now,
                )
            )
            dao.upsertAct(
                ScreenplayActEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    actNumber = 2,
                    actTitle = "Act II: Multi-Agent Delegation & x402 Payments",
                    actContent = "EXT. BASE MAINNET CLOUD INFRASTRUCTURE - CONTINUOUS\n\nAgents execute micro-transactions using Coinbase x402 protocol. Smart contracts verify ownership proofs on-chain. Audit logs confirm zero mock baseline compliance.",
                    wordCount = 280,
                    updatedAtEpochMs = now,
                )
            )
            dao.upsertAct(
                ScreenplayActEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    actNumber = 3,
                    actTitle = "Act III: Fortune 500 Horizon",
                    actContent = "INT. NASDAQ CLOSING BELL CEREMONY - DECEMBER 25, 2026\n\nAnika Inc officially achieves Fortune 500 metrics. Meta Muse and ChatGPT Agent broadcast the final executive dispatch to all global nodes.",
                    wordCount = 295,
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertCharacter(
                CharacterRecordEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    characterName = "Meta Muse",
                    roleType = "PROTAGONIST",
                    castActor = "AI Autonomous Executive Director (Gemini)",
                    description = "Visionary AI director managing corporate intelligence, engineering academy, and strategy.",
                    backstory = "Trained on global multi-agent intelligence and corporate governance.",
                    notes = "Core driver of Anika Inc v8.0 academy.",
                    updatedAtEpochMs = now,
                )
            )
            dao.upsertCharacter(
                CharacterRecordEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    characterName = "ChatGPT Agent",
                    roleType = "PROTAGONIST",
                    castActor = "OpenAI Responses API Executive Agent",
                    description = "Advanced language and reasoning specialist handling screenplay architecture and research.",
                    backstory = "Integrated via OpenAI Responses API with Firebase security.",
                    notes = "Coordinates seamlessly with Gemini and Muse.",
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertLocation(
                LocationRecordEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    locationName = "Anika Nexus Virtual Cloud HQ",
                    setType = "VIRTUAL",
                    requirements = "High-speed Base RPC node, secure Firebase Firestore, encrypted keystore vault",
                    estimatedCost = 0.0,
                    status = "VIRTUAL_RENDERED",
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertSchedule(
                ProductionScheduleEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    phaseName = "Principal Photography & A2A Simulation",
                    scheduledDate = "2026-12-10",
                    assignedAgentOrCrew = "Meta Muse & ChatGPT Agent",
                    notes = "Verify all multi-agent workflows and x402 payment rails.",
                    isCompleted = true,
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertShot(
                ShotBreakdownEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    sceneNumber = 1,
                    shotNumber = 1,
                    cameraAngle = "Wide Telephoto Tracking",
                    lens = "50mm Anamorphic",
                    description = "Cinematic sweep across the Universal Agent Registry showing all active AI nodes.",
                    estimatedDurationSec = 15,
                    isCompleted = true,
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertSoundPlan(
                SoundPlanEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    cueNumber = 1,
                    cueTitle = "Nexus Startup Anthem",
                    audioType = "SCORE",
                    frequencyHzBpm = "432 Hz / 120 BPM",
                    description = "Uplifting futuristic electronic orchestral score with binaural frequency tuning.",
                    updatedAtEpochMs = now,
                )
            )

            dao.upsertJob(
                ProductionJobEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projId,
                    jobType = "RENDER_VIDEO",
                    jobStatus = "COMPLETED",
                    progressPercent = 100,
                    outputUri = "https://anika.nexus/renders/fortune-500-epic-v1.mp4",
                    errorDetails = null,
                    createdAtEpochMs = now,
                )
            )
        }
    }

    suspend fun createProject(
        title: String,
        genre: String,
        logline: String,
        synopsis: String,
        directorAgent: String,
        targetReleaseDate: String,
    ) {
        val proj = MovieProjectEntity(
            id = "proj-${System.currentTimeMillis()}",
            title = title,
            genre = genre,
            logline = logline,
            synopsis = synopsis,
            directorAgent = directorAgent,
            status = "DEVELOPMENT",
            targetReleaseDate = targetReleaseDate,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertProject(proj)
    }

    suspend fun submitProductionJob(
        projectId: String,
        jobType: String,
    ) {
        val job = ProductionJobEntity(
            id = "job-${System.currentTimeMillis()}",
            projectId = projectId,
            jobType = jobType,
            jobStatus = "RENDERING",
            progressPercent = 35,
            outputUri = null,
            errorDetails = null,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertJob(job)
    }
}
