package com.vraj.edubook.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vraj.edubook.data.local.SessionManager
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.local.dao.ProgressDao
import com.vraj.edubook.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ProfileUiState(
    val name: String            = "",
    val email: String           = "",
    val role: String            = "",
    val downloadedBookCount: Int = 0,
    val booksInProgress: Int    = 0,
    val storageUsedMb: Double   = 0.0,
    val isAdmin: Boolean        = false,
    val isLoggingOut: Boolean   = false,
    val loggedOut: Boolean      = false,
    val showLogoutDialog: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val session: SessionManager,
    private val authRepo: AuthRepository,
    private val bookDao: BookDao,
    private val progressDao: ProgressDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun loadProfile() {
        viewModelScope.launch {
            val name  = session.getUserName().firstOrNull() ?: ""
            val email = session.getUserEmail().firstOrNull() ?: ""
            val role  = session.getUserRole().firstOrNull() ?: ""

            val downloadedBooks = bookDao.getDownloadedBooks().firstOrNull() ?: emptyList()
            val inProgress = progressDao.getContinueReading(0L).firstOrNull() ?: emptyList()
            val storageMb = calculateStorageMb()

            val admin = authRepo.isAdmin()
            _state.update {
                it.copy(
                    name = name,
                    email = email,
                    role = role,
                    downloadedBookCount = downloadedBooks.size,
                    booksInProgress = inProgress.size,
                    storageUsedMb = storageMb,
                    isAdmin = admin
                )
            }
        }
    }

    private fun calculateStorageMb(): Double {
        val booksDir = File(context.filesDir, "books")
        if (!booksDir.exists()) return 0.0
        val totalBytes = booksDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".pdf") }
            .sumOf { it.length() }
        return totalBytes / (1024.0 * 1024.0)
    }

    fun showLogoutDialog() = _state.update { it.copy(showLogoutDialog = true) }
    fun dismissLogoutDialog() = _state.update { it.copy(showLogoutDialog = false) }

    fun logout() {
        viewModelScope.launch {
            _state.update { it.copy(isLoggingOut = true, showLogoutDialog = false) }
            authRepo.logout()   // POST /api/auth/logout + clearSession()
            _state.update { it.copy(isLoggingOut = false, loggedOut = true) }
        }
    }
}
