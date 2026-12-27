package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioHistoryDao {
    @Query("SELECT * FROM audio_history ORDER BY createdAt DESC")
    fun observeHistory(): Flow<List<AudioHistoryEntity>>

    @Query("SELECT audioPath FROM audio_history")
    suspend fun getAllAudioPaths(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AudioHistoryEntity): Long

    @Query("UPDATE audio_history SET isExported = 1 WHERE id = :id")
    suspend fun markExported(id: Long)

    @Query("DELETE FROM audio_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM audio_history")
    suspend fun deleteAll()
}
