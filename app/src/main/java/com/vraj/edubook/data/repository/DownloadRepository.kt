package com.vraj.edubook.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_NOT_DOWNLOADED
import com.vraj.edubook.domain.model.Book
import com.vraj.edubook.domain.model.toDomain
import com.vraj.edubook.worker.DownloadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workManager: WorkManager,
    private val bookDao: BookDao,
    private val libraryRepo: LibraryRepository
) {
    fun startDownload(bookId: String, bookTitle: String) {
        workManager.enqueueUniqueWork(
            DownloadWorker.workName(bookId),
            ExistingWorkPolicy.KEEP,
            DownloadWorker.buildRequest(bookId, bookTitle)
        )
    }

    fun cancelDownload(bookId: String) {
        workManager.cancelAllWorkByTag(DownloadWorker.workName(bookId))
    }

    suspend fun deleteDownload(bookId: String) {
        File(context.filesDir, "books/book_$bookId.pdf").apply { if (exists()) delete() }
        bookDao.setLocalFilePath(bookId, null)
        libraryRepo.updateDownloadStatus(bookId, STATUS_NOT_DOWNLOADED)
    }

    fun getDownloadedBooks(): Flow<List<Book>> =
        bookDao.getDownloadedBooks().map { it.map { e -> e.toDomain() } }

    fun isDownloaded(bookId: String): Flow<Boolean> =
        bookDao.getDownloadedBooks().map { list -> list.any { it.id == bookId } }

    fun getFilePath(bookId: String): String =
        File(context.filesDir, "books/book_$bookId.pdf").absolutePath

    fun observeWorkInfo(bookId: String): Flow<WorkInfo?> =
        workManager.getWorkInfosByTagFlow(DownloadWorker.workName(bookId))
            .map { it.firstOrNull() }
}
