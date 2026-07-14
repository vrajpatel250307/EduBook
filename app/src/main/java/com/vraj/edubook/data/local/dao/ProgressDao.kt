package com.vraj.edubook.data.local.dao

import androidx.room.*
import com.vraj.edubook.data.local.entity.ProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Query("SELECT * FROM reading_progress WHERE userId = :userId ORDER BY lastReadAt DESC")
    fun getAllProgress(userId: Long): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE userId = :userId AND bookId = :bookId")
    suspend fun getProgress(userId: Long, bookId: Long): ProgressEntity?

    @Query("SELECT * FROM reading_progress WHERE userId = :userId AND currentPage > 1 ORDER BY lastReadAt DESC")
    fun getContinueReading(userId: Long): Flow<List<ProgressEntity>>

    @Upsert
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("DELETE FROM reading_progress WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteProgress(userId: Long, bookId: Long)
}
