package com.vraj.edubook.ui.reader

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vraj.edubook.data.local.dao.AnnotationDao
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.local.dao.ProgressDao
import com.vraj.edubook.data.local.entity.AnnotationEntity
import com.vraj.edubook.data.local.entity.ProgressEntity
import com.vraj.edubook.data.repository.LibraryRepository
import com.vraj.edubook.data.local.SessionManager
import com.vraj.edubook.util.driveDownloadUrl
import com.vraj.edubook.util.openDriveConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ChatMessage(
    val role: String,
    val content: String,
    val isLoading: Boolean = false
)

data class ReaderUiState(
    val bookTitle: String = "",
    val totalPages: Int = 0,
    val currentPage: Int = 1,
    val pdfFilePath: String? = null,
    val isLoadingPdf: Boolean = true,
    val pdfError: String? = null,
    val isCurrentPageBookmarked: Boolean = false,
    val bookmarkedPages: Set<Int> = emptySet(),
    val bookmarkIds: Map<Int, Long> = emptyMap(),
    val nightMode: Boolean = false,
    val scrollDirection: ScrollDirection = ScrollDirection.VERTICAL,
    val activeAnnotationTool: AnnotationTool = AnnotationTool.NONE,
    val activeHighlightColor: HighlightColor = HighlightColor.YELLOW,
    val chatMessages: List<ChatMessage> = emptyList(),
    val isAiLoading: Boolean = false,
    val aiError: String? = null,
    val showAiSheet: Boolean = false,
    val toolbarVisible: Boolean = true,
)

enum class ScrollDirection { VERTICAL, HORIZONTAL }
enum class AnnotationTool { NONE, HIGHLIGHT, PEN, ERASER }
enum class HighlightColor(val hex: String) {
    YELLOW("#FFEB3B"),
    GREEN("#A5D6A7"),
    PINK("#F48FB1")
}

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val bookDao: BookDao,
    private val progressDao: ProgressDao,
    private val annotationDao: AnnotationDao,
    private val session: SessionManager,
    private val libraryRepo: LibraryRepository,
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    companion object {
        private val NIGHT_MODE_KEY = booleanPreferencesKey("reader_night_mode")
    }

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    private var progressDebounceJob: Job? = null
    private var currentBookId: String = ""
    private var currentUserId: Long = 0L

    fun loadReader(bookId: String, startPage: Int, filesDir: File) {
        currentBookId = bookId
        _state.update { it.copy(isLoadingPdf = true, pdfError = null, pdfFilePath = null) }
        viewModelScope.launch {
            currentUserId = session.getUserId().firstOrNull() ?: 0L

            val nightMode = dataStore.data.map { it[NIGHT_MODE_KEY] ?: false }.first()
            _state.update { it.copy(nightMode = nightMode, currentPage = startPage) }

            val entity = bookDao.getBookById(bookId)
            if (entity != null) {
                _state.update { it.copy(bookTitle = entity.title, totalPages = entity.pageCount ?: 0) }

                val savedPath = entity.localFilePath
                var actualFile: File? = null

                if (savedPath != null) {
                    val file = File(savedPath)
                    if (file.exists()) {
                        actualFile = file
                    } else {
                        // Path might be invalid due to package rename (com.example -> com.vraj)
                        // Try to find it in the current books directory using the filename
                        val fileName = file.name
                        val fallbackFile = File(File(filesDir, "books"), fileName)
                        if (fallbackFile.exists()) {
                            actualFile = fallbackFile
                            // Update the DB with the correct path for next time
                            bookDao.setLocalFilePath(bookId, fallbackFile.absolutePath)
                        }
                    }
                }

                if (actualFile != null) {
                    _state.update { it.copy(pdfFilePath = actualFile.absolutePath, isLoadingPdf = false) }
                } else if (entity.driveFileId.isNotBlank()) {
                    streamToCache(bookId, entity.driveFileId, filesDir)
                } else {
                    _state.update {
                        it.copy(isLoadingPdf = false, pdfError = "No PDF source available for this book.")
                    }
                }
            } else {
                _state.update { it.copy(isLoadingPdf = false, pdfError = "Book not found") }
            }

            // TODO: Load bookmarks from Firestore at users/{uid}/library/{bookId}/bookmarks
        }
    }

    /**
     * Streams the PDF directly from Google Drive into the app's cache directory.
     * See DriveUtils.kt for the public-link requirement and large-file caveat.
     */
    private fun streamToCache(bookId: String, driveFileId: String, filesDir: File) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingPdf = true) }
            runCatching {
                withContext(Dispatchers.IO) {
                    val conn      = openDriveConnection(driveDownloadUrl(driveFileId))
                    val cacheDir  = File(filesDir, "cache").apply { mkdirs() }
                    val cacheFile = File(cacheDir, "book_${bookId}_stream.pdf")
                    conn.inputStream.use { input ->
                        cacheFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    conn.disconnect()
                    cacheFile.absolutePath
                }
            }.onSuccess { path ->
                _state.update { it.copy(pdfFilePath = path, isLoadingPdf = false) }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        isLoadingPdf = false,
                        pdfError = when {
                            e.message?.contains("publicly shared") == true ->
                                "This book's PDF is not accessible. Contact support."
                            else -> "Failed to load PDF: ${e.message}"
                        }
                    )
                }
            }
        }
    }

    /**
     * Called on each page change. Debounced 2 s to avoid excessive writes.
     * Writes to both local Room (offline-first) and Firestore (cloud backup via LibraryRepository).
     */
    fun onPageChanged(page: Int, totalPages: Int) {
        val bookmarked = _state.value.bookmarkedPages.contains(page)
        _state.update {
            it.copy(currentPage = page, totalPages = totalPages, isCurrentPageBookmarked = bookmarked)
        }

        progressDebounceJob?.cancel()
        progressDebounceJob = viewModelScope.launch {
            delay(2_000)
            val pct = if (totalPages > 0) page.toDouble() / totalPages * 100.0 else 0.0

            // 1. Local Room — source of truth for offline "Continue Reading"
            progressDao.upsertProgress(
                ProgressEntity(
                    userId          = currentUserId,
                    bookId          = currentBookId,   // String — matches BookEntity.id
                    currentPage     = page,
                    totalPages      = totalPages,
                    percentComplete = pct
                )
            )

            // 2. Firestore — via LibraryRepository to users/{uid}/library/{bookId}
            libraryRepo.updateReadingProgress(
                bookId          = currentBookId,
                lastReadPage    = page,
                totalPages      = totalPages,
                progressPercent = pct
            )
            // Failure is silently swallowed — local Room already saved.
        }
    }

    fun toggleBookmark() {
        // TODO: Persist bookmarks to Firestore at users/{uid}/library/{bookId}/bookmarks/{page}.
        // Currently in-memory only (resets when the screen is closed).
        val page = _state.value.currentPage
        if (page in _state.value.bookmarkedPages) {
            _state.update {
                it.copy(
                    bookmarkedPages        = it.bookmarkedPages - page,
                    bookmarkIds            = it.bookmarkIds - page,
                    isCurrentPageBookmarked = false
                )
            }
        } else {
            _state.update {
                it.copy(
                    bookmarkedPages        = it.bookmarkedPages + page,
                    isCurrentPageBookmarked = true
                )
            }
        }
    }

    fun saveAnnotation(pageNumber: Int, annotationType: String, annotationData: Map<String, Any>) {
        viewModelScope.launch {
            // Stored in local Room with isPendingSync = true.
            // TODO: sync pending annotations to Firestore users/{uid}/annotations/{id}
            annotationDao.upsertAnnotation(
                AnnotationEntity(
                    id                 = System.currentTimeMillis(),
                    userId             = currentUserId,
                    bookId             = currentBookId,
                    pageNumber         = pageNumber,
                    annotationType     = annotationType,
                    annotationDataJson = annotationData.entries.joinToString(",", "{", "}") {
                        "\"${it.key}\":\"${it.value}\""
                    },
                    isPendingSync      = true
                )
            )
        }
    }

    fun setAnnotationTool(tool: AnnotationTool) = _state.update { it.copy(activeAnnotationTool = tool) }
    fun setHighlightColor(color: HighlightColor) = _state.update { it.copy(activeHighlightColor = color) }

    fun toggleScrollDirection() = _state.update {
        it.copy(
            scrollDirection = if (it.scrollDirection == ScrollDirection.VERTICAL)
                ScrollDirection.HORIZONTAL else ScrollDirection.VERTICAL
        )
    }

    fun toggleNightMode() {
        viewModelScope.launch {
            val newMode = !_state.value.nightMode
            dataStore.edit { it[NIGHT_MODE_KEY] = newMode }
            _state.update { it.copy(nightMode = newMode) }
        }
    }

    fun toggleToolbar() = _state.update { it.copy(toolbarVisible = !it.toolbarVisible) }

    fun showAiSheet() = _state.update { it.copy(showAiSheet = true) }
    fun hideAiSheet() = _state.update { it.copy(showAiSheet = false) }

    fun askAi(question: String) {
        _state.update {
            it.copy(
                chatMessages = it.chatMessages +
                    ChatMessage("user", question) +
                    ChatMessage(
                        "assistant",
                        "AI assistance is coming soon! In the next update you'll be able to ask " +
                        "questions about the book, get summaries, and more."
                    ),
                isAiLoading = false
            )
        }
    }

    fun clearChat() = _state.update { it.copy(chatMessages = emptyList(), aiError = null) }

    fun onPdfError(t: Throwable) {
        _state.update { it.copy(pdfError = t.message ?: "Failed to load PDF", isLoadingPdf = false) }
    }

    override fun onCleared() {
        super.onCleared()
        progressDebounceJob?.cancel()
    }
}
