package com.vraj.edubook.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vraj.edubook.ui.components.EduPrimaryButton
import com.vraj.edubook.ui.components.EduTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBookFormScreen(
    bookId: String?,           // null = new book
    onBack: () -> Unit,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val state by viewModel.formState.collectAsState()
    val isNew = bookId == null

    LaunchedEffect(bookId) { viewModel.initForm(bookId) }

    // Navigate back automatically after a successful save
    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            viewModel.clearSaveSuccess()
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isNew) "Add Book" else "Edit Book",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            EduTextField(
                value         = state.title,
                onValueChange = viewModel::setTitle,
                label         = "Title *",
                isError       = state.titleError != null,
                supportingText = state.titleError
            )

            EduTextField(
                value         = state.author,
                onValueChange = viewModel::setAuthor,
                label         = "Author *",
                isError       = state.authorError != null,
                supportingText = state.authorError
            )

            EduTextField(
                value         = state.category,
                onValueChange = viewModel::setCategory,
                label         = "Category *",
                isError       = state.categoryError != null,
                supportingText = state.categoryError
            )

            EduTextField(
                value         = state.description,
                onValueChange = viewModel::setDescription,
                label         = "Description"
            )

            EduTextField(
                value         = state.coverUrl,
                onValueChange = viewModel::setCoverUrl,
                label         = "Cover image URL",
                keyboardType  = KeyboardType.Uri
            )

            EduTextField(
                value         = state.pageCount,
                onValueChange = viewModel::setPageCount,
                label         = "Page count",
                keyboardType  = KeyboardType.Number
            )

            EduTextField(
                value         = state.language,
                onValueChange = viewModel::setLanguage,
                label         = "Language (e.g. en)"
            )

            EduTextField(
                value         = state.driveFileId,
                onValueChange = viewModel::setDriveFileId,
                label         = "Google Drive file ID *",
                isError       = state.driveFileIdError != null,
                supportingText = state.driveFileIdError
            )
            Text(
                "The PDF must be publicly shared on Google Drive. Paste only the file ID here.",
                fontSize = 12.sp,
                color    = Color.Gray,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(4.dp))

            // ── Error banner ──────────────────────────────────────────────────
            if (state.error != null) {
                Text(
                    state.error!!,
                    color    = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            EduPrimaryButton(
                text      = if (isNew) "Add Book" else "Save Changes",
                onClick   = viewModel::saveBook,
                isLoading = state.isSaving
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
