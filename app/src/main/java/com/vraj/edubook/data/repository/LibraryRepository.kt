package com.vraj.edubook.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.vraj.edubook.data.local.SessionManager
import com.vraj.edubook.data.model.LibraryEntry
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_DOWNLOADED
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_NOT_DOWNLOADED
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val session: SessionManager
) {
    // ── Private helpers ───────────────────────────────────────────────────────

    private suspend fun uid(): String? = session.getUserUid().firstOrNull()

    private suspend fun libraryRef(uid: String) =
        firestore.collection("users").document(uid).collection("library")

    // ── Live Firestore flows (snapshot listeners) ─────────────────────────────

    /**
     * Emits the full library whenever any document in `users/{uid}/library` changes.
     * Restarts the listener automatically if the signed-in user changes.
     */
    fun observeLibraryEntries(): Flow<List<LibraryEntry>> =
        session.getUserUid().flatMapLatest { uid ->
            if (uid == null) return@flatMapLatest flowOf(emptyList())
            callbackFlow {
                val registration = firestore.collection("users").document(uid)
                    .collection("library")
                    .addSnapshotListener { snapshot, _ ->
                        if (snapshot != null) {
                            trySend(snapshot.toObjects(LibraryEntry::class.java))
                        }
                    }
                awaitClose { registration.remove() }
            }
        }

    fun observeDownloadedEntries(): Flow<List<LibraryEntry>> =
        observeLibraryEntries().map { entries ->
            entries.filter { it.downloadStatus == STATUS_DOWNLOADED }
        }

    /** Returns library entries that have been opened, sorted by most-recently opened first. */
    fun observeContinueReading(): Flow<List<LibraryEntry>> =
        observeLibraryEntries().map { entries ->
            entries
                .filter { it.lastOpenedAt != null && it.lastReadPage > 0 }
                .sortedByDescending { it.lastOpenedAt?.seconds }
        }

    // ── Point-in-time reads ───────────────────────────────────────────────────

    suspend fun getLibraryEntry(bookId: String): LibraryEntry? {
        val uid = uid() ?: return null
        val doc = libraryRef(uid).document(bookId).get().await()
        return if (doc.exists()) doc.toObject(LibraryEntry::class.java) else null
    }

    suspend fun isInLibrary(bookId: String): Boolean = getLibraryEntry(bookId) != null

    // ── Writes ────────────────────────────────────────────────────────────────

    /**
     * Creates the library entry for [bookId] if it does not already exist.
     * Safe to call multiple times — does nothing if the entry is present.
     */
    suspend fun addToLibrary(bookId: String): Result<Unit> = runCatching {
        val uid = uid() ?: return@runCatching
        val ref = libraryRef(uid).document(bookId)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "addedAt"         to Timestamp.now(),
                    "downloadStatus"  to STATUS_NOT_DOWNLOADED,
                    "lastReadPage"    to 0L,
                    "totalPages"      to 0L,
                    "progressPercent" to 0.0,
                    "isFavorite"      to false
                )
            ).await()
        }
    }

    /**
     * Updates `downloadStatus` on the user's library entry, creating the entry first
     * if it doesn't exist yet (e.g. when a download is initiated before the user
     * explicitly adds the book).
     */
    suspend fun updateDownloadStatus(bookId: String, status: String): Result<Unit> = runCatching {
        val uid = uid() ?: return@runCatching
        libraryRef(uid).document(bookId)
            .set(mapOf("downloadStatus" to status), SetOptions.merge())
            .await()
    }

    /**
     * Writes reading progress to `users/{uid}/library/{bookId}`.
     * Uses merge so the document is created if it doesn't exist yet.
     */
    suspend fun updateReadingProgress(
        bookId: String,
        lastReadPage: Int,
        totalPages: Int,
        progressPercent: Double
    ): Result<Unit> = runCatching {
        val uid = uid() ?: return@runCatching
        libraryRef(uid).document(bookId)
            .set(
                mapOf(
                    "lastReadPage"    to lastReadPage.toLong(),
                    "totalPages"      to totalPages.toLong(),
                    "progressPercent" to progressPercent,
                    "lastOpenedAt"    to Timestamp.now()
                ),
                SetOptions.merge()
            ).await()
    }

    suspend fun toggleFavorite(bookId: String, isFavorite: Boolean): Result<Unit> = runCatching {
        val uid = uid() ?: return@runCatching
        libraryRef(uid).document(bookId)
            .set(mapOf("isFavorite" to isFavorite), SetOptions.merge())
            .await()
    }

    suspend fun removeFromLibrary(bookId: String): Result<Unit> = runCatching {
        val uid = uid() ?: return@runCatching
        libraryRef(uid).document(bookId).delete().await()
    }
}
