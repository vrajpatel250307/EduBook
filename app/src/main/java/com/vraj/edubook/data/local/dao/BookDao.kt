package com.vraj.edubook.data.local.dao

import androidx.room.*
import com.vraj.edubook.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Query("SELECT * FROM books ORDER BY cachedAt DESC")
    fun getAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE category = :category ORDER BY title ASC")
    fun getBooksByCategory(category: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: String): BookEntity?

    @Query("SELECT * FROM books WHERE localFilePath IS NOT NULL ORDER BY cachedAt DESC")
    fun getDownloadedBooks(): Flow<List<BookEntity>>

    @Query("""
        SELECT * FROM books
        WHERE lower(title) LIKE '%' || lower(:query) || '%'
           OR lower(author) LIKE '%' || lower(:query) || '%'
        ORDER BY downloadCount DESC
    """)
    fun searchBooks(query: String): Flow<List<BookEntity>>

    @Upsert
    suspend fun upsertBook(book: BookEntity)

    @Upsert
    suspend fun upsertBooks(books: List<BookEntity>)

    @Query("UPDATE books SET localFilePath = :path WHERE id = :bookId")
    suspend fun setLocalFilePath(bookId: String, path: String?)

    @Delete
    suspend fun delete(book: BookEntity)

    @Query("DELETE FROM books WHERE localFilePath IS NULL")
    suspend fun clearCachedMetadata()
}
