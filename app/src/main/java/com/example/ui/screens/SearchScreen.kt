package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun SearchScreen(
    viewModel: ReaderViewModel,
    onNavigateToBook: (Book, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = getThemeColors(viewModel.currentThemeResolved())
    val coroutineScope = rememberCoroutineScope()
    val matches = viewModel.searchMatches
    val isSearching = viewModel.searchIsSearching
    val popularCategories = listOf("Philosophy", "Fiction", "History", "Science", "Favorites")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Large Search Title
        Text(
            text = "Global Ledger Search",
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif
        )
        Text(
            text = "Instantly inspect contents, notes, and paragraphs across your private vault.",
            color = palette.secondaryText,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Text Search Field
        OutlinedTextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            placeholder = { Text("Search terms like 'Stoic', 'Reason', 'Daisy'...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.secondaryText) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("global_search_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.text,
                unfocusedTextColor = palette.text,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // State displays
        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Scanning books & annotations...", fontSize = 12.sp, color = palette.secondaryText)
                }
            }
        } else if (viewModel.searchQuery.isBlank()) {
            // Recent / Popular explore view
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text(
                    text = "Librarian Curation Filters",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.text,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularCategories.forEach { category ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { viewModel.onSearchQueryChanged(category) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(category, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.text)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(Icons.Outlined.FindInPage, contentDescription = null, modifier = Modifier.size(50.dp), tint = palette.secondaryText)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Search matching ledger database.", fontSize = 13.sp, color = palette.text, fontWeight = FontWeight.SemiBold)
                        Text("Matches will let you instantly warp to pages and start analyzing passages.", fontSize = 11.sp, color = palette.secondaryText, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        } else {
            // Results matching list
            Text(
                text = "${matches.size} Occurrences Found",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.secondaryText,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (matches.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Could not match query in current bookshelf database.", color = palette.secondaryText, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 90.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(matches) { match ->
                        RowSearchOccurrenceItem(match = match, palette = palette) {
                            coroutineScope.launch {
                                val clickedBook = viewModel.allBooks.value.find { it.id == match.bookId }
                                if (clickedBook != null) {
                                    onNavigateToBook(clickedBook, match.pageIndex)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowSearchOccurrenceItem(
    match: com.example.ui.SearchMatch,
    palette: ThemePalette,
    onWarp: () -> Unit
) {
    val coverColor = remember(match.coverColorHex) {
        try {
            Color(android.graphics.Color.parseColor(match.coverColorHex))
        } catch (e: Exception) {
            Color(0xFF2E5894)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onWarp)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniature cover marker
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(coverColor)
                    .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${match.bookTitle.uppercase()} • PAGE ${match.pageIndex + 1}",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = match.chapterName,
                        fontSize = 8.sp,
                        color = palette.secondaryText
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = match.paragraphText,
                    color = palette.text,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    fontStyle = FontStyle.Italic
                )
            }

            IconButton(onClick = onWarp, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Warp to Page", tint = palette.secondaryText)
            }
        }
    }
}
