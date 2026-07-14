package com.vraj.edubook.ui.book

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.SubcomposeAsyncImage
import com.vraj.edubook.domain.model.Book

@Composable
fun BookDetailScreen(
    bookId: String,
    onReadClick: (Int) -> Unit,
    onBack: () -> Unit,
    viewModel: BookDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(bookId) { viewModel.loadBook(bookId) }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp)
                }
            }
            state.book != null -> {
                BookDetailContent(
                    book = state.book!!,
                    downloadState = state.downloadState,
                    downloadProgress = state.downloadProgress,
                    onReadOnline = { onReadClick(state.lastPage) },
                    onDownloadAndRead = {
                        when (state.downloadState) {
                            DownloadState.DOWNLOADED -> onReadClick(state.lastPage)
                            DownloadState.IDLE, DownloadState.FAILED ->
                                viewModel.startDownload(bookId, state.book!!.title)
                            else -> { /* QUEUED or DOWNLOADING — no-op */ }
                        }
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            state.error != null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = Color(0xFF9E9E9E), fontSize = 14.sp)
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = { viewModel.loadBook(bookId) }) {
                            Text("Retry", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookDetailContent(
    book: Book,
    downloadState: DownloadState,
    downloadProgress: Float,
    onReadOnline: () -> Unit,
    onDownloadAndRead: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDownloading = downloadState == DownloadState.DOWNLOADING || downloadState == DownloadState.QUEUED
    var descriptionExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // ── Cover ─────────────────────────────────────────────────────────────
        SubcomposeAsyncImage(
            model = book.coverUrl,
            contentDescription = book.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            loading = {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp)
                }
            },
            error = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(Modifier.wrapContentSize()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Book, contentDescription = null,
                        tint = Color(0xFFBDBDBD), modifier = Modifier.size(64.dp))
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(20.dp))

            // ── Title + author ────────────────────────────────────────────────
            Text(book.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black, lineHeight = 28.sp)

            if (!book.author.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(book.author, fontSize = 15.sp, color = Color(0xFF757575))
            }

            Spacer(Modifier.height(12.dp))

            // ── Category chip ─────────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChip(book.category.replaceFirstChar { it.uppercase() })
                book.subcategory?.let { CategoryChip(it.replaceFirstChar { c -> c.uppercase() }) }
                if (book.isDownloaded) {
                    CategoryChip("Offline", icon = Icons.Default.OfflinePin)
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Stats row ─────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                book.pageCount?.let { StatItem(label = "Pages", value = it.toString(), icon = Icons.Default.MenuBook) }
                book.fileSizeMb?.let { StatItem(label = "Size", value = "%.1f MB".format(it), icon = Icons.Default.Storage) }
                StatItem(label = "Lang", value = book.language.uppercase(), icon = Icons.Default.Language)
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE0E0E0))
            Spacer(Modifier.height(16.dp))

            // ── Description ───────────────────────────────────────────────────
            if (!book.description.isNullOrBlank()) {
                Text(
                    text = book.description,
                    fontSize = 14.sp,
                    color = Color(0xFF424242),
                    lineHeight = 22.sp,
                    maxLines = if (descriptionExpanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.animateContentSize()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (descriptionExpanded) "Show less" else "Show more",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier.clickable { descriptionExpanded = !descriptionExpanded }
                )
                Spacer(Modifier.height(24.dp))
            }

            // ── Download progress ─────────────────────────────────────────────
            when (downloadState) {
                DownloadState.QUEUED -> {
                    Text("Waiting to download…", fontSize = 13.sp, color = Color(0xFF757575))
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Color.Black,
                        trackColor = Color(0xFFE0E0E0)
                    )
                    Spacer(Modifier.height(16.dp))
                }
                DownloadState.DOWNLOADING -> {
                    val pct = (downloadProgress * 100).toInt()
                    Text("Downloading… $pct%", fontSize = 13.sp, color = Color(0xFF757575))
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Color.Black,
                        trackColor = Color(0xFFE0E0E0)
                    )
                    Spacer(Modifier.height(16.dp))
                }
                DownloadState.FAILED -> {
                    Text(
                        "Download failed. Tap below to retry.",
                        fontSize = 13.sp,
                        color = Color(0xFFD32F2F)
                    )
                    Spacer(Modifier.height(12.dp))
                }
                else -> {}
            }

            // ── Action buttons ────────────────────────────────────────────────
            val (buttonLabel, buttonIcon) = when (downloadState) {
                DownloadState.DOWNLOADED -> "Read Offline" to Icons.Default.MenuBook
                DownloadState.DOWNLOADING -> "Downloading…" to Icons.Default.Download
                DownloadState.QUEUED -> "Queued…" to Icons.Default.Download
                DownloadState.FAILED -> "Retry Download" to Icons.Default.Download
                DownloadState.IDLE -> "Download & Read" to Icons.Default.Download
            }

            Button(
                onClick = onDownloadAndRead,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isDownloading,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black,
                    contentColor   = Color.White,
                    disabledContainerColor = Color(0xFF9E9E9E)
                )
            ) {
                Icon(
                    imageVector = buttonIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(text = buttonLabel, fontSize = 15.sp)
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = onReadOnline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Read Online", fontSize = 15.sp)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun CategoryChip(label: String, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .border(1.dp, Color.Black, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.Black)
        }
        Text(label, fontSize = 12.sp, color = Color.Black)
    }
}

@Composable
private fun StatItem(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = Color(0xFF757575), modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
        Text(label, fontSize = 11.sp, color = Color(0xFF9E9E9E))
    }
}
