package com.vraj.edubook.data.local.dao

import androidx.room.*
import com.vraj.edubook.data.local.entity.AnnotationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnotationDao {

    @Query("SELECT * FROM annotations WHERE userId = :userId AND bookId = :bookId AND pageNumber = :page ORDER BY createdAt ASC")
    fun getAnnotationsForPage(userId: Long, bookId: Long, page: Int): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE userId = :userId AND bookId = :bookId ORDER BY pageNumber ASC")
    fun getAllAnnotationsForBook(userId: Long, bookId: Long): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE isPendingSync = 1")
    suspend fun getPendingSync(): List<AnnotationEntity>

    @Upsert
    suspend fun upsertAnnotation(annotation: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE annotations SET isPendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: Long)
}
