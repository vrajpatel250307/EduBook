package com.vraj.edubook.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Firestore data class for the `users/{uid}/library/{bookId}` subcollection.
 *
 * All fields must have defaults so Firestore's `toObject()` / `toObjects()` can
 * use the no-arg constructor. Field names match the Firestore document fields exactly.
 *
 * Firestore schema:
 *   users/{uid}/library/{bookId}
 *     addedAt         : Timestamp
 *     downloadStatus  : "not_downloaded" | "downloading" | "downloaded"
 *     lastReadPage    : Number
 *     totalPages      : Number
 *     progressPercent : Number
 *     lastOpenedAt    : Timestamp?
 *     isFavorite      : Boolean
 */
data class LibraryEntry(
    @DocumentId val bookId: String = "",
    val addedAt: Timestamp? = null,
    val downloadStatus: String = "not_downloaded",
    val lastReadPage: Long = 0L,
    val totalPages: Long = 0L,
    val progressPercent: Double = 0.0,
    val lastOpenedAt: Timestamp? = null,
    val isFavorite: Boolean = false
) {
    companion object {
        const val STATUS_NOT_DOWNLOADED = "not_downloaded"
        const val STATUS_DOWNLOADING    = "downloading"
        const val STATUS_DOWNLOADED     = "downloaded"
    }
}
