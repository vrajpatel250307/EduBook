package com.vraj.edubook.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "annotations")
data class AnnotationEntity(
    @PrimaryKey val id: Long,
    val userId: Long,
    val bookId: String,   // matches BookEntity.id (Firestore document ID)
    val pageNumber: Int,
    val annotationType: String,
    val annotationDataJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isPendingSync: Boolean = false
)
