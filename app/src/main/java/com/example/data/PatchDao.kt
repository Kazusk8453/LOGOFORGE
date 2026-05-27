package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PatchDao {
    @Query("SELECT * FROM saved_patches ORDER BY createdAt DESC")
    fun getAllPatches(): Flow<List<PatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatch(patch: PatchEntity)

    @Delete
    suspend fun deletePatch(patch: PatchEntity)
}
