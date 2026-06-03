package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Book
import com.example.data.Highlight
import com.example.ui.ReaderViewModel

@Composable
fun KnowledgeHubScreen(
    viewModel: ReaderViewModel,
    onWarpToBook: (Book, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = getThemeColors(viewModel.currentThemeResolved())
    val books by viewModel.allBooks.collectAsState()
    val allHighlights by viewModel.allHighlights.collectAsState()

    var activeColorFilter by remember { mutableStateOf("All Colors") }
    val colorFilterOptions = listOf(
        "All Colors",
        "Stoicism (Yellow)",
        "Concepts (Blue)",
        "Definitions (Green)",
        "Critiques (Red)"
    )

    // Map color descriptions to hex
    val hexOfSelectedFilter = remember(activeColorFilter) {
        when (activeColorFilter) {
            "Stoicism (Yellow)" -> "#FFEB3B"
            "Concepts (Blue)" -> "#03A9F4"
            "Definitions (Green)" -> "#4CAF50"
            "Critiques (Red)" -> "#E91E63"
            else -> "All"
        }
    }

    val filteredHighlights = remember(allHighlights, hexOfSelectedFilter) {
        if (hexOfSelectedFilter == "All") allHighlights
        else allHighlights.filter { it.colorHex.equals(hexOfSelectedFilter, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Personal Knowledge Hub",
                    color = palette.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "A consolidated sanctuary ledger of all your selected thoughts.",
                    color = palette.secondaryText,
                    fontSize = 11.sp
                )
            }

            // Quick Copy All Highlights button (for Notion integration)
            IconButton(
                onClick = {
                    if (allHighlights.isEmpty()) {
                        Toast.makeText(context, "No annotations to export.", Toast.LENGTH_SHORT).show()
                    } else {
                        val stringBuilder = StringBuilder()
                        stringBuilder.append("# My Aura Sanctuary Library Ledger Export\n\n")
                        allHighlights.forEach { h ->
                            val linkedBookName = books.find { it.id == h.bookId }?.title ?: "Unknown"
                            stringBuilder.append("- Linked Volume: $linkedBookName (Page ${h.pageIndex + 1})\n")
                            stringBuilder.append("  Context Passage: \"${h.highlightedText}\"\n")
                            if (!h.noteText.isNullOrBlank()) {
                                stringBuilder.append("  Annotation Insight: _${h.noteText}_\n")
                            }
                            stringBuilder.append("\n")
                        }
                        
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Knowledge Ledger", stringBuilder.toString())
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied entire Ledger to Clipboard in Markdown format!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .testTag("export_notes_button")
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Export Notes to Markdown/Notion", tint = palette.text)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Horizontal filter bubbles row matching highlight categorization
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(colorFilterOptions) { opt ->
                val active = activeColorFilter == opt
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) MaterialTheme.colorScheme.primary else palette.surface)
                        .border(1.dp, if (active) Color.Transparent else palette.border, RoundedCornerShape(8.dp))
                        .clickable { activeColorFilter = opt }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(opt, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) MaterialTheme.colorScheme.onPrimary else palette.text)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredHighlights.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Inventory, contentDescription = null, modifier = Modifier.size(56.dp), tint = palette.secondaryText)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Sanctuary Ledger is Empty", fontSize = 15.sp, color = palette.text, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                    Text("Select passages when reading books. They automatically consolidate into these study sheets.", fontSize = 11.sp, color = palette.secondaryText, modifier = Modifier.padding(horizontal = 32.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                items(filteredHighlights, key = { it.id }) { highlight ->
                    val linkedBook = books.find { it.id == highlight.bookId } ?: return@items

                    RowHighlightItem(
                        highlight = highlight,
                        book = linkedBook,
                        palette = palette,
                        onWarp = {
                            onWarpToBook(linkedBook, highlight.pageIndex)
                        },
                        onDelete = {
                            viewModel.removeHighlight(highlight.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RowHighlightItem(
    highlight: Highlight,
    book: Book,
    palette: ThemePalette,
    onWarp: () -> Unit,
    onDelete: () -> Unit
) {
    val noteColor = remember(highlight.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(highlight.colorHex))
        } catch (e: Exception) {
            Color(0x66FFEB3B)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .drawBehind {
                drawRect(
                    color = noteColor.copy(alpha = 1f),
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
                Column {
                    Text(
                        text = book.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "PAGE ${highlight.pageIndex + 1} • ${highlight.chapterName}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.secondaryText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onWarp, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Launch, contentDescription = "Warp to Page", tint = palette.secondaryText, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Delete Annotation", tint = palette.secondaryText.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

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
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bg)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Annotation Thought: ${highlight.noteText}",
                        fontSize = 11.sp,
                        color = palette.text,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
