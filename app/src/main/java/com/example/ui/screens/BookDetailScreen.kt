package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Book
import com.example.ui.ReaderViewModel

@Composable
fun BookDetailScreen(
    viewModel: ReaderViewModel,
    book: Book,
    onBack: () -> Unit,
    onStartReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = getThemeColors(viewModel.currentThemeResolved())
    val highlights by viewModel.currentBookHighlights.collectAsState()
    val bookmarks by viewModel.currentBookBookmarks.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            // Upper Top back navigation & favorite buttons
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("detail_back_button")
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                    }

                    Row {
                        IconButton(
                            onClick = { viewModel.toggleFavorite(book) },
                            modifier = Modifier
                                .testTag("detail_favorite_button")
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = if (book.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                                contentDescription = "Favorite",
                                tint = if (book.isFavorite) Color(0xFFFFC107) else palette.text
                            )
                        }
                    }
                }
            }

            // Big centered cover and title details
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BookCover(
                        book = book,
                        height = 240.dp,
                        width = 160.dp,
                        titleSize = 16,
                        authorSize = 12
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = book.title,
                        color = palette.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Text(
                        text = "Written by ${book.author}",
                        color = palette.secondaryText,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = book.category.uppercase(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // 4 Horizontal statistics cards: Progress, Highlights count, Bookmarks count, Total chapters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        value = "${(book.progressPercentage * 100).toInt()}%",
                        label = "Finished",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        value = "${highlights.size}",
                        label = "Highlights",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        value = "${bookmarks.size}",
                        label = "Bookmarks",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        value = "${book.totalPages}",
                        label = "Est. Pages",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Progress bar and details estimate
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Reading Status Dashboard",
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Currently on page ${book.currentPage + 1} of ${book.totalPages}",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                        Text(
                            text = "~${book.estimateTimeRemainingMinutes} mins remaining",
                            fontSize = 12.sp,
                            color = palette.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { book.progressPercentage },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = palette.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Description summary
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "Synopsis",
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = book.description ?: "Our AI is currently indexing this digital manual copy. Open the book to begin structure mapping and insights parsing.",
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            // Bookmarks Carousel
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Visual Bookmarks (${bookmarks.size})",
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    if (bookmarks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No bookmarks tagged inside.", fontSize = 12.sp, color = palette.secondaryText)
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(bookmarks) { bookmark ->
                                Box(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface)
                                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.jumpToPage(bookmark.page)
                                            onStartReading()
                                        }
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                            Text("PAGE ${bookmark.page + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.text)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = bookmark.chapter,
                                            fontSize = 11.sp,
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to jump",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Highlights
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "Book Annotations (${highlights.size})",
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    if (highlights.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("No text fragments annotated.", fontSize = 12.sp, color = palette.secondaryText)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            highlights.forEach { highlight ->
                                HighlightDetailCard(highlight = highlight, palette = palette, onDelete = {
                                    viewModel.removeHighlight(highlight.id)
                                })
                            }
                        }
                    }
                }
            }
        }

        // Bottom Fixed CTA Start Reading floating panel
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, palette.bg.copy(alpha = 0.95f), palette.bg)
                    )
                )
                .padding(20.dp)
        ) {
            Button(
                onClick = onStartReading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("detail_read_cta")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (book.currentPage > 0) "Continue Reading" else "Begin Reading",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun StatCard(
    value: String,
    label: String,
    palette: ThemePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = palette.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = palette.secondaryText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun HighlightDetailCard(
    highlight: com.example.data.Highlight,
    palette: ThemePalette,
    onDelete: () -> Unit
) {
    val indicatorColor = remember(highlight.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(highlight.colorHex))
        } catch (e: Exception) {
            Color(0x66FFEB3B)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .drawBehind {
                // Color strip on left to represent the highlight type
                drawRect(
                    color = indicatorColor.copy(alpha = 1f),
                    topLeft = androidx.compose.ui.geometry.Offset.Zero,
                    size = this.size.copy(width = 6.dp.toPx())
                )
            }
            .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PAGE ${highlight.pageIndex + 1} • ${highlight.chapterName}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.secondaryText
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Annotation", tint = palette.secondaryText.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"${highlight.highlightedText}\"",
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = palette.text,
                lineHeight = 16.sp
            )
            if (!highlight.noteText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.bg)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "My Insight: ${highlight.noteText}",
                        fontSize = 11.sp,
                        color = palette.text,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
