package com.vraj.edubook.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.model.BookDocument
import com.vraj.edubook.domain.model.Book
import com.vraj.edubook.domain.model.toDomain
import com.vraj.edubook.domain.model.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BooksRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val bookDao: BookDao
) {
    // ── Firestore fetch + Room cache ──────────────────────────────────────────

    suspend fun fetchAllBooks(limit: Long = 40): Result<List<Book>> = runCatching {
        val snapshot = firestore.collection("books")
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .limit(limit)
            .get().await()
        val docs = snapshot.toObjects(BookDocument::class.java)
        docs.map { doc ->
            val localPath = bookDao.getBookById(doc.id)?.localFilePath
            doc.toEntity(localFilePath = localPath).also { bookDao.upsertBook(it) }.toDomain()
        }
    }

    suspend fun fetchBooksByCategory(category: String, limit: Long = 20): Result<List<Book>> =
        runCatching {
            val snapshot = firestore.collection("books")
                .whereEqualTo("category", category)
                .limit(limit)
                .get().await()
            val docs = snapshot.toObjects(BookDocument::class.java)
            docs.map { doc ->
                val localPath = bookDao.getBookById(doc.id)?.localFilePath
                doc.toEntity(localFilePath = localPath).also { bookDao.upsertBook(it) }.toDomain()
            }
        }

    suspend fun fetchBookDetail(id: String): Result<Book> = runCatching {
        val doc = firestore.collection("books").document(id).get().await()
        val bookDoc = doc.toObject(BookDocument::class.java) ?: error("Book not found")
        val entity = bookDoc.toEntity(localFilePath = bookDao.getBookById(id)?.localFilePath)
        bookDao.upsertBook(entity)
        entity.toDomain()
    }

    // ── Local Room queries (offline-first) ────────────────────────────────────

    fun observeAllBooks(): Flow<List<Book>> =
        bookDao.getAllBooks().map { it.map { e -> e.toDomain() } }

    fun observeBooksByCategory(category: String): Flow<List<Book>> =
        bookDao.getBooksByCategory(category).map { it.map { e -> e.toDomain() } }

    fun observeDownloadedBooks(): Flow<List<Book>> =
        bookDao.getDownloadedBooks().map { it.map { e -> e.toDomain() } }

    fun searchLocalBooks(query: String): Flow<List<Book>> =
        bookDao.searchBooks(query).map { it.map { e -> e.toDomain() } }

    suspend fun getLocalBook(id: String): Book? =
        bookDao.getBookById(id)?.toDomain()

    suspend fun searchBooks(query: String): Result<List<Book>> = runCatching {
        bookDao.searchBooks(query).first().map { it.toDomain() }
    }
}
