package com.vraj.edubook.ui.reader

import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.vraj.edubook.util.Constants
import com.github.barteksc.pdfviewer.PDFView
import com.github.barteksc.pdfviewer.util.FitPolicy
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: String,
    startPage: Int,
    onBack: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Back press: close AI sheet first; otherwise exit reader
    BackHandler {
        if (state.showAiSheet) viewModel.hideAiSheet()
        else onBack()
    }

    // Lock to portrait during reading
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Load PDF on first composition
    val filesDir = remember { context.filesDir }
    androidx.compose.runtime.LaunchedEffect(bookId) {
        viewModel.loadReader(bookId, startPage, filesDir)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (state.nightMode) Color.Black else Color.White)
    ) {
        when {
            state.isLoadingPdf -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = if (state.nightMode) Color.White else Color.Black
                )
            }

            state.pdfError != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Failed to load PDF",
                        color = if (state.nightMode) Color.White else Color.Black,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.pdfError ?: "",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = { viewModel.loadReader(bookId, startPage, context.filesDir) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.nightMode) Color.White else Color.Black
                        )
                    ) {
                        Text(
                            "Retry",
                            color = if (state.nightMode) Color.White else Color.Black
                        )
                    }
                }
            }

            state.pdfFilePath != null -> {
                PdfViewer(
                    filePath = state.pdfFilePath!!,
                    startPage = startPage,
                    nightMode = state.nightMode,
                    isHorizontal = state.scrollDirection == ScrollDirection.HORIZONTAL,
                    onPageChanged = { page, total -> viewModel.onPageChanged(page + 1, total) },
                    onError = { viewModel.onPdfError(it) },
                    onTap = { viewModel.toggleToolbar() }
                )
            }
        }

        // Top toolbar
        AnimatedVisibility(
            visible = state.toolbarVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it }
        ) {
            ReaderToolbar(
                title = state.bookTitle,
                isBookmarked = state.isCurrentPageBookmarked,
                nightMode = state.nightMode,
                onBack = onBack,
                onBookmark = { viewModel.toggleBookmark() },
                onAiClick = {
                    viewModel.showAiSheet()
                    scope.launch { sheetState.show() }
                },
                onToggleNightMode = { viewModel.toggleNightMode() },
                onToggleScrollDirection = { viewModel.toggleScrollDirection() }
            )
        }

        // Bottom annotation toolbar
        AnimatedVisibility(
            visible = state.toolbarVisible && state.pdfFilePath != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it }
        ) {
            AnnotationToolbar(
                activeTool = state.activeAnnotationTool,
                activeColor = state.activeHighlightColor,
                onSelectTool = { viewModel.setAnnotationTool(it) },
                onSelectColor = { viewModel.setHighlightColor(it) }
            )
        }
    }

    // AI bottom sheet
    if (state.showAiSheet) {
        AiAssistantSheet(
            sheetState = sheetState,
            messages = state.chatMessages,
            isLoading = state.isAiLoading,
            currentPage = state.currentPage,
            bookTitle = state.bookTitle,
            onSend = { viewModel.askAi(it) },
            onClear = { viewModel.clearChat() },
            onDismiss = { viewModel.hideAiSheet() }
        )
    }
}

@Composable
private fun PdfViewer(
    filePath: String,
    startPage: Int,
    nightMode: Boolean,
    isHorizontal: Boolean,
    onPageChanged: (Int, Int) -> Unit,
    onError: (Throwable) -> Unit,
    onTap: () -> Unit,
) {
    // Use key to force recreation of AndroidView if filePath or orientation changes.
    // This ensures a clean .load() call and prevents state issues with the native view.
    key(filePath, isHorizontal) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PDFView(ctx, null).apply {
                    // Initial setup
                    setBackgroundColor(if (nightMode) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            },
            update = { pdfView ->
                val file = File(filePath)
                if (!file.exists()) {
                    onError(Exception("File not found at $filePath"))
                    return@AndroidView
                }

                // If we've already loaded this file in this view instance, just update night mode.
                // Otherwise, perform the full load.
                if (pdfView.tag != filePath) {
                    pdfView.fromFile(file)
                        .defaultPage(maxOf(0, startPage - 1))
                        .swipeHorizontal(isHorizontal)
                        .pageSnap(true)
                        .autoSpacing(true)
                        .pageFling(isHorizontal)
                        .pageFitPolicy(FitPolicy.WIDTH)
                        .nightMode(nightMode)
                        .enableAnnotationRendering(true)
                        .enableAntialiasing(true)
                        .onPageChange { page, pageCount -> onPageChanged(page, pageCount) }
                        .onError { t -> onError(t) }
                        .onTap { onTap(); false }
                        .load()
                    
                    pdfView.tag = filePath
                } else {
                    pdfView.setNightMode(nightMode)
                }
            }
        )
    }
}

@Composable
private fun ReaderToolbar(
    title: String,
    isBookmarked: Boolean,
    nightMode: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onAiClick: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleScrollDirection: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val bg = if (nightMode) Color(0xCC000000) else Color(0xCCFFFFFF)
    val fg = if (nightMode) Color.White else Color.Black

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = fg)
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Medium,
            color = fg,
            fontSize = 15.sp
        )
        IconButton(onClick = onBookmark) {
            Icon(
                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = "Bookmark",
                tint = if (isBookmarked) Color(0xFFFFC107) else fg
            )
        }
        IconButton(onClick = onAiClick) {
            Icon(Icons.Default.Psychology, contentDescription = "AI Assistant", tint = fg)
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = fg)
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(if (nightMode) "Day Mode" else "Night Mode") },
                    leadingIcon = {
                        Icon(
                            if (nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null
                        )
                    },
                    onClick = { showMenu = false; onToggleNightMode() }
                )
                DropdownMenuItem(
                    text = { Text("Toggle Scroll Direction") },
                    leadingIcon = { Icon(Icons.Default.SwapVert, contentDescription = null) },
                    onClick = { showMenu = false; onToggleScrollDirection() }
                )
            }
        }
    }
}

@Composable
private fun AnnotationToolbar(
    activeTool: AnnotationTool,
    activeColor: HighlightColor,
    onSelectTool: (AnnotationTool) -> Unit,
    onSelectColor: (HighlightColor) -> Unit,
) {
    val bg = Color(0xF5FFFFFF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(bg)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tool buttons
            AnnotationToolButton(
                icon = { Icon(Icons.Default.Highlight, contentDescription = "Highlight", modifier = Modifier.size(20.dp)) },
                selected = activeTool == AnnotationTool.HIGHLIGHT,
                onClick = {
                    onSelectTool(if (activeTool == AnnotationTool.HIGHLIGHT) AnnotationTool.NONE else AnnotationTool.HIGHLIGHT)
                }
            )
            AnnotationToolButton(
                icon = { Icon(Icons.Default.Create, contentDescription = "Pen", modifier = Modifier.size(20.dp)) },
                selected = activeTool == AnnotationTool.PEN,
                onClick = {
                    onSelectTool(if (activeTool == AnnotationTool.PEN) AnnotationTool.NONE else AnnotationTool.PEN)
                }
            )

            Spacer(Modifier.width(8.dp))

            // Color swatches — only visible when highlight or pen is active
            if (activeTool == AnnotationTool.HIGHLIGHT || activeTool == AnnotationTool.PEN) {
                HighlightColor.entries.forEach { color ->
                    ColorSwatch(
                        hex = color.hex,
                        selected = activeColor == color,
                        onClick = { onSelectColor(color) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnotationToolButton(
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color.Black else Color.Transparent)
            .border(1.dp, if (selected) Color.Black else Color(0xFFDDDDDD), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(20.dp)) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides if (selected) Color.White else Color.Black
            ) {
                icon()
            }
        }
    }
}

@Composable
private fun ColorSwatch(hex: String, selected: Boolean, onClick: () -> Unit) {
    val color = remember(hex) {
        val c = android.graphics.Color.parseColor(hex)
        Color(c)
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(2.dp, Color.Black, CircleShape)
                else Modifier.border(1.dp, Color(0xFFCCCCCC), CircleShape)
            )
            .clickable(onClick = onClick)
    )
}
