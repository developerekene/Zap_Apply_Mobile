package com.devekene.zapapply.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ZapApplyDao {
    @Query("SELECT * FROM master_profile WHERE id = 1")
    fun observeMasterProfile(): Flow<MasterProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMasterProfile(entity: MasterProfileEntity)

    @Query("DELETE FROM master_profile")
    suspend fun clearMasterProfile()

    @Query("SELECT * FROM tracked_applications ORDER BY updatedAt DESC")
    fun observeTrackedApplications(): Flow<List<TrackedApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackedApplication(entity: TrackedApplicationEntity)

    @Query("UPDATE tracked_applications SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateApplicationStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tracked_applications SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateApplicationNotes(id: String, notes: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM tracked_applications WHERE id = :id")
    suspend fun deleteTrackedApplication(id: String)
}
