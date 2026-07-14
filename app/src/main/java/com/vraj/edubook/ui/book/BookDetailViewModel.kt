package com.vraj.edubook.ui.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.vraj.edubook.data.model.LibraryEntry.Companion.STATUS_DOWNLOADED
import com.vraj.edubook.data.repository.BooksRepository
import com.vraj.edubook.data.repository.DownloadRepository
import com.vraj.edubook.data.repository.LibraryRepository
import com.vraj.edubook.domain.model.Book
import com.vraj.edubook.worker.DownloadWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DownloadState { IDLE, QUEUED, DOWNLOADING, DOWNLOADED, FAILED }

data class BookDetailUiState(
    val isLoading: Boolean           = true,
    val book: Book?                  = null,
    val error: String?               = null,
    val downloadState: DownloadState = DownloadState.IDLE,
    val downloadProgress: Float      = 0f,
    val lastPage: Int                = 1,
    val isInLibrary: Boolean         = false,
    val isFavorite: Boolean          = false
)

@HiltViewModel
class BookDetailViewModel @Inject constructor(
    private val booksRepo: BooksRepository,
    private val downloadRepo: DownloadRepository,
    private val libraryRepo: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookDetailUiState())
    val uiState: StateFlow<BookDetailUiState> = _uiState.asStateFlow()

    fun loadBook(bookId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val entry    = libraryRepo.getLibraryEntry(bookId)
            val lastPage = entry?.lastReadPage?.toInt()?.coerceAtLeast(1) ?: 1
            val isInLib  = entry != null
            val isFav    = entry?.isFavorite ?: false

            booksRepo.fetchBookDetail(bookId)
                .onSuccess { book ->
                    _uiState.update {
                        it.copy(isLoading = false, book = book,
                            lastPage = lastPage, isInLibrary = isInLib, isFavorite = isFav)
                    }
                }
                .onFailure {
                    val cached = booksRepo.getLocalBook(bookId)
                    if (cached != null) {
                        _uiState.update {
                            it.copy(isLoading = false, book = cached,
                                lastPage = lastPage, isInLibrary = isInLib, isFavorite = isFav)
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = "Could not load book details.") }
                    }
                }

            val isDownloaded = downloadRepo.isDownloaded(bookId).firstOrNull() ?: false
            if (isDownloaded) _uiState.update { it.copy(downloadState = DownloadState.DOWNLOADED) }

            observeWorkInfo(bookId)
        }
    }

    private fun observeWorkInfo(bookId: String) {
        downloadRepo.observeWorkInfo(bookId)
            .onEach { info ->
                when (info?.state) {
                    WorkInfo.State.ENQUEUED  ->
                        _uiState.update { it.copy(downloadState = DownloadState.QUEUED) }
                    WorkInfo.State.RUNNING   -> {
                        val pct = info.progress.getInt(DownloadWorker.KEY_PROGRESS, 0) / 100f
                        _uiState.update { it.copy(downloadState = DownloadState.DOWNLOADING, downloadProgress = pct) }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        _uiState.update { it.copy(downloadState = DownloadState.DOWNLOADED, downloadProgress = 1f) }
                        booksRepo.fetchBookDetail(bookId).onSuccess { book ->
                            _uiState.update { it.copy(book = book) }
                        }
                    }
                    WorkInfo.State.FAILED,
                    WorkInfo.State.CANCELLED -> {
                        val alreadyHave = downloadRepo.isDownloaded(bookId).firstOrNull() ?: false
                        _uiState.update {
                            it.copy(downloadState = if (alreadyHave) DownloadState.DOWNLOADED else DownloadState.FAILED)
                        }
                    }
                    else -> {}
                }
            }
            .launchIn(viewModelScope)
    }

    fun startDownload(bookId: String, bookTitle: String) {
        viewModelScope.launch {
            libraryRepo.addToLibrary(bookId)
            downloadRepo.startDownload(bookId, bookTitle)
        }
        _uiState.update { it.copy(downloadState = DownloadState.QUEUED, downloadProgress = 0f) }
    }

    fun addToLibrary(bookId: String) {
        viewModelScope.launch {
            libraryRepo.addToLibrary(bookId)
                .onSuccess { _uiState.update { it.copy(isInLibrary = true) } }
        }
    }

    fun toggleFavorite(bookId: String) {
        viewModelScope.launch {
            val newFav = !_uiState.value.isFavorite
            libraryRepo.toggleFavorite(bookId, newFav)
                .onSuccess { _uiState.update { it.copy(isFavorite = newFav) } }
        }
    }
}
