package com.vraj.edubook.data.local.entity

import androidx.room.Entity

@Entity(tableName = "reading_progress", primaryKeys = ["userId", "bookId"])
data class ProgressEntity(
    val userId: Long,
    val bookId: String,   // matches BookEntity.id (Firestore document ID)
    val currentPage: Int,
    val totalPages: Int,
    val percentComplete: Double,
    val lastReadAt: Long = System.currentTimeMillis()
)
