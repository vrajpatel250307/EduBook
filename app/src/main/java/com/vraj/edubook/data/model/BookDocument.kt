package com.vraj.edubook.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Firestore data class for the `books/{bookId}` collection.
 *
 * All fields must have defaults so Firestore's `toObject()` can use the no-arg
 * constructor. Field names must match the Firestore document field names exactly.
 *
 * Firestore schema:
 *   books/{bookId}
 *     title        : String
 *     author       : String?
 *     description  : String?
 *     category     : String
 *     coverUrl     : String?
 *     driveFileId  : String
 *     pageCount    : Number (mapped as Long here)
 *     language     : String
 *     addedAt      : Timestamp
 */
data class BookDocument(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String? = null,
    val description: String? = null,
    val category: String = "",
    val coverUrl: String? = null,
    val driveFileId: String = "",
    val pageCount: Long? = null,
    val language: String = "en",
    val addedAt: Timestamp? = null
)
