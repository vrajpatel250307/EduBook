package com.vraj.edubook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.vraj.edubook.domain.model.Book

private val CardShape = RoundedCornerShape(8.dp)

@Composable
fun BookCard(
    book: Book,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        // Cover image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(CardShape)
        ) {
            SubcomposeAsyncImage(
                model = book.coverUrl,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { BookCoverPlaceholder() },
                error   = { BookCoverPlaceholder() }
            )

            // Downloaded badge
            if (book.isDownloaded) {
                Icon(
                    imageVector = Icons.Default.DownloadDone,
                    contentDescription = "Downloaded",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .padding(2.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = book.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = Color.Black,
            lineHeight = 17.sp
        )

        if (!book.author.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = book.author,
                fontSize = 11.sp,
                color = Color(0xFF9E9E9E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookCoverPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE0E0E0)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Book,
            contentDescription = null,
            tint = Color(0xFFBDBDBD),
            modifier = Modifier.size(36.dp)
        )
    }
}

// ── Continue Reading Card ─────────────────────────────────────────────────────

@Composable
fun ContinueReadingCard(
    item: com.vraj.edubook.domain.model.ContinueReadingItem,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(220.dp)
            .height(120.dp)
            .clickable(onClick = onContinueClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Thumbnail
            SubcomposeAsyncImage(
                model = item.book.coverUrl,
                contentDescription = item.book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp)),
                loading = { BookCoverPlaceholder() },
                error   = { BookCoverPlaceholder() }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = item.book.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.Black,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Page ${item.currentPage} of ${item.totalPages}",
                        fontSize = 11.sp,
                        color = Color(0xFF757575)
                    )
                }

                Column {
                    // Progress bar
                    LinearProgressIndicator(
                        progress = { (item.percentComplete / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color.Black,
                        trackColor = Color(0xFFE0E0E0)
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Continue",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )
                }
            }
        }
    }
}
