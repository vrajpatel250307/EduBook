package com.vraj.edubook.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ── Core shimmer brush ─────────────────────────────────────────────────────────

@Composable
fun shimmerBrush(widthPx: Float = 600f): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateX by transition.animateFloat(
        initialValue = -widthPx,
        targetValue  = widthPx * 2,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shimmerColors = listOf(
        Color(0xFFE8E8E8),
        Color(0xFFF5F5F5),
        Color(0xFFE8E8E8),
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start  = Offset(translateX, 0f),
        end    = Offset(translateX + widthPx, 0f)
    )
}

// ── Generic shimmer box ────────────────────────────────────────────────────────

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(shimmerBrush())
    )
}

// ── Book card skeleton ─────────────────────────────────────────────────────────

@Composable
fun BookCardSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(120.dp)) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            cornerRadius = 8.dp
        )
        Spacer(Modifier.height(8.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp))
        Spacer(Modifier.height(4.dp))
        ShimmerBox(modifier = Modifier.width(80.dp).height(11.dp))
    }
}

// ── Continue reading card skeleton ─────────────────────────────────────────────

@Composable
fun ContinueReadingCardSkeleton(modifier: Modifier = Modifier) {
    ShimmerBox(
        modifier = modifier
            .width(220.dp)
            .height(120.dp),
        cornerRadius = 10.dp
    )
}

// ── Home feed shimmer (full loading state) ─────────────────────────────────────

@Composable
fun HomeFeedSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp)
    ) {
        repeat(3) {
            // Section header placeholder
            ShimmerBox(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .width(140.dp)
                    .height(18.dp)
            )
            Spacer(Modifier.height(14.dp))

            // Horizontal row of card skeletons
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false
            ) {
                items(5) {
                    BookCardSkeleton()
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

// ── Offline library list skeleton ──────────────────────────────────────────────

@Composable
fun LibraryListSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(6) {
            LibraryItemSkeleton()
        }
    }
}

@Composable
private fun LibraryItemSkeleton() {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(
            modifier = Modifier.width(56.dp).height(72.dp),
            cornerRadius = 4.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp))
            Spacer(Modifier.height(6.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.5f).height(11.dp))
            Spacer(Modifier.height(8.dp))
            ShimmerBox(modifier = Modifier.width(80.dp).height(11.dp))
        }
        ShimmerBox(modifier = Modifier.width(24.dp).height(24.dp), cornerRadius = 4.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 80.dp)
            .height(1.dp)
            .background(Color(0xFFF0F0F0))
    )
}
