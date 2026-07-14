package com.vraj.edubook.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    // Uses Firestore's document ID directly (e.g. "abc123XYZ" or a numeric string).
    // String keys mean admin-panel books (auto-ID from Firestore.add()) are cached
    // and displayed correctly alongside any manually-keyed documents.
    @PrimaryKey val id: String,
    val title: String,
    val author: String?,
    val category: String,
    val subcategory: String?,
    val description: String?,
    val coverUrl: String?,
    val driveFileId: String,
    val fileSizeMb: Double?,
    val pageCount: Int?,
    val language: String,
    val accessLevel: String = "free",
    val downloadCount: Long = 0L,
    val localFilePath: String? = null,
    val cachedAt: Long = System.currentTimeMillis()
)
