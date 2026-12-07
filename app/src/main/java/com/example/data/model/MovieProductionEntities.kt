package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "movie_projects")
data class MovieProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val genre: String, // e.g. Sci-Fi, Corporate Drama, Animated Epic
    val logline: String,
    val synopsis: String,
    val directorAgent: String, // e.g. Meta Muse, ChatGPT Agent, Gemini
    val status: String, // DEVELOPMENT, PRE_PRODUCTION, PRODUCTION, POST_PRODUCTION, RELEASED
    val targetReleaseDate: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "screenplay_acts")
data class ScreenplayActEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val actNumber: Int, // 1, 2, 3
    val actTitle: String,
    val actContent: String,
    val wordCount: Int,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "character_records")
data class CharacterRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val characterName: String,
    val roleType: String, // PROTAGONIST, ANTAGONIST, SUPPORTING, EXTRA
    val castActor: String, // AI Avatar or Human Cast
    val description: String,
    val backstory: String,
    val notes: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "location_records")
data class LocationRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val locationName: String,
    val setType: String, // INT, EXT, STUDIO, VIRTUAL
    val requirements: String,
    val estimatedCost: Double,
    val status: String, // SCOUTED, SECURED, VIRTUAL_RENDERED
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "production_schedules")
data class ProductionScheduleEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val phaseName: String, // Pre-Production, Principal Photography, VFX Render, Sound Mixing, Final Delivery
    val scheduledDate: String,
    val assignedAgentOrCrew: String,
    val notes: String,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "shot_breakdowns")
data class ShotBreakdownEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val cameraAngle: String, // Wide, Medium, Close-Up, Tracking, Drone
    val lens: String, // e.g. 35mm, 50mm, 85mm anamorphic
    val description: String,
    val estimatedDurationSec: Int,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "sound_plans")
data class SoundPlanEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val cueNumber: Int,
    val cueTitle: String,
    val audioType: String, // SCORE, SFX, DIALOGUE, ATMOS
    val frequencyHzBpm: String, // e.g. 432 Hz / 120 BPM
    val description: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "production_jobs")
data class ProductionJobEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val jobType: String, // RENDER_VIDEO, RENDER_SFX, COMPILE_SCREENPLAY, DEPLOY_ASSET
    val jobStatus: String, // PENDING, RENDERING, COMPLETED, FAILED
    val progressPercent: Int,
    val outputUri: String?,
    val errorDetails: String?,
    val createdAtEpochMs: Long,
)
