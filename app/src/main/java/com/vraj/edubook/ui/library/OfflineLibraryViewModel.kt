package com.vraj.edubook.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vraj.edubook.data.repository.BooksRepository
import com.vraj.edubook.data.repository.DownloadRepository
import com.vraj.edubook.data.repository.LibraryRepository
import com.vraj.edubook.domain.model.Book
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OfflineLibraryViewModel @Inject constructor(
    private val libraryRepo: LibraryRepository,
    private val booksRepo: BooksRepository,
    private val downloadRepo: DownloadRepository
) : ViewModel() {

    /**
     * Books whose Firestore library entry has downloadStatus == "downloaded".
     * Book metadata is looked up from the local Room cache (populated by BooksRepository).
     * The combine is suspend-safe inside Flow.map, so getLocalBook() can be called directly.
     */
    val downloadedBooks: StateFlow<List<Book>> = libraryRepo
        .observeDownloadedEntries()
        .map { entries ->
            entries.mapNotNull { entry -> booksRepo.getLocalBook(entry.bookId) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteDownload(bookId: String) {
        viewModelScope.launch {
            downloadRepo.deleteDownload(bookId)
        }
    }
}
