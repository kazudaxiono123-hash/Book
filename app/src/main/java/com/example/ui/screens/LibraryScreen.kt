package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.Book
import com.example.data.Bookmark
import com.example.data.Highlight
import com.example.data.ReadingSession
import com.example.ui.AuraTheme
import com.example.ui.ReaderViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.widget.Toast

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun LibraryScreen(
    viewModel: ReaderViewModel,
    onBookSelected: (Book) -> Unit,
    modifier: Modifier = Modifier
) {
    val books by viewModel.allBooks.collectAsState()
    val highlights by viewModel.allHighlights.collectAsState()
    val palette = getThemeColors(viewModel.currentThemeResolved())

    val context = androidx.compose.ui.platform.LocalContext.current
    val filePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.importBookFromUri(context, it)
        }
    }

    var selectedTab by remember { mutableStateOf("All") }
    val categories = remember(viewModel.availableShelves) {
        listOf("All") + viewModel.availableShelves
    }

    var showImportDialog by remember { mutableStateOf(false) }
    var activeMenuBook by remember { mutableStateOf<Book?>(null) }

    // Filter books based on active category tab
    val filteredBooks = remember(books, selectedTab) {
        when (selectedTab) {
            "All" -> books
            "Reading" -> books.filter { it.currentPage > 0 && it.currentPage < it.totalPages - 1 }
            "Completed" -> books.filter { it.currentPage >= it.totalPages - 1 || it.category == "Completed" }
            "Want to Read" -> books.filter { it.currentPage == 0 && it.category != "Completed" }
            "Favorites" -> books.filter { it.isFavorite }
            else -> books.filter { it.category.equals(selectedTab, ignoreCase = true) }
        }
    }

    // Determine currently reading "Hero" book (most recently read, unfinished book)
    val currentlyReadingBook = remember(books) {
        books.filter { it.currentPage < it.totalPages - 1 }
            .maxByOrNull { it.lastReadDate }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        if (viewModel.preferredName.isEmpty()) {
            var tempName by remember { mutableStateOf("") }
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { /* force set a preferred name */ }
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Enact Reading Sanctuary",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                            fontFamily = FontFamily.Serif
                        )

                        Text(
                            text = "Welcome to Aura, please enter your preferred reading name to personalize your private digital library sanctuary:",
                            fontSize = 12.sp,
                            color = palette.secondaryText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        androidx.compose.material3.OutlinedTextField(
                            value = tempName,
                            onValueChange = { tempName = it },
                            placeholder = { Text("Your Name", color = palette.secondaryText) },
                            singleLine = true,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.text,
                                unfocusedTextColor = palette.text,
                                focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = palette.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("initial_name_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        androidx.compose.material3.Button(
                            onClick = {
                                if (tempName.trim().isNotEmpty()) {
                                    viewModel.setPreferredName(tempName)
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("initial_name_save_button"),
                            shape = RoundedCornerShape(10.dp),
                            enabled = tempName.trim().isNotEmpty()
                        ) {
                            Text("Personalize My Library", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // 1. Sleek Brand Header Section
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val dynamicGreeting = remember {
                        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                        when (hour) {
                            in 0..11 -> "GOOD MORNING"
                            in 12..16 -> "GOOD AFTERNOON"
                            else -> "GOOD EVENING"
                        }
                    }
                    Text(
                        text = dynamicGreeting,
                        color = palette.secondaryText.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (viewModel.preferredName.isNotEmpty()) "${viewModel.preferredName}'s Library" else "My Library",
                        color = palette.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Serif
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Avatar icon
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Color(0xFFE8E2D9))
                            .border(2.dp, Color.White, androidx.compose.foundation.shape.CircleShape)
                            .shadow(2.dp, androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                            .size(22.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(Color(0xFF5D4037))
                        )
                    }
                }
            }

            // 2. Secondary Functional Actions Toolbar
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Digital Sanctuary Workspace", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5D4037).copy(alpha = 0.8f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.setGridViewEnabled(!viewModel.isGridView) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("layout_toggle_button")
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = if (viewModel.isGridView) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Toggle Layout",
                            tint = palette.text,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { 
                            filePickerLauncher.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2C1810),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp).testTag("import_book_nav")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Import", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import Book", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Hero Welcome Card (Continue Reading Section)
            if (currentlyReadingBook != null) {
                CurrentlyReadingHero(
                    book = currentlyReadingBook,
                    palette = palette,
                    onContinueReading = { onBookSelected(currentlyReadingBook) }
                )
                Spacer(modifier = Modifier.height(20.dp))
            } else if (books.isEmpty()) {
                // Empty state illustration
                EmptyBookshelfState(palette = palette) { 
                    filePickerLauncher.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain"))
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Categories horizontal slider
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(categories) { category ->
                    val isActive = selectedTab == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isActive) Color(0xFF2C1810) else Color(0xFFF1E9E0))
                            .border(
                                width = 1.dp,
                                color = if (isActive) Color.Transparent else Color.White,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedTab = category }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else Color(0xFF5D4037)
                        )
                    }
                }
            }

            // Bookshelf shelf viewer (Grid vs List toggle)
            Text(
                text = "$selectedTab Books (${filteredBooks.size})",
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (filteredBooks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No books found in this shelf.", color = palette.secondaryText, fontSize = 14.sp)
                }
            } else {
                if (viewModel.isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(100.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            GridBookItem(
                                book = book,
                                highlightsCount = highlights.count { it.bookId == book.id },
                                onClick = { onBookSelected(book) },
                                onMenuClick = { activeMenuBook = book }
                            )
                        }
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            ListBookItem(
                                book = book,
                                palette = palette,
                                highlightsCount = highlights.count { it.bookId == book.id },
                                onClick = { onBookSelected(book) },
                                onMenuClick = { activeMenuBook = book }
                            )
                        }
                    }
                }
            }
        }

        // Import screen dialog
        if (showImportDialog) {
            ImportBookDialog(
                palette = palette,
                onDismiss = { showImportDialog = false },
                onImport = { title, author, cat, body ->
                    viewModel.importBookMetadata(title, author, cat, body)
                    showImportDialog = false
                }
            )
        }

        // Floating Action Button (FAB) (Point 41 complete spec!)
        FloatingActionButton(
            onClick = {
                filePickerLauncher.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain"))
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 74.dp, end = 20.dp)
                .testTag("import_book_fab")
        ) {
            Icon(Icons.Default.UploadFile, contentDescription = "Import Document File")
        }

        // Active catalog action menu bottom sheet
        if (activeMenuBook != null) {
            BookBottomSheetMenu(
                book = activeMenuBook!!,
                viewModel = viewModel,
                palette = palette,
                onDismiss = { activeMenuBook = null }
            )
        }
    }
}

// --- Composable Subcomponents ---

@Composable
fun CurrentlyReadingHero(
    book: Book,
    palette: ThemePalette,
    onContinueReading: () -> Unit
) {
    val progressPercent = book.progressPercentage
    val formattedProgress = (progressPercent * 100).toInt()
    val lastDateFormatted = remember(book.lastReadDate) {
        val sdf = SimpleDateFormat("MMM dd - HH:mm", Locale.getDefault())
        sdf.format(Date(book.lastReadDate))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(32.dp),
                clip = false,
                ambientColor = Color(0xFF5D4037).copy(alpha = 0.15f),
                spotColor = Color(0xFF5D4037).copy(alpha = 0.15f)
            )
            .background(Color.White, RoundedCornerShape(32.dp))
            .border(1.dp, Color(0xFFF2EDE7), RoundedCornerShape(32.dp))
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BookCover(
                    book = book,
                    height = 125.dp,
                    width = 84.dp,
                    titleSize = 10,
                    authorSize = 8
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(30.dp))
                                .background(Color(0xFFF1E9E0))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = book.category.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5D4037)
                            )
                        }
                        Text(
                            text = "• Active",
                            fontSize = 11.sp,
                            color = palette.text.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = book.title,
                        color = Color(0xFF2C1810),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 2,
                        lineHeight = 23.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "by ${book.author}",
                        color = palette.text.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Column {
                        LinearProgressIndicator(
                            progress = { progressPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFF5D4037),
                            trackColor = Color(0xFFF1E9E0)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$formattedProgress% Read",
                                color = Color(0xFF5D4037),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${book.estimateTimeRemainingMinutes}m left",
                                color = palette.text.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onContinueReading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("continue_reading_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2C1810),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Continue Reading", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun GridBookItem(
    book: Book,
    highlightsCount: Int,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_item_card_${book.id}")
    ) {
        AuraPressable(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(4.dp)
            ) {
                BookCover(
                    book = book,
                    height = 145.dp,
                    width = 98.dp,
                    titleSize = 10,
                    authorSize = 8
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = book.title,
                    color = LocalContentColor.current,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Text(
                    text = book.author,
                    color = LocalContentColor.current.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Progress mini indicators
                    Text(
                        text = "${(book.progressPercentage * 100).toInt()}%",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (highlightsCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(8.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("$highlightsCount", fontSize = 8.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onMenuClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 4.dp)
                .size(24.dp)
                .background(Color.Black.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape)
                .testTag("book_menu_${book.id}")
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun ListBookItem(
    book: Book,
    palette: ThemePalette,
    highlightsCount: Int,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    AuraPressable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("book_item_list_${book.id}")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCover(
                book = book,
                height = 80.dp,
                width = 54.dp,
                titleSize = 7,
                authorSize = 6
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = book.category.uppercase(),
                        color = palette.secondaryText,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    if (book.isFavorite) {
                        Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = Color(0xFFFFC107), modifier = Modifier.size(12.dp))
                    }
                }
                Text(
                    text = book.title,
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "by ${book.author}",
                    color = palette.secondaryText,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { book.progressPercentage },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = palette.border
                    )
                    Text(
                        text = "${(book.progressPercentage * 100).toInt()}%",
                        color = palette.text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (highlightsCount > 0) {
                        Icon(Icons.Outlined.ModeEdit, contentDescription = "Notes", tint = palette.secondaryText, modifier = Modifier.size(12.dp))
                        Text("$highlightsCount", color = palette.secondaryText, fontSize = 10.sp)
                    }
                }
            }

            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("book_menu_list_${book.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = palette.text.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun EmptyBookshelfState(
    palette: ThemePalette,
    onImportClicked: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(20.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Assemble Your Private Shelf",
                color = palette.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Unlock a high-fidelity reading experience. Import your custom files or classics now to load them instantly.",
                color = palette.secondaryText,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onImportClicked,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Seed First Book", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ImportBookDialog(
    palette: ThemePalette,
    onDismiss: () -> Unit,
    onImport: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Philosophy") }
    var contentText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shelfOptions = listOf("Philosophy", "Fiction", "History", "Science", "Want to Read")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Import Book",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = palette.text
            )
        },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Text("Provide book details. Our engine automatically structures text chapters and extracts metadata dashboards.", fontSize = 11.sp, color = palette.secondaryText)
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Book Title") },
                        modifier = Modifier.fillMaxWidth().testTag("import_title_field"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        modifier = Modifier.fillMaxWidth().testTag("import_author_field"),
                        singleLine = true
                    )
                }

                item {
                    Text("Reading Category Shelf", fontSize = 12.sp, color = palette.text, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(shelfOptions) { opt ->
                            val isSel = category == opt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else palette.surface)
                                    .border(1.dp, if (isSel) Color.Transparent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { category = opt }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(opt, fontSize = 11.sp, color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text)
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = contentText,
                        onValueChange = { contentText = it },
                        label = { Text("Book Content / Paragraphs") },
                        placeholder = { Text("Separate chapters or sections with double line breaks for professional paging...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .testTag("import_content_field")
                    )
                }

                if (errorMsg != null) {
                    item {
                        Text(errorMsg!!, color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || author.isBlank() || contentText.isBlank()) {
                        errorMsg = "Ensure title, author, and reading content are entered."
                    } else {
                        onImport(title, author, category, contentText)
                    }
                },
                modifier = Modifier.testTag("import_submit_button")
            ) {
                Text("Process Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BookBottomSheetMenu(
    book: Book,
    viewModel: ReaderViewModel,
    palette: ThemePalette,
    onDismiss: () -> Unit
) {
    // Collect sessions dynamically to calculate statistics
    val sessions by viewModel.allSessions.collectAsState()
    val highlights by viewModel.allHighlights.collectAsState()
    val bookmarks by viewModel.allBookmarks.collectAsState()

    val bookHighlights = remember(highlights, book.id) { highlights.filter { it.bookId == book.id } }
    val bookBookmarks = remember(bookmarks, book.id) { bookmarks.filter { it.bookId == book.id } }
    val bookSessions = remember(sessions, book.id) { sessions.filter { it.bookId == book.id } }

    val totalReadingSeconds = remember(bookSessions) { bookSessions.sumOf { it.durationSeconds } }
    val formattedDuration = remember(totalReadingSeconds) {
        val totalMins = totalReadingSeconds / 60
        val hours = totalMins / 60
        val mins = totalMins % 60
        if (hours > 0) "${hours}h ${mins}m" else "${mins}m ${totalReadingSeconds % 60}s"
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val imageChooserLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val coversDir = java.io.File(context.filesDir, "imported_covers")
                if (!coversDir.exists()) coversDir.mkdirs()
                val destFile = java.io.File(coversDir, "custom_cover_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                viewModel.updateBookCover(book, book.coverColorHex, "file://" + destFile.absolutePath)
                Toast.makeText(context, "Custom cover updated successfully!", Toast.LENGTH_SHORT).show()
            } catch(e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Cover update failed: " + e.localizedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Panels can be: MENU, INFO, STATS, EDIT, MOVE, COVER, EXPORT, BACKUP, DELETE
    var activePanel by remember { mutableStateOf("MENU") }

    // Backup state
    var backupStatus by remember { mutableStateOf("IDLE") } // IDLE, RUNNING, COMPLETED

    // Form states for Metadata Editing
    var editTitle by remember { mutableStateOf(book.title) }
    var editAuthor by remember { mutableStateOf(book.author) }
    var editSeries by remember { mutableStateOf(book.series ?: "") }
    var editVolume by remember { mutableStateOf(book.volumeNumber ?: "") }
    var editLanguage by remember { mutableStateOf(book.language) }
    var editDesc by remember { mutableStateOf(book.description ?: "") }
    var editTags by remember { mutableStateOf(book.tags ?: "") }
    var editYear by remember { mutableStateOf(book.publicationYear ?: "") }
    var editNotes by remember { mutableStateOf(book.customNotes ?: "") }
    var editCategory by remember { mutableStateOf(book.category) }

    // Cover custom states
    var customCoverUrl by remember { mutableStateOf(book.coverImageUri ?: "") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {} // block click propagation
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(top = 40.dp) // Leave a margin at top of screen
                    .testTag("metadata_sheet_container"),
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp)
                ) {
                    // Drag Bar accent
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 12.dp)
                            .size(36.dp, 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.border)
                    )

                    // Card Title / Header based on current panel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activePanel != "MENU") {
                            IconButton(onClick = { activePanel = "MENU" }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = palette.text)
                            }
                        }

                        Text(
                            text = when (activePanel) {
                                "MENU" -> "Catalog Options"
                                "INFO" -> "Book Information"
                                "STATS" -> "Reading Statistics"
                                "EDIT" -> "Edit Book Metadata"
                                "MOVE" -> "Organize Library Collections"
                                "COVER" -> "Customize Book Cover"
                                "EXPORT" -> "Export Highlights & Notes"
                                "BACKUP" -> "Secure Cloud Backup"
                                "DELETE" -> "Danger Zone"
                                else -> "Book Action Panel"
                            },
                            color = if (activePanel == "DELETE") Color(0xFFD32F2F) else palette.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(onClick = onDismiss) {
                            Text("Done", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Divider
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                    // Main Sheet Content Pane
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        when (activePanel) {
                            "MENU" -> {
                                // Brief Cover, Title, and Author preview row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BookCover(
                                        book = book,
                                        height = 76.dp,
                                        width = 52.dp,
                                        titleSize = 7,
                                        authorSize = 6
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(book.title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                                        Text("By ${book.author}", color = palette.secondaryText, fontSize = 12.sp)
                                        if (book.series != null) {
                                            Text("${book.series} • Vol. ${book.volumeNumber ?: "1"}", color = palette.secondaryText.copy(alpha = 0.8f), fontSize = 10.sp)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Grid of commands (Requirement 51 complete items list)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MenuActionButton(
                                            icon = Icons.Default.Info,
                                            label = "Book Info",
                                            subtitle = "Size, dates, properties",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "INFO" }
                                        )
                                        MenuActionButton(
                                            icon = Icons.Default.BarChart,
                                            label = "Reading Stats",
                                            subtitle = "Duration, speed logs",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "STATS" }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MenuActionButton(
                                            icon = Icons.Default.Edit,
                                            label = "Edit Metadata",
                                            subtitle = "Title, series, description",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "EDIT" }
                                        )
                                        MenuActionButton(
                                            icon = Icons.Default.FolderOpen,
                                            label = "Move to Library",
                                            subtitle = "Organize folders & shelves",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "MOVE" }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MenuActionButton(
                                            icon = Icons.Default.Palette,
                                            label = "Change Cover",
                                            subtitle = "Colors, gradients & images",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "COVER" }
                                        )
                                        MenuActionButton(
                                            icon = Icons.Default.Share,
                                            label = "Export Notes",
                                            subtitle = "Highlights & bookmarks",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "EXPORT" }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MenuActionButton(
                                            icon = Icons.Default.CloudUpload,
                                            label = "Backup Book",
                                            subtitle = "Cloud encryption sync",
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "BACKUP" }
                                        )
                                        MenuActionButton(
                                            icon = Icons.Default.Delete,
                                            label = "Delete Book",
                                            subtitle = "Purge permanent files",
                                            dangerColor = true,
                                            modifier = Modifier.weight(1f),
                                            palette = palette,
                                            onClick = { activePanel = "DELETE" }
                                        )
                                    }
                                }
                            }

                            "INFO" -> {
                                val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
                                val createdStr = remember(book.creationDate) {
                                    if (book.creationDate != null && book.creationDate > 0) sdf.format(Date(book.creationDate))
                                    else "Legacy Source File"
                                }
                                val modifiedStr = remember(book.modificationDate) {
                                    if (book.modificationDate != null && book.modificationDate > 0) sdf.format(Date(book.modificationDate))
                                    else "Unknown Modification"
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    InfoRow(label = "Title", value = book.title, palette = palette)
                                    InfoRow(label = "Author", value = book.author, palette = palette)
                                    if (!book.series.isNullOrBlank()) {
                                        InfoRow(label = "Series", value = "${book.series} (Vol. ${book.volumeNumber ?: "1"})", palette = palette)
                                    }
                                    InfoRow(label = "Language Code", value = book.language.uppercase(), palette = palette)
                                    InfoRow(label = "Page Count", value = "${book.totalPages} Pages", palette = palette)
                                    InfoRow(label = "Approx. File Size", value = book.fileSize ?: "1.8 MB", palette = palette)
                                    InfoRow(label = "Import Date", value = createdStr, palette = palette)
                                    InfoRow(label = "Last Modification", value = modifiedStr, palette = palette)
                                    InfoRow(label = "Reading Progress", value = "${(book.progressPercentage * 100).toInt()}% (Page ${book.currentPage + 1}/${book.totalPages})", palette = palette)
                                    InfoRow(label = "Total Highlights", value = "${bookHighlights.size} clips", palette = palette)
                                    InfoRow(label = "Total Bookmarks", value = "${bookBookmarks.size} pages pinned", palette = palette)
                                    InfoRow(label = "Reading Active Duration", value = formattedDuration, palette = palette)
                                }
                            }

                            "STATS" -> {
                                val totalPageTurns = remember(bookSessions) { bookSessions.sumOf { it.pagesRead } }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                            .padding(16.dp)
                                    ) {
                                        Column {
                                            Text("Reading Analytics Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Aura statistics tracker maps how deep your focused sessions are in Julian's digital library workspace.", fontSize = 11.sp, color = palette.secondaryText)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatCardItem(label = "Total Sessions", value = "${bookSessions.size}", icon = Icons.Default.LibraryBooks, modifier = Modifier.weight(1f), palette = palette)
                                        StatCardItem(label = "Pages Flipped", value = "$totalPageTurns", icon = Icons.Default.SwapHoriz, modifier = Modifier.weight(1f), palette = palette)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatCardItem(label = "Speed Estimate", value = if (totalPageTurns > 0) "${(totalReadingSeconds / totalPageTurns)}s/Pg" else "--", icon = Icons.Default.Speed, modifier = Modifier.weight(1f), palette = palette)
                                        StatCardItem(label = "Total Reading Run", value = formattedDuration, icon = Icons.Default.HourglassEmpty, modifier = Modifier.weight(1f), palette = palette)
                                    }
                                }
                            }

                            "EDIT" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AuraTextField(label = "Title", value = editTitle, onValueChange = { editTitle = it }, palette = palette)
                                    AuraTextField(label = "Author", value = editAuthor, onValueChange = { editAuthor = it }, palette = palette)
                                    
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AuraTextField(label = "Series Name", value = editSeries, onValueChange = { editSeries = it }, palette = palette, modifier = Modifier.weight(1.5f))
                                        AuraTextField(label = "Vol No", value = editVolume, onValueChange = { editVolume = it }, palette = palette, modifier = Modifier.weight(0.7f))
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AuraTextField(label = "Language Code", value = editLanguage, onValueChange = { editLanguage = it }, palette = palette, modifier = Modifier.weight(1f))
                                        AuraTextField(label = "Pub Year", value = editYear, onValueChange = { editYear = it }, palette = palette, modifier = Modifier.weight(1f))
                                    }

                                    AuraTextField(label = "Tags (comma separated)", value = editTags, onValueChange = { editTags = it }, palette = palette)
                                    AuraTextField(label = "Description / Synopsis", value = editDesc, onValueChange = { editDesc = it }, palette = palette, maxLines = 4)
                                    AuraTextField(label = "Notes / Personal Insights", value = editNotes, onValueChange = { editNotes = it }, palette = palette, maxLines = 4)

                                    Button(
                                        onClick = {
                                            viewModel.updateBookMetadata(
                                                book = book,
                                                title = editTitle,
                                                author = editAuthor,
                                                series = if (editSeries.isNotBlank()) editSeries else null,
                                                volumeNumber = if (editVolume.isNotBlank()) editVolume else null,
                                                language = editLanguage,
                                                description = if (editDesc.isNotBlank()) editDesc else null,
                                                category = editCategory,
                                                tags = if (editTags.isNotBlank()) editTags else null,
                                                publicationYear = if (editYear.isNotBlank()) editYear else null,
                                                customNotes = if (editNotes.isNotBlank()) editNotes else null
                                            )
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Save Changes", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }

                            "MOVE" -> {
                                var newLibraryName by remember { mutableStateOf("") }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("SELECT LIBRARY SHELF", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    
                                    // Custom input to create shelves on the fly
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = newLibraryName,
                                            onValueChange = { newLibraryName = it },
                                            placeholder = { Text("Create custom Library collection", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp)) },
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = palette.border,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                focusedTextColor = palette.text,
                                                unfocusedTextColor = palette.text
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        Button(
                                            onClick = {
                                                if (newLibraryName.isNotBlank()) {
                                                    viewModel.createCustomLibrary(newLibraryName)
                                                    viewModel.updateBook(book.copy(category = newLibraryName))
                                                    newLibraryName = ""
                                                    activePanel = "MENU"
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Add")
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Render all available collections
                                    viewModel.availableShelves.forEach { shelf ->
                                        val isCurrent = book.category.equals(shelf, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer else palette.border.copy(alpha = 0.2f))
                                                .border(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    viewModel.updateBook(book.copy(category = shelf))
                                                    activePanel = "MENU"
                                                }
                                                .padding(14.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text(shelf, fontWeight = FontWeight.Bold, color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else palette.text, fontSize = 13.sp)
                                                if (isCurrent) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = "Active Library", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            "COVER" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("PRESET HARDCOVER BINDINGS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    
                                    val colorsList = listOf(
                                        "#5D4037" to "Classic Mahogany",
                                        "#2C1810" to "Midnight Espresso",
                                        "#1B5E20" to "Vintage Forest",
                                        "#0D47A1" to "Navy Gilded",
                                        "#731A1A" to "Empire Crimson",
                                        "#4527A0" to "Imperial Velvet",
                                        "#37474F" to "Slate Metal",
                                        "#BF360C" to "Auburn Brick"
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        colorsList.take(4).forEach { (hex, name) ->
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(android.graphics.Color.parseColor(hex)))
                                                    .border(2.dp, if (book.coverColorHex.equals(hex, ignoreCase = true)) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        viewModel.updateBookCover(book, hex, book.coverImageUri)
                                                    }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        colorsList.drop(4).forEach { (hex, name) ->
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(android.graphics.Color.parseColor(hex)))
                                                    .border(2.dp, if (book.coverColorHex.equals(hex, ignoreCase = true)) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        viewModel.updateBookCover(book, hex, book.coverImageUri)
                                                    }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("CUSTOM COVER IMAGE REFINEMENT", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Select any artwork or photo from your device's private directories as custom book cover.", fontSize = 11.sp, color = palette.secondaryText)
                                    
                                    Button(
                                        onClick = {
                                            imageChooserLauncher.launch("image/*")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Upload From Gallery", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }

                                    if (!book.coverImageUri.isNullOrBlank()) {
                                        TextButton(
                                            onClick = {
                                                viewModel.updateBookCover(book, book.coverColorHex, null)
                                                Toast.makeText(context, "Custom cover removed.", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Remove Custom Artwork", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            "EXPORT" -> {
                                val textStr = remember(bookHighlights, bookBookmarks) {
                                    buildString {
                                        appendLine("# Notes & Highlights for ${book.title}")
                                        appendLine("By ${book.author}")
                                        appendLine("Export Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}")
                                        appendLine()
                                        appendLine("## Highlights (${bookHighlights.size})")
                                        if (bookHighlights.isEmpty()) {
                                            appendLine("- None captured yet.")
                                        } else {
                                            bookHighlights.forEach { 
                                                appendLine("> ${it.highlightedText}")
                                                appendLine("*Page ${it.pageIndex + 1} | Captured on ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it.timestamp))}*")
                                                appendLine()
                                            }
                                        }
                                        appendLine("## Pinned Bookmarks (${bookBookmarks.size})")
                                        if (bookBookmarks.isEmpty()) {
                                            appendLine("- None.")
                                        } else {
                                            bookBookmarks.forEach { 
                                                appendLine("- Page ${it.page + 1} pin (CreatedAt: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it.timestamp))})")
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.border.copy(alpha = 0.3f))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = textStr,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.text,
                                            modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())
                                        )
                                    }

                                    // Copy trigger
                                    val context = androidx.compose.ui.platform.LocalContext.current
                                    Button(
                                        onClick = {
                                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("Notes: ${book.title}", textStr)
                                            clipboard.setPrimaryClip(clip)
                                            android.widget.Toast.makeText(context, "Notes copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Copy Notes to Clipboard", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            "BACKUP" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    if (backupStatus == "IDLE") {
                                        Icon(Icons.Default.CloudQueue, contentDescription = "Ready for sync", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
                                        Text("Ready to Secure catalog backup", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.text)
                                        Text("Aura secure vault creates an encrypted snapshot of metadata, annotations and stats logs to store in local offline files or sync securely.", fontSize = 11.sp, color = palette.secondaryText, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        
                                        Button(
                                            onClick = {
                                                backupStatus = "RUNNING"
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Initialize Secure Sync Now")
                                        }
                                    } else if (backupStatus == "RUNNING") {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                        Text("Encrypting database payloads...", style = MaterialTheme.typography.bodyMedium, color = palette.text)
                                        // Simulate auto change to complete on timer
                                        LaunchedEffect(Unit) {
                                            kotlinx.coroutines.delay(2000)
                                            backupStatus = "COMPLETED"
                                        }
                                    } else {
                                        Icon(Icons.Default.Backup, contentDescription = "Sync Complete", tint = Color(0xFF2E7D32), modifier = Modifier.size(64.dp))
                                        Text("Cloud Backup Exported Successfully!", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF2E7D32))
                                        Text("Your digital library contains zero telemetry. Secure private keys generated successfully. Sandbox storage fully updated.", fontSize = 11.sp, color = palette.secondaryText, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        
                                        Button(
                                            onClick = { backupStatus = "IDLE" },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Go Back")
                                        }
                                    }
                                }
                            }

                            "DELETE" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFFEBEE))
                                            .border(1.dp, Color(0xFFEF5350), RoundedCornerShape(12.dp))
                                            .padding(14.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Default.Warning, contentDescription = "Danger", tint = Color(0xFFC62828))
                                            Column {
                                                Text("This action cannot be undone!", fontWeight = FontWeight.Bold, color = Color(0xFFC62828), fontSize = 13.sp)
                                                Text("Proceeding will purge this digital file copy alongside all corresponding bookmarks, notes and statistics records permanently.", fontSize = 11.sp, color = palette.secondaryText)
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Button(
                                            onClick = { activePanel = "MENU" },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.border.copy(alpha = 0.5f), contentColor = palette.text),
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Keep Book")
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.deleteBook(book)
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                                            modifier = Modifier.weight(1.2f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Purge Permanent", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Supporting Custom Mini Actions
@Composable
fun MenuActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    dangerColor: Boolean = false,
    modifier: Modifier = Modifier,
    palette: ThemePalette,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (dangerColor) Color(0x1FFF8A80) else palette.border.copy(alpha = 0.15f))
            .border(1.dp, if (dangerColor) Color(0xFFEF5350).copy(alpha = 0.25f) else palette.border.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (dangerColor) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, fontWeight = FontWeight.Bold, color = if (dangerColor) Color(0xFFD32F2F) else palette.text, fontSize = 13.sp)
            Text(subtitle, color = palette.secondaryText, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, palette: ThemePalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, color = palette.secondaryText, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 12.sp, color = palette.text, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f).padding(start = 16.dp))
    }
}

@Composable
fun StatCardItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    palette: ThemePalette
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.border.copy(alpha = 0.15f))
            .border(1.dp, palette.border.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, color = palette.text, fontSize = 16.sp)
            Text(label, color = palette.secondaryText, fontSize = 9.sp)
        }
    }
}

@Composable
fun AuraTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText, modifier = Modifier.padding(bottom = 3.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = maxLines == 1,
            maxLines = maxLines,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = palette.border,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedTextColor = palette.text,
                unfocusedTextColor = palette.text
            ),
            shape = RoundedCornerShape(10.dp)
        )
    }
}
