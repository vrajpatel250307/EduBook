package com.vraj.edubook.ui.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vraj.edubook.data.repository.BooksRepository
import com.vraj.edubook.data.repository.LibraryRepository
import com.vraj.edubook.domain.model.Book
import com.vraj.edubook.domain.model.ContinueReadingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean                         = true,
    val isRefreshing: Boolean                      = false,
    val isOffline: Boolean                         = false,
    val userName: String?                          = null,
    val error: String?                             = null,
    val continueReading: List<ContinueReadingItem> = emptyList(),
    val featured: List<Book>                       = emptyList(),
    val medicalBooks: List<Book>                   = emptyList(),
    val engineeringBooks: List<Book>               = emptyList()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val booksRepo: BooksRepository,
    private val libraryRepo: LibraryRepository,
    private val session: com.vraj.edubook.data.local.SessionManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Book>> = _searchQuery
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else booksRepo.searchLocalBooks(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        observeLocalData()
        refresh(isInitialLoad = true)
    }

    /**
     * Combines three live sources:
     *  - Room category flows (updated whenever Firestore fetch writes to cache)
     *  - Firestore library snapshot (continue-reading entries, sorted by lastOpenedAt)
     */
    private fun observeLocalData() {
        viewModelScope.launch {
            session.getUserName().onEach { name ->
                _uiState.update { it.copy(userName = name) }
            }.launchIn(this)

            combine(
                booksRepo.observeBooksByCategory("medical"),
                booksRepo.observeBooksByCategory("engineering"),
                libraryRepo.observeContinueReading()
            ) { medical, engineering, libraryEntries ->
                // Join LibraryEntry objects with their Book metadata from Room cache
                val continueReading = libraryEntries.mapNotNull { entry ->
                    val book = booksRepo.getLocalBook(entry.bookId) ?: return@mapNotNull null
                    ContinueReadingItem(
                        book            = book,
                        currentPage     = entry.lastReadPage.toInt(),
                        totalPages      = entry.totalPages.toInt(),
                        percentComplete = entry.progressPercent
                    )
                }
                Triple(medical, engineering, continueReading)
            }.collect { (medical, engineering, continueReading) ->
                _uiState.update {
                    it.copy(
                        medicalBooks     = medical,
                        engineeringBooks = engineering,
                        continueReading  = continueReading
                    )
                }
            }
        }
    }

    fun refresh(isInitialLoad: Boolean = false) {
        viewModelScope.launch {
            val offline = !isNetworkAvailable()
            _uiState.update {
                it.copy(
                    isOffline    = offline,
                    isLoading    = isInitialLoad && !offline,
                    isRefreshing = !isInitialLoad && !offline
                )
            }

            if (!offline) {
                // "Featured" = most-recently added books (schema has no featured flag)
                val featuredJob  = launch { loadAllBooks() }
                val medicalJob   = launch { booksRepo.fetchBooksByCategory("medical") }
                val engJob       = launch { booksRepo.fetchBooksByCategory("engineering") }
                featuredJob.join(); medicalJob.join(); engJob.join()
            }

            _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
        }
    }

    private suspend fun loadAllBooks() {
        booksRepo.fetchAllBooks(limit = 10)
            .onSuccess { books -> _uiState.update { it.copy(featured = books) } }
            .onFailure { /* Room observer already populates from cache */ }
    }

    fun onSearchQueryChange(query: String) { _searchQuery.value = query }
    fun clearSearch()                       { _searchQuery.value = "" }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
