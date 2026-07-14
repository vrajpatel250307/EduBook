package com.vraj.edubook.ui.admin

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import javax.inject.Inject

data class AdminBook(
    val id: String,
    val title: String,
    val author: String,
)

data class AdminBookListState(
    val books: List<AdminBook> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

data class AdminBookFormState(
    val id: String = "",            // empty string = new book
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val category: String = "",
    val coverUrl: String = "",
    val driveFileId: String = "",
    val pageCount: String = "",
    val language: String = "en",
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null,
    // Field-level validation errors
    val titleError: String? = null,
    val authorError: String? = null,
    val driveFileIdError: String? = null,
    val categoryError: String? = null,
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val firestore: FirebaseFirestore
) : ViewModel() {

    private val _listState = MutableStateFlow(AdminBookListState())
    val listState: StateFlow<AdminBookListState> = _listState.asStateFlow()

    private val _formState = MutableStateFlow(AdminBookFormState())
    val formState: StateFlow<AdminBookFormState> = _formState.asStateFlow()

    // ── Book list ──────────────────────────────────────────────────────────────

    fun loadBooks() {
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                firestore.collection("books")
                    .orderBy("addedAt", Query.Direction.DESCENDING)
                    .get().await()
            }.onSuccess { snapshot ->
                val books = snapshot.documents.map { doc ->
                    AdminBook(
                        id     = doc.id,
                        title  = doc.getString("title") ?: "",
                        author = doc.getString("author") ?: "",
                    )
                }
                _listState.update { it.copy(books = books, isLoading = false) }
            }.onFailure { e ->
                _listState.update { it.copy(isLoading = false, error = e.message ?: "Failed to load books") }
            }
        }
    }

    // ── Book form ──────────────────────────────────────────────────────────────

    /** Call before showing the form. Pass null for a new book. */
    fun initForm(bookId: String?) {
        if (bookId == null) {
            _formState.value = AdminBookFormState()
            return
        }
        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                firestore.collection("books").document(bookId).get().await()
            }.onSuccess { doc ->
                _formState.value = AdminBookFormState(
                    id          = bookId,
                    title       = doc.getString("title") ?: "",
                    author      = doc.getString("author") ?: "",
                    description = doc.getString("description") ?: "",
                    category    = doc.getString("category") ?: "",
                    coverUrl    = doc.getString("coverUrl") ?: "",
                    driveFileId = doc.getString("driveFileId") ?: "",
                    pageCount   = (doc.getLong("pageCount") ?: 0L).takeIf { it > 0 }?.toString() ?: "",
                    language    = doc.getString("language") ?: "en",
                )
            }.onFailure { e ->
                _formState.update { it.copy(error = e.message ?: "Failed to load book") }
            }
        }
    }

    // Form field setters
    fun setTitle(v: String)       = _formState.update { it.copy(title = v, titleError = null) }
    fun setAuthor(v: String)      = _formState.update { it.copy(author = v, authorError = null) }
    fun setDescription(v: String) = _formState.update { it.copy(description = v) }
    fun setCategory(v: String)    = _formState.update { it.copy(category = v, categoryError = null) }
    fun setCoverUrl(v: String)    = _formState.update { it.copy(coverUrl = v) }
    fun setDriveFileId(v: String) = _formState.update { it.copy(driveFileId = v, driveFileIdError = null) }
    fun setPageCount(v: String)   = _formState.update { it.copy(pageCount = v) }
    fun setLanguage(v: String)    = _formState.update { it.copy(language = v) }
    fun clearSaveSuccess()        = _formState.update { it.copy(saveSuccess = false) }

    fun saveBook() {
        val s = _formState.value

        // Validate required fields
        var valid = true
        var next = s
        if (s.title.isBlank()) {
            next = next.copy(titleError = "Title is required"); valid = false
        }
        if (s.author.isBlank()) {
            next = next.copy(authorError = "Author is required"); valid = false
        }
        if (s.category.isBlank()) {
            next = next.copy(categoryError = "Category is required"); valid = false
        }
        if (s.driveFileId.isBlank()) {
            next = next.copy(driveFileIdError = "Drive file ID is required"); valid = false
        }
        if (!valid) { _formState.value = next; return }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, error = null) }

            val data = mutableMapOf<String, Any?>(
                "title"       to s.title.trim(),
                "author"      to s.author.trim(),
                "description" to s.description.trim().ifBlank { null },
                "category"    to s.category.trim(),
                "coverUrl"    to s.coverUrl.trim().ifBlank { null },
                "driveFileId" to s.driveFileId.trim(),
                "language"    to s.language.trim().ifBlank { "en" },
                "pageCount"   to s.pageCount.toLongOrNull(),
            )

            runCatching {
                if (s.id.isBlank()) {
                    data["addedAt"] = Timestamp.now()
                    data["isActive"] = true
                    data["downloadCount"] = 0L
                    firestore.collection("books").add(data).await()
                } else {
                    @Suppress("UNCHECKED_CAST")
                    firestore.collection("books").document(s.id)
                        .update(data.filterValues { it != null } as Map<String, Any>)
                        .await()
                }
            }.onSuccess {
                _formState.update { it.copy(isSaving = false, saveSuccess = true, error = null) }
            }.onFailure { e ->
                _formState.update {
                    it.copy(isSaving = false, error = e.message ?: "Save failed. Check your admin permissions.")
                }
            }
        }
    }
}
