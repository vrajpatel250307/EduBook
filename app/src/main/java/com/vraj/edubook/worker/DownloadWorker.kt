package com.vraj.edubook.worker

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.vraj.edubook.EduBookApplication.Companion.DOWNLOAD_CHANNEL_ID
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_DOWNLOADED
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_DOWNLOADING
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_NOT_DOWNLOADED
import com.vraj.edubook.data.repository.LibraryRepository
import com.vraj.edubook.util.driveDownloadUrl
import com.vraj.edubook.util.openDriveConnection
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val bookDao: BookDao,
    private val libraryRepo: LibraryRepository
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_BOOK_ID    = "book_id"      // stored as String (Firestore doc ID)
        const val KEY_BOOK_TITLE = "book_title"
        const val KEY_PROGRESS   = "progress"
        const val KEY_FILE_PATH  = "file_path"

        fun workName(bookId: String) = "download_book_$bookId"

        fun buildRequest(bookId: String, bookTitle: String): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(
                    workDataOf(
                        KEY_BOOK_ID    to bookId,
                        KEY_BOOK_TITLE to bookTitle
                    )
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    java.util.concurrent.TimeUnit.MILLISECONDS
                )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag(workName(bookId))
                .build()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val bookId    = inputData.getString(KEY_BOOK_ID) ?: return@withContext Result.failure()
        val bookTitle = inputData.getString(KEY_BOOK_TITLE) ?: "Book"

        if (runAttemptCount >= 3) return@withContext Result.failure()

        setForeground(buildForegroundInfo(bookId.hashCode(), bookTitle, 0))

        libraryRepo.updateDownloadStatus(bookId, STATUS_DOWNLOADING)

        val entity = bookDao.getBookById(bookId)
        if (entity == null || entity.driveFileId.isBlank()) {
            libraryRepo.updateDownloadStatus(bookId, STATUS_NOT_DOWNLOADED)
            return@withContext Result.failure(
                workDataOf("error" to "No driveFileId stored for book $bookId")
            )
        }

        try {
            val conn       = openDriveConnection(driveDownloadUrl(entity.driveFileId))
            val totalBytes = conn.contentLengthLong

            val booksDir  = File(context.filesDir, "books").apply { mkdirs() }
            val tempFile  = File(booksDir, "book_${bookId}.pdf.tmp")
            val finalFile = File(booksDir, "book_${bookId}.pdf")

            var bytesWritten    = 0L
            var lastReportedPct = -1

            conn.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var chunk: Int
                    while (input.read(buffer).also { chunk = it } != -1) {
                        output.write(buffer, 0, chunk)
                        bytesWritten += chunk
                        if (totalBytes > 0) {
                            val pct = ((bytesWritten * 100) / totalBytes).toInt()
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                setProgressAsync(workDataOf(KEY_PROGRESS to pct))
                                setForeground(buildForegroundInfo(bookId.hashCode(), bookTitle, pct))
                            }
                        }
                    }
                }
            }
            conn.disconnect()

            if (tempFile.length() < 1024) {
                tempFile.delete()
                libraryRepo.updateDownloadStatus(bookId, STATUS_NOT_DOWNLOADED)
                return@withContext Result.failure(workDataOf("error" to "Downloaded file is corrupt or empty"))
            }

            if (finalFile.exists()) finalFile.delete()
            val renamed = tempFile.renameTo(finalFile)
            if (!renamed) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            bookDao.setLocalFilePath(bookId, finalFile.absolutePath)
            libraryRepo.updateDownloadStatus(bookId, STATUS_DOWNLOADED)

            setProgressAsync(workDataOf(KEY_PROGRESS to 100))
            Result.success(workDataOf(KEY_FILE_PATH to finalFile.absolutePath))

        } catch (e: Exception) {
            File(context.filesDir, "books/book_${bookId}.pdf.tmp").delete()
            libraryRepo.updateDownloadStatus(bookId, STATUS_NOT_DOWNLOADED)

            if (e.message?.contains("publicly shared") == true) {
                Result.failure(workDataOf("error" to (e.message ?: "Drive access denied")))
            } else {
                Result.retry()
            }
        }
    }

    private fun buildForegroundInfo(notifId: Int, title: String, progress: Int) = ForegroundInfo(
        notifId,
        buildNotification(title, progress),
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        else 0
    )

    private fun buildNotification(title: String, progress: Int): Notification =
        NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(if (progress < 100) "Downloading… $progress%" else "Download complete")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(progress < 100)
            .setProgress(100, progress, progress == 0)
            .setSilent(true)
            .build()
}
