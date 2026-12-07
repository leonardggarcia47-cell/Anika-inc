package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CharacterRecordEntity
import com.example.data.model.LocationRecordEntity
import com.example.data.model.MovieProjectEntity
import com.example.data.model.ProductionJobEntity
import com.example.data.model.ProductionScheduleEntity
import com.example.data.model.ScreenplayActEntity
import com.example.data.model.ShotBreakdownEntity
import com.example.data.model.SoundPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieStudioDao {

    @Query("SELECT * FROM movie_projects ORDER BY createdAtEpochMs DESC")
    fun observeProjects(): Flow<List<MovieProjectEntity>>

    @Query("SELECT * FROM movie_projects")
    suspend fun getProjectsOnce(): List<MovieProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: MovieProjectEntity)

    @Query("SELECT * FROM screenplay_acts WHERE projectId = :projectId ORDER BY actNumber ASC")
    fun observeActsForProject(projectId: String): Flow<List<ScreenplayActEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAct(act: ScreenplayActEntity)

    @Query("SELECT * FROM character_records WHERE projectId = :projectId")
    fun observeCharactersForProject(projectId: String): Flow<List<CharacterRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(character: CharacterRecordEntity)

    @Query("SELECT * FROM location_records WHERE projectId = :projectId")
    fun observeLocationsForProject(projectId: String): Flow<List<LocationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: LocationRecordEntity)

    @Query("SELECT * FROM production_schedules WHERE projectId = :projectId")
    fun observeSchedulesForProject(projectId: String): Flow<List<ProductionScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: ProductionScheduleEntity)

    @Query("SELECT * FROM shot_breakdowns WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    fun observeShotsForProject(projectId: String): Flow<List<ShotBreakdownEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShot(shot: ShotBreakdownEntity)

    @Query("SELECT * FROM sound_plans WHERE projectId = :projectId ORDER BY cueNumber ASC")
    fun observeSoundPlansForProject(projectId: String): Flow<List<SoundPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoundPlan(soundPlan: SoundPlanEntity)

    @Query("SELECT * FROM production_jobs WHERE projectId = :projectId ORDER BY createdAtEpochMs DESC")
    fun observeJobsForProject(projectId: String): Flow<List<ProductionJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: ProductionJobEntity)
}
