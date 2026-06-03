package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Book
import com.example.ui.ActiveReadingState
import com.example.ui.AuraTheme
import com.example.ui.ReaderViewModel
import com.example.ui.ThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

data class InBookSearchMatch(
    val pageIndex: Int,
    val chapterName: String,
    val textPreview: String
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeState = viewModel.activeReadingState ?: return
    val book = activeState.book
    val bookmarks by viewModel.currentBookBookmarks.collectAsState()
    val highlights by viewModel.currentBookHighlights.collectAsState()
    val currentPdfPageHighlights by viewModel.currentPdfPageHighlights.collectAsState()

    val palette = getThemeColors(viewModel.currentThemeResolved())
    var activePdfSelection by remember { mutableStateOf<Pair<Int, com.example.ui.PdfHighlightCoordinate>?>(null) }
    val typography = viewModel.typographySettings
    val context = LocalContext.current

    // Immersive control toggler: single tap toggles HUDs
    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(5000)
            controlsVisible = false
        }
    }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var activeSettingsTab by remember { mutableStateOf("Settings") } // Settings, Tools, Document
    var customNotesText by remember(book.customNotes) { mutableStateOf(book.customNotes ?: "") }
    var showTrashDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    var activeParagraphSelection by remember { mutableStateOf<String?>(null) }
    var showHighlightNoteDialog by remember { mutableStateOf(false) }
    var selectedHighlightColorHex by remember { mutableStateOf("#FFEB3B") }
    var brightnessLevel by remember { mutableStateOf(-1f) }

    var inBookSearchVisible by remember { mutableStateOf(false) }
    var inBookSearchQuery by remember { mutableStateOf("") }
    var searchHighlightIndex by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val allSessions by viewModel.allSessions.collectAsState()
    var selectedDashboardSection by remember { mutableStateOf<String?>(null) }

    var editTitle by remember(book.title) { mutableStateOf(book.title) }
    var editAuthor by remember(book.author) { mutableStateOf(book.author) }
    var editSeries by remember(book.series) { mutableStateOf(book.series ?: "") }
    var editVolume by remember(book.volumeNumber) { mutableStateOf(book.volumeNumber ?: "") }
    var editLanguage by remember(book.language) { mutableStateOf(book.language) }
    var editDescription by remember(book.description) { mutableStateOf(book.description ?: "") }
    var editCategory by remember(book.category) { mutableStateOf(book.category) }
    var editTags by remember(book.tags) { mutableStateOf(book.tags ?: "") }
    var currentRating by remember(book.id) {
        val prefs = context.getSharedPreferences("aura_reader_prefs", Context.MODE_PRIVATE)
        mutableStateOf(prefs.getInt("book_${book.id}_rating", 0))
    }
    var editNoteHighlightId by remember { mutableStateOf<Long?>(null) }
    var editNoteHighlightText by remember { mutableStateOf("") }

    val isPdf = remember(book.content) { book.content.startsWith("pdf://") }

    // Keep Screen Awake Support
    if (viewModel.isKeepScreenAwake) {
        DisposableEffect(Unit) {
            val window = (context as? Activity)?.window
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // Orientation Lock Support
    val parsedOrientation = remember(viewModel.currentOrientation) {
        when (viewModel.currentOrientation) {
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
    }
    DisposableEffect(parsedOrientation) {
        val activity = context as? Activity
        val original = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = parsedOrientation
        onDispose {
            activity?.requestedOrientation = original
        }
    }

    // Full Screen System Bars Toggles
    DisposableEffect(viewModel.isHideStatusBar, viewModel.isHideNavigationBar) {
        val activity = context as? Activity
        val window = activity?.window
        if (window != null) {
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            if (viewModel.isHideStatusBar) {
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            }
            if (viewModel.isHideNavigationBar) {
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            }
        }
        onDispose {
            val act = context as? Activity
            val w = act?.window
            if (w != null) {
                val ctrl = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                ctrl.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                ctrl.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            }
        }
    }

    // Map fonts
    val fontFamily = remember(typography.fontFamily) {
        when (typography.fontFamily) {
            "Serif" -> FontFamily.Serif
            "Sans" -> FontFamily.SansSerif
            "Monospace" -> FontFamily.Monospace
            else -> FontFamily.Default
        }
    }

    val matchingHighlight = remember(highlights, activeState.currentPageIndex) {
        highlights.find { 
            it.pageIndex == activeState.currentPageIndex && 
            activeState.textSegment.contains(it.highlightedText)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = {
                        val nextZoom = if (viewModel.zoomFactor > 1.0f) 1.0f else 1.5f
                        viewModel.updateBookZoomFactor(nextZoom)
                        Toast.makeText(context, "Quick Zoom: ${(nextZoom * 100).toInt()}%", Toast.LENGTH_SHORT).show()
                    },
                    onLongPress = {
                        activeParagraphSelection = activeState.textSegment
                        viewModel.selectTextForAction(activeState.textSegment)
                        Toast.makeText(context, "Text selection locked! Study toolbar loaded.", Toast.LENGTH_SHORT).show()
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (change.position.x < size.width / 4f) {
                        change.consume()
                        val activity = context as? Activity
                        activity?.let { act ->
                            val lp = act.window.attributes
                            var currentB = lp.screenBrightness
                            if (currentB < 0) currentB = 0.5f
                            val newB = (currentB - (dragAmount / 250f)).coerceIn(0.01f, 1f)
                            lp.screenBrightness = newB
                            act.window.attributes = lp
                            brightnessLevel = newB
                        }
                    } else if (change.position.x > 3f * size.width / 4f) {
                        change.consume()
                        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                        val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                        val currentVol = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                        val delta = if (dragAmount < 0) 1 else -1
                        val targetVol = (currentVol + delta).coerceIn(0, maxVol)
                        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, targetVol, android.media.AudioManager.FLAG_SHOW_UI)
                    }
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.size == 2 && event.changes.all { it.pressed }) {
                            val anyUnconsumed = event.changes.any { !it.isConsumed }
                            if (anyUnconsumed) {
                                viewModel.toggleBookmarkAtCurrentPage()
                                Toast.makeText(context, "Two-Finger Tap: Bookmark toggled!", Toast.LENGTH_SHORT).show()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            }
    ) {
        if (isPdf) {
            // PDF Reader Interface
            val pdfFile = remember(book.content) { File(book.content.removePrefix("pdf://")) }
            if (pdfFile.exists()) {
                val layoutDirectionSetting = if (viewModel.textDirection == "RTL") androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirectionSetting) {
                    val pageMarginsValue = if (viewModel.isPageMarginsOn) 16.dp else 0.dp
                    
                    if (viewModel.pageFlippingMode == "vertical") {
                        val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = activeState.currentPageIndex)
                        
                        LaunchedEffect(lazyListState) {
                            androidx.compose.runtime.snapshotFlow { lazyListState.firstVisibleItemIndex }
                                .collect { firstIndex: Int ->
                                    if (firstIndex != activeState.currentPageIndex) {
                                        viewModel.jumpToPage(firstIndex)
                                    }
                                }
                        }

                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.bg),
                            contentPadding = PaddingValues(
                                top = if (controlsVisible) 95.dp else 40.dp,
                                bottom = if (controlsVisible) 115.dp else 60.dp
                            )
                        ) {
                            items(activeState.totalEstimatedPages) { index ->
                                PdfPageItem(
                                    pdfFile = pdfFile,
                                    pageIndex = index,
                                    highlights = currentPdfPageHighlights[index] ?: emptyList(),
                                    onSelectCoordinate = { coord ->
                                        activePdfSelection = Pair(index, coord)
                                    },
                                    currentTheme = viewModel.currentThemeResolved(),
                                    invertImages = viewModel.invertImagesForNightPdf,
                                    zoomFactor = viewModel.zoomFactor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = pageMarginsValue)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .shadow(4.dp, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    } else if (viewModel.pageFlippingMode == "horizontal") {
                        val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = activeState.currentPageIndex)
                        
                        LaunchedEffect(lazyListState) {
                            androidx.compose.runtime.snapshotFlow { lazyListState.firstVisibleItemIndex }
                                .collect { firstIndex: Int ->
                                    if (firstIndex != activeState.currentPageIndex) {
                                        viewModel.jumpToPage(firstIndex)
                                    }
                                }
                        }

                        androidx.compose.foundation.lazy.LazyRow(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.bg),
                            contentPadding = PaddingValues(
                                top = if (controlsVisible) 95.dp else 40.dp,
                                bottom = if (controlsVisible) 115.dp else 60.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(activeState.totalEstimatedPages) { index ->
                                val screenWidth = context.resources.displayMetrics.widthPixels
                                val calculatedWidth = (screenWidth / context.resources.displayMetrics.density).dp - 32.dp
                                PdfPageItem(
                                    pdfFile = pdfFile,
                                    pageIndex = index,
                                    highlights = currentPdfPageHighlights[index] ?: emptyList(),
                                    onSelectCoordinate = { coord ->
                                        activePdfSelection = Pair(index, coord)
                                    },
                                    currentTheme = viewModel.currentThemeResolved(),
                                    invertImages = viewModel.invertImagesForNightPdf,
                                    zoomFactor = viewModel.zoomFactor,
                                    modifier = Modifier
                                        .width(calculatedWidth)
                                        .padding(vertical = 12.dp, horizontal = pageMarginsValue)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .shadow(4.dp, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    } else {
                        // Page by page view
                        val screenOrientation = context.resources.configuration.orientation
                        val isLandscape = screenOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    top = if (controlsVisible) 95.dp else 40.dp,
                                    bottom = if (controlsVisible) 115.dp else 60.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (viewModel.isTwoPagesLandscape && isLandscape) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = pageMarginsValue),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val leftPage = activeState.currentPageIndex
                                    val rightPage = activeState.currentPageIndex + 1
                                    
                                    Box(modifier = Modifier.weight(1f)) {
                                        PdfPageItem(
                                            pdfFile = pdfFile,
                                            pageIndex = leftPage,
                                            highlights = currentPdfPageHighlights[leftPage] ?: emptyList(),
                                            onSelectCoordinate = { coord ->
                                                activePdfSelection = Pair(leftPage, coord)
                                            },
                                            currentTheme = viewModel.currentThemeResolved(),
                                            invertImages = viewModel.invertImagesForNightPdf,
                                            zoomFactor = viewModel.zoomFactor,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                                .shadow(6.dp, RoundedCornerShape(8.dp))
                                        )
                                    }
                                    
                                    if (rightPage < activeState.totalEstimatedPages) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            PdfPageItem(
                                                pdfFile = pdfFile,
                                                pageIndex = rightPage,
                                                highlights = currentPdfPageHighlights[rightPage] ?: emptyList(),
                                                onSelectCoordinate = { coord ->
                                                    activePdfSelection = Pair(rightPage, coord)
                                                },
                                                currentTheme = viewModel.currentThemeResolved(),
                                                invertImages = viewModel.invertImagesForNightPdf,
                                                zoomFactor = viewModel.zoomFactor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                                    .shadow(6.dp, RoundedCornerShape(8.dp))
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            } else {
                                PdfPageItem(
                                    pdfFile = pdfFile,
                                    pageIndex = activeState.currentPageIndex,
                                    highlights = currentPdfPageHighlights[activeState.currentPageIndex] ?: emptyList(),
                                    onSelectCoordinate = { coord ->
                                        activePdfSelection = Pair(activeState.currentPageIndex, coord)
                                    },
                                    currentTheme = viewModel.currentThemeResolved(),
                                    invertImages = viewModel.invertImagesForNightPdf,
                                    zoomFactor = viewModel.zoomFactor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(pageMarginsValue)
                                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                        .shadow(6.dp, RoundedCornerShape(8.dp))
                                )
                            }

                        // Left drag/tap overlay for paging
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(60.dp)
                                    .clickable { if (activeState.currentPageIndex > 0) viewModel.prevPage() }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(60.dp)
                                    .clickable { if (activeState.currentPageIndex < activeState.totalEstimatedPages - 1) viewModel.nextPage() }
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("PDF Private Storage File Not Found.", color = Color.Red, fontSize = 14.sp)
                }
            }
        } else {
            // Standard Text Reader interface
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = typography.horizontalMarginDp.dp,
                        end = typography.horizontalMarginDp.dp,
                        top = if (controlsVisible) 90.dp else 40.dp,
                        bottom = if (controlsVisible) 95.dp else 50.dp
                    )
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                val paragraphContent = activeState.textSegment
                val isHeaderParagraph = paragraphContent.startsWith("CHAPTER") || paragraphContent.startsWith("PART")
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (matchingHighlight != null) {
                                try {
                                    Color(android.graphics.Color.parseColor(matchingHighlight.colorHex)).copy(alpha = 0.25f)
                                } catch (e: Exception) {
                                    Color.Transparent
                                }
                            } else Color.Transparent
                        )
                        .clickable { 
                            activeParagraphSelection = paragraphContent
                            viewModel.selectTextForAction(paragraphContent)
                        }
                        .padding(8.dp)
                ) {
                    Text(
                        text = paragraphContent,
                        color = palette.text,
                        fontFamily = fontFamily,
                        fontSize = if (isHeaderParagraph) (typography.fontSizeSp + 6f).sp else typography.fontSizeSp.sp,
                        fontWeight = if (isHeaderParagraph) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (matchingHighlight != null) FontStyle.Italic else FontStyle.Normal,
                        lineHeight = (typography.fontSizeSp * typography.lineSpacingMultiplier).sp,
                        textAlign = if (isHeaderParagraph) TextAlign.Center else if (typography.alignment == "Justify") TextAlign.Justify else TextAlign.Left,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reader_text_body")
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }

        // Fixed top-anchored annotation actions toolbar with smooth slide-down animation
        AnimatedVisibility(
            visible = activePdfSelection != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            val glass = com.example.ui.ThemeConfig.getGlassStyle(viewModel.currentThemeResolved())
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .shadow(glass.elevation, RoundedCornerShape(16.dp))
                    .background(
                        color = palette.surface.copy(alpha = glass.surfaceOpacity),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = palette.border.copy(alpha = glass.borderOpacity),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
                    .testTag("pdf_annotator_toolbar")
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(android.graphics.Color.parseColor(selectedHighlightColorHex)), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PDF SPOTLIGHT HIGHLIGHTER",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        IconButton(
                            onClick = { activePdfSelection = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Toolbar",
                                tint = palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    
                    Text(
                        text = "Anchor highlight on Page ${(activePdfSelection?.first ?: 0) + 1}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = palette.text,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Color Selection Row
                        val colorsList = listOf(
                            "#FFEB3B" to "Yellow",
                            "#03A9F4" to "Blue",
                            "#4CAF50" to "Green",
                            "#E91E63" to "Red"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorsList.forEach { (hex, name) ->
                                val isSelected = selectedHighlightColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(android.graphics.Color.parseColor(hex)).copy(alpha = 0.7f), CircleShape)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else palette.border,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedHighlightColorHex = hex }
                                )
                            }
                        }
                        
                        // Action buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    activePdfSelection?.let { (page, _) ->
                                        viewModel.clearPdfHighlights(book.id, page)
                                        Toast.makeText(context, "Page ${page + 1} highlights cleared!", Toast.LENGTH_SHORT).show()
                                    }
                                    activePdfSelection = null
                                }
                            ) {
                                Text(
                                    text = "Reset Page",
                                    color = Color.Red,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            Button(
                                onClick = {
                                    activePdfSelection?.let { (page, coord) ->
                                        viewModel.addPdfHighlight(
                                            bookId = book.id,
                                            pageIndex = page,
                                            coordinate = coord.copy(colorHex = selectedHighlightColorHex)
                                        )
                                        Toast.makeText(context, "Highlight saved at exact coordinates!", Toast.LENGTH_SHORT).show()
                                    }
                                    activePdfSelection = null
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Save Hotspot",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aura Pin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 1. Immersive Top Bar HUD
        AnimatedVisibility(
            visible = controlsVisible && activePdfSelection == null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.surface, palette.surface.copy(alpha = 0.95f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.endReadingSession(); onBack() },
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Reader", tint = palette.text)
                        }
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = book.title,
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = activeState.chapterName,
                                    color = palette.secondaryText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "•",
                                    color = palette.secondaryText,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Page ${activeState.currentPageIndex + 1} of ${activeState.totalEstimatedPages} (${(book.progressPercentage * 100).toInt()}% completed)",
                                    color = palette.secondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Search Button in current doc
                        IconButton(
                            onClick = { inBookSearchVisible = true },
                            modifier = Modifier.testTag("reader_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search Book", tint = palette.text)
                        }

                        // Page-based Bookmark toggler
                        val isBookmarkedOnPage = bookmarks.any { it.page == activeState.currentPageIndex }
                        IconButton(
                            onClick = { viewModel.toggleBookmarkAtCurrentPage() },
                            modifier = Modifier.testTag("reader_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarkedOnPage) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark Page",
                                tint = if (isBookmarkedOnPage) MaterialTheme.colorScheme.primary else palette.text
                            )
                        }

                        // Three-dot Settings and actions menu toggler
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("reader_three_dot_menu")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Reader Settings & Actions", tint = palette.text)
                        }
                    }
                }
            }
        }

        // 2. Bottom Navigation Control HUD
        AnimatedVisibility(
            visible = controlsVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val batteryStatus = remember(context) {
                try {
                    context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                } catch (e: Exception) {
                    null
                }
            }
            val batteryLevel = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val batteryScale = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
            val batteryPct = if (batteryLevel >= 0 && batteryScale > 0) (batteryLevel * 100 / batteryScale.toFloat()).toInt() else 100
            
            val currentTimeStr = remember {
                val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                sdf.format(java.util.Date())
            }

            val minsLeft = remember(activeState.currentPageIndex, book.estimateTimeRemainingMinutes) {
                val fractionRemaining = 1f - book.progressPercentage
                (fractionRemaining * book.estimateTimeRemainingMinutes).toInt().coerceAtLeast(1)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, palette.surface.copy(alpha = 0.95f), palette.surface)
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(12.dp), tint = palette.secondaryText)
                            Text(
                                text = currentTimeStr,
                                color = palette.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.BatteryChargingFull, contentDescription = "Battery", modifier = Modifier.size(12.dp), tint = palette.secondaryText)
                            Text(
                                text = "$batteryPct%",
                                color = palette.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Text(
                            text = "Page ${activeState.currentPageIndex + 1} of ${activeState.totalEstimatedPages}",
                            color = palette.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${minsLeft}m left",
                            color = palette.secondaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Progress Track Indicator Slider
                    var sliderValue by remember(activeState.currentPageIndex) { mutableStateOf(activeState.currentPageIndex.toFloat()) }
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            viewModel.jumpToPage(sliderValue.toInt())
                        },
                        valueRange = 0f..((activeState.totalEstimatedPages - 1).coerceAtLeast(1).toFloat()),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("reader_progress_slider")
                    )

                    Text(
                        text = "Aura Vault Distraction-Free Shield Active",
                        color = palette.secondaryText,
                        fontSize = 8.sp,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        // 3. Professional Top-Anchored Sliding Reading Toolbar (Replaces floating menu)
        AnimatedVisibility(
            visible = activeParagraphSelection != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            val glass = com.example.ui.ThemeConfig.getGlassStyle(viewModel.currentThemeResolved())
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .shadow(glass.elevation + 4.dp, RoundedCornerShape(16.dp))
                    .background(palette.surface.copy(alpha = glass.surfaceOpacity), RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        color = palette.border.copy(alpha = glass.borderOpacity),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Header title & close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Aura Reading Study Toolkit",
                                fontSize = 12.sp,
                                color = palette.text,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                        }
                        IconButton(
                            onClick = { activeParagraphSelection = null; viewModel.selectedTextRange = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Menu", tint = palette.text, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Styles picker row (Highlight selection)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Marker:",
                            fontSize = 11.sp,
                            color = palette.secondaryText,
                            fontWeight = FontWeight.Bold
                        )
                        HighlightCircle(hex = "#FFEB3B", displayColor = Color(0xFFFFEB3B)) { // Yellow
                            selectedHighlightColorHex = "#FFEB3B"
                            showHighlightNoteDialog = true
                        }
                        HighlightCircle(hex = "#2196F3", displayColor = Color(0xFF2196F3)) { // Blue
                            selectedHighlightColorHex = "#2196F3"
                            showHighlightNoteDialog = true
                        }
                        HighlightCircle(hex = "#4CAF50", displayColor = Color(0xFF4CAF50)) { // Green
                            selectedHighlightColorHex = "#4CAF50"
                            showHighlightNoteDialog = true
                        }
                        HighlightCircle(hex = "#E91E63", displayColor = Color(0xFFE91E63)) { // Crimson Red
                            selectedHighlightColorHex = "#E91E63"
                            showHighlightNoteDialog = true
                        }

                        // Underline Style Button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.bg)
                                .border(1.dp, palette.border, CircleShape)
                                .clickable {
                                    selectedHighlightColorHex = "#UNDERLINE"
                                    viewModel.createHighlight("#UNDERLINE", "Underlined note")
                                    Toast.makeText(context, "Text underlined and cached!", Toast.LENGTH_SHORT).show()
                                    activeParagraphSelection = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "U",
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Remove Option
                        if (matchingHighlight != null) {
                            TextButton(
                                onClick = {
                                    viewModel.removeHighlight(matchingHighlight.id)
                                    activeParagraphSelection = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Clear", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Divider(color = palette.border.copy(alpha = 0.4f))

                    // Horizontal actions bar (minimum 48dp height/targets)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ActionButton(icon = Icons.Outlined.Edit, label = "Note") {
                            showHighlightNoteDialog = true
                        }
                        ActionButton(icon = Icons.Outlined.BookmarkBorder, label = "Bookmark") {
                            viewModel.toggleBookmarkAtCurrentPage()
                            Toast.makeText(context, "Page bookmark toggled!", Toast.LENGTH_SHORT).show()
                            activeParagraphSelection = null
                        }
                        ActionButton(icon = Icons.Outlined.ContentCopy, label = "Copy") {
                            copyToClipboard(context, activeParagraphSelection ?: "")
                            activeParagraphSelection = null
                        }
                        ActionButton(icon = Icons.Outlined.Book, label = "Dictionary") {
                            viewModel.performAiAction("Explain Word")
                        }
                        ActionButton(icon = Icons.Outlined.Translate, label = "Translate") {
                            viewModel.performAiAction("Translate")
                        }
                        ActionButton(icon = Icons.Outlined.AutoAwesome, label = "AI Explain") {
                            viewModel.performAiAction("Explain")
                        }
                        ActionButton(
                            icon = if (viewModel.isTtsPlaying) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            label = if (viewModel.isTtsPlaying) "Stop Narr" else "Narrate"
                        ) {
                            viewModel.narrateSelectedBookPassage()
                        }
                    }
                }
            }
        }

        // 4. Aura AI Insight Response Pane
        if (viewModel.isQueryingAi || viewModel.aiExplanationText != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg.copy(alpha = 0.85f))
                    .clickable { viewModel.aiExplanationText = null }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(20.dp))
                        .background(palette.surface, RoundedCornerShape(20.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .padding(20.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "AURA AI • ${viewModel.activeAiActionType.uppercase()}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { viewModel.aiExplanationText = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Panel", tint = palette.text, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (viewModel.isQueryingAi) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Aura AI is evaluating literature depths...", fontSize = 12.sp, color = palette.secondaryText, fontStyle = FontStyle.Italic)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                            ) {
                                item {
                                    Text(
                                        text = viewModel.aiExplanationText ?: "",
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = palette.text,
                                        fontFamily = FontFamily.Serif
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Button(
                                onClick = { viewModel.aiExplanationText = null; activeParagraphSelection = null },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Return to Reading")
                            }
                        }
                    }
                }
            }
        }

        // 5. Highlight Note Dialog Input
        if (showHighlightNoteDialog) {
            HighlightNoteDialog(
                palette = palette,
                onDismiss = { showHighlightNoteDialog = false },
                onAddHighlight = { note ->
                    viewModel.createHighlight(selectedHighlightColorHex, note.ifBlank { null })
                    showHighlightNoteDialog = false
                    activeParagraphSelection = null
                }
            )
        }

        // 6. Brightness indicator Overlay HUD
        if (brightnessLevel >= 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(24.dp)
                    .shadow(12.dp, RoundedCornerShape(12.dp))
                    .background(palette.surface.copy(alpha = 0.92f))
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.LightMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Brightness ${(brightnessLevel * 100).toInt()}%",
                        color = palette.text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            LaunchedEffect(brightnessLevel) {
                delay(1200)
                brightnessLevel = -1f
            }
        }

        // 7. Typography Aesthetics Bottom Sheet Panel
        if (showStyleSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showStyleSheet = false }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(palette.surface, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .clickable(enabled = false) {}
                        .navigationBarsPadding()
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reader Aesthetics", fontFamily = FontFamily.Serif, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = palette.text)
                            IconButton(onClick = { showStyleSheet = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Preferences", tint = palette.text)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Theme switches
                        Text("Reading Backdrop Theme Mode", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ThemeCircle(label = "Cream", bgColor = ThemeConfig.LightBg, active = viewModel.currentTheme == AuraTheme.LIGHT) {
                                viewModel.setTheme(AuraTheme.LIGHT)
                            }
                            ThemeCircle(label = "Sepia", bgColor = ThemeConfig.SepiaBg, active = viewModel.currentTheme == AuraTheme.SEPIA) {
                                viewModel.setTheme(AuraTheme.SEPIA)
                            }
                            ThemeCircle(label = "Dark", bgColor = ThemeConfig.DarkBg, active = viewModel.currentTheme == AuraTheme.DARK) {
                                viewModel.setTheme(AuraTheme.DARK)
                            }
                            ThemeCircle(label = "OLED", bgColor = ThemeConfig.AmoledBg, active = viewModel.currentTheme == AuraTheme.AMOLED) {
                                viewModel.setTheme(AuraTheme.AMOLED)
                            }
                            ThemeCircle(label = "Gray", bgColor = ThemeConfig.GrayPaperBg, active = viewModel.currentTheme == AuraTheme.GRAY_PAPER) {
                                viewModel.setTheme(AuraTheme.GRAY_PAPER)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Font sizing options
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Typography Scale Size", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                Text("${typography.fontSizeSp.toInt()} sp Value", fontSize = 13.sp, color = palette.text, fontWeight = FontWeight.Medium)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.decreaseFontSize() },
                                    modifier = Modifier.border(1.dp, palette.border, CircleShape)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease Font Size", tint = palette.text)
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                IconButton(
                                    onClick = { viewModel.increaseFontSize() },
                                    modifier = Modifier.border(1.dp, palette.border, CircleShape)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase Font Size", tint = palette.text)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Font Families selectors
                        Text("Font Family Options", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val fontOptions = listOf("Serif", "Sans", "Monospace")
                            fontOptions.forEach { font ->
                                val isSel = typography.fontFamily == font
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else palette.bg)
                                        .border(1.dp, if (isSel) Color.Transparent else palette.border, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.updateFontFamily(font) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = font,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Justification toggler
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Text Alignment Style", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.updateAlignment("Left") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (typography.alignment == "Left") MaterialTheme.colorScheme.primary else palette.bg,
                                        contentColor = if (typography.alignment == "Left") MaterialTheme.colorScheme.onPrimary else palette.text
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Left", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { viewModel.updateAlignment("Justify") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (typography.alignment == "Justify") MaterialTheme.colorScheme.primary else palette.bg,
                                        contentColor = if (typography.alignment == "Justify") MaterialTheme.colorScheme.onPrimary else palette.text
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Justify", fontSize = 11.sp)
                                }
                            }
                        }

                        // PDF Rendering continuous scroll mode toggle
                        if (isPdf) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Continuous Page Scroll Mode", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                    Text("Toggle vertical listing vs page pagination", fontSize = 10.sp, color = palette.secondaryText.copy(alpha = 0.8f))
                                }
                                Switch(
                                    checked = viewModel.isVerticalScrollPdf,
                                    onCheckedChange = { viewModel.updateVerticalScrollPdf(it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Custom Comprehensive Settings, Study Tools, & Management Hub Overlay
        if (false) { // Old deactivated system block
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showSettingsSheet = false }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f)
                        .shadow(24.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(palette.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .clickable(enabled = false) {}
                        .navigationBarsPadding()
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header block
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Reader Dashboard",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.text
                                )
                                Text(
                                    text = book.title,
                                    fontSize = 11.sp,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { showSettingsSheet = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Hub", tint = palette.text)
                            }
                        }

                        // Tab headers row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bg, RoundedCornerShape(8.dp))
                                .padding(4.dp)
                        ) {
                            val tabs = listOf("Settings" to Icons.Default.Settings, "Study Tools" to Icons.Default.AutoStories, "Management" to Icons.Default.Folder)
                            tabs.forEach { (tabName, tabIcon) ->
                                val isSel = activeSettingsTab == tabName
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { activeSettingsTab = tabName }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tabName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Scrollable content body based on tab selection
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                when (activeSettingsTab) {
                                    "Settings" -> {
                                        // Tab 1: Reader Settings & Backdrop themes
                                        Text("Reading Backdrop Theme Mode", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        
                                        val themeList = listOf(
                                            Pair("Day", AuraTheme.LIGHT),
                                            Pair("Sepia", AuraTheme.SEPIA),
                                            Pair("Sepia+", AuraTheme.SEPIA_CONTRAST),
                                            Pair("Night", AuraTheme.DARK),
                                            Pair("AMOLED", AuraTheme.AMOLED),
                                            Pair("Twilight", AuraTheme.TWILIGHT),
                                            Pair("Console", AuraTheme.CONSOLE)
                                        )
                                        
                                        androidx.compose.foundation.lazy.LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        ) {
                                            items(themeList.size) { index ->
                                                val (title, themeMode) = themeList[index]
                                                val isSel = !viewModel.followSystemTheme && viewModel.currentTheme == themeMode
                                                val themePalette = getThemeColors(themeMode)
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.clickable { viewModel.updateBookTheme(themeMode) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(42.dp)
                                                            .clip(CircleShape)
                                                            .background(themePalette.bg)
                                                            .border(
                                                                width = if (isSel) 3.dp else 1.dp,
                                                                color = if (isSel) MaterialTheme.colorScheme.primary else themePalette.border,
                                                                shape = CircleShape
                                                            )
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(title, fontSize = 9.sp, color = palette.text, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                                }
                                            }
                                        }

                                        // Quick Switch color modes button
                                        Button(
                                            onClick = {
                                                val currentVal = viewModel.currentTheme
                                                val nextTheme = if (currentVal == AuraTheme.LIGHT || currentVal == AuraTheme.SEPIA || currentVal == AuraTheme.SEPIA_CONTRAST) AuraTheme.DARK else AuraTheme.LIGHT
                                                viewModel.updateBookTheme(nextTheme)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(38.dp)
                                        ) {
                                            Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Quick Swap Day/Night Colors", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("Follow Device Theme Sync", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Sync backdrops perfectly with standard device lighting", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Switch(checked = viewModel.followSystemTheme, onCheckedChange = { viewModel.updateBookFollowSystemTheme(it) })
                                        }

                                        Divider(color = palette.border)

                                        // Page Flipping Mode
                                        Text("Page Navigation & Flipping", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val flippingModes = listOf("vertical" to "Vertical Scroll", "horizontal" to "Horizontal", "page_by_page" to "Page-by-Page")
                                            flippingModes.forEach { (modeCode, modeTitle) ->
                                                val isSel = viewModel.pageFlippingMode == modeCode
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSel) MaterialTheme.colorScheme.secondary else palette.bg)
                                                        .clickable { viewModel.updateBookFlippingMode(modeCode) }
                                                        .padding(vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = modeTitle,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) MaterialTheme.colorScheme.onSecondary else palette.text
                                                    )
                                                }
                                            }
                                        }

                                        Divider(color = palette.border)

                                        // Scaling / Zoom persist
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("Page Render Zoom Scaling", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Current persistence scale factor: ${(viewModel.zoomFactor * 100).toInt()}%", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { viewModel.updateBookZoomFactor((viewModel.zoomFactor - 0.1f).coerceAtLeast(0.5f)) },
                                                    modifier = Modifier.size(36.dp).border(1.dp, palette.border, CircleShape)
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = palette.text, modifier = Modifier.size(16.dp))
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                IconButton(
                                                    onClick = { viewModel.updateBookZoomFactor((viewModel.zoomFactor + 0.1f).coerceIn(0.5f, 3.0f)) },
                                                    modifier = Modifier.size(36.dp).border(1.dp, palette.border, CircleShape)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = palette.text, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }

                                        Divider(color = palette.border)

                                        // Additional PDF options
                                        Text("Advanced Layout Configurations", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Single Column Focus mode", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Force single column page blocks", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Switch(checked = viewModel.isSingleColumnMode, onCheckedChange = { viewModel.updateBookSingleColumnMode(it) })
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Two Pages in Landscape", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Horizontal dual pages side-by-side on wide views", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Switch(checked = viewModel.isTwoPagesLandscape, onCheckedChange = { viewModel.updateBookTwoPagesLandscape(it) })
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Page Padding Margins", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Add breathing border space along margins and frames", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Switch(checked = viewModel.isPageMarginsOn, onCheckedChange = { viewModel.updateBookPageMarginsOn(it) })
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Custom Text Layout Direction", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                Text("Supports RTL and LTR scripts layouting", fontSize = 9.sp, color = palette.secondaryText)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf("LTR", "RTL").forEach { dir ->
                                                    val isSel = viewModel.textDirection == dir
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(if (isSel) MaterialTheme.colorScheme.primary else palette.bg)
                                                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                                            .clickable { viewModel.updateBookTextDirection(dir) }
                                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(dir, fontSize = 10.sp, color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        if (isPdf) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Invert PDF Illustrations at Night", fontSize = 11.sp, color = palette.text, fontWeight = FontWeight.Bold)
                                                    Text("Perform color-inversion on images as well", fontSize = 9.sp, color = palette.secondaryText)
                                                }
                                                Switch(checked = viewModel.invertImagesForNightPdf, onCheckedChange = { viewModel.updateBookInvertImages(it) })
                                            }
                                        }
                                    }
                                    
                                    "Study Tools" -> {
                                        // Tab 2: Contextual Study Tools & Annotations Log
                                        val hasSelection = activeParagraphSelection != null || activePdfSelection != null || viewModel.selectedText != null
                                        if (hasSelection) {
                                            Text("Active Selection Action Panel", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                            
                                            // Selected range context preview
                                            val selectedSnippet = viewModel.selectedText ?: activeParagraphSelection ?: "Selected PDF Hotspot Coordinates"
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(palette.bg, RoundedCornerShape(8.dp))
                                                    .padding(10.dp)
                                            ) {
                                                Text(selectedSnippet, fontSize = 11.sp, color = palette.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                            }

                                            // Highlight Color Picker bubble
                                            Text("Categorization Highlight Color", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                val colors = listOf(("#FFEB3B" to ThemeConfig.YellowHighlight), ("#03A9F4" to ThemeConfig.BlueHighlight), ("#4CAF50" to ThemeConfig.GreenHighlight), ("#E91E63" to ThemeConfig.RedHighlight))
                                                colors.forEach { (hex, col) ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(col)
                                                            .border(
                                                                width = if (selectedHighlightColorHex == hex) 3.dp else 1.dp,
                                                                color = if (selectedHighlightColorHex == hex) MaterialTheme.colorScheme.primary else palette.border,
                                                                shape = CircleShape
                                                            )
                                                            .clickable { selectedHighlightColorHex = hex }
                                                    )
                                                }
                                            }

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        if (isPdf) {
                                                            activePdfSelection?.let { (page, coord) ->
                                                                viewModel.addPdfHighlight(
                                                                    bookId = book.id,
                                                                    pageIndex = page,
                                                                    coordinate = coord.copy(colorHex = selectedHighlightColorHex)
                                                                )
                                                                Toast.makeText(context, "Pin saved at page $page!", Toast.LENGTH_SHORT).show()
                                                            }
                                                            activePdfSelection = null
                                                        } else {
                                                            viewModel.createHighlight(selectedHighlightColorHex, null)
                                                            Toast.makeText(context, "Highlight created!", Toast.LENGTH_SHORT).show()
                                                        }
                                                        showSettingsSheet = false
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Save Highlight", fontSize = 11.sp)
                                                }
                                                
                                                Button(
                                                    onClick = {
                                                        val textToSpeak = viewModel.selectedText ?: activeParagraphSelection ?: ""
                                                        if (textToSpeak.isNotBlank()) {
                                                            viewModel.speakText(textToSpeak)
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Speak Aloud", fontSize = 11.sp)
                                                }
                                            }

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        val txt = viewModel.selectedText ?: activeParagraphSelection ?: ""
                                                        if (txt.isNotBlank()) {
                                                            viewModel.explainParagraphSelection(txt)
                                                            activeParagraphSelection = null
                                                            showSettingsSheet = false
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Enrich AI Insight Guidance (Gemini)", fontSize = 11.sp)
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(palette.bg, RoundedCornerShape(8.dp))
                                                    .padding(14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(36.dp))
                                                    Text(
                                                        text = "Distraction-Free Mode Active",
                                                        fontSize = 12.sp,
                                                        color = palette.text,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "To edit, add notes, search AI, or highlight, simply select text passages first.",
                                                        fontSize = 10.sp,
                                                        color = palette.secondaryText,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }

                                        Divider(color = palette.border)
                                        
                                        // Display list of saved book Highlights & Annotations
                                        Text("Book Highlights & Notes Directory", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        val currentBookHighlightsState = viewModel.currentBookHighlights.collectAsState()
                                        if (currentBookHighlightsState.value.isEmpty()) {
                                            Text("No annotations or saved highlights in this document.", fontSize = 10.sp, color = palette.secondaryText)
                                        } else {
                                            currentBookHighlightsState.value.forEach { hl ->
                                                val col = try { Color(android.graphics.Color.parseColor(hl.colorHex)) } catch(e:Exception) { Color.Yellow }
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(palette.bg, RoundedCornerShape(8.dp))
                                                        .padding(8.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(col))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("PAGE ${hl.pageIndex + 1} • ${hl.chapterName}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                                    }
                                                    Text("\"${hl.highlightedText}\"", fontSize = 11.sp, fontStyle = FontStyle.Italic, color = palette.text, modifier = Modifier.padding(vertical = 4.dp))
                                                    if (!hl.noteText.isNullOrBlank()) {
                                                        Text("Note: ${hl.noteText}", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    
                                    "Management" -> {
                                        // Tab 3: About document, Bookmarks list, Writing reviews, share & trash
                                        Text("Document Overview & Metadata", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = palette.bg),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("Title: ${book.title}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                                                Text("Author: ${book.author}", fontSize = 11.sp, color = palette.text)
                                                Text("Total Pages: ${book.totalPages}", fontSize = 11.sp, color = palette.secondaryText)
                                                Text("File Size: ${book.fileSize ?: "1.6 MB"}", fontSize = 11.sp, color = palette.secondaryText)
                                                Text("Format: ${if (isPdf) "Adobe Portable Document (PDF)" else "ePub / Content Text"}", fontSize = 11.sp, color = palette.secondaryText)
                                            }
                                        }

                                        Divider(color = palette.border)

                                        // Bookmarks navigator list
                                        Text("Saved Document Bookmarks", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        if (bookmarks.isEmpty()) {
                                            Text("No bookmarks saved. Click the top bookmark icon to add one instantly!", fontSize = 10.sp, color = palette.secondaryText)
                                        } else {
                                            bookmarks.forEach { bm ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(palette.bg)
                                                        .clickable {
                                                            viewModel.jumpToPage(bm.page)
                                                            showSettingsSheet = false
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("Page ${bm.page + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("• ${bm.chapter}", fontSize = 10.sp, color = palette.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    IconButton(onClick = { viewModel.toggleBookmarkAtCurrentPage() }, modifier = Modifier.size(24.dp)) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Remove Bookmark", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }

                                        Divider(color = palette.border)

                                        // My Learning Review Text Field
                                        Text("My Reflection & Document Review", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        OutlinedTextField(
                                            value = customNotesText,
                                            onValueChange = {
                                                customNotesText = it
                                                viewModel.updateBookCustomNotes(it)
                                            },
                                            placeholder = { Text("Log key takeaways, learnings, or a brief summary review...", fontSize = 11.sp) },
                                            modifier = Modifier.fillMaxWidth().height(115.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = palette.text,
                                                unfocusedTextColor = palette.text,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = palette.border,
                                                containerColor = palette.bg
                                            ),
                                            textStyle = TextStyle(fontSize = 12.sp)
                                        )

                                        Divider(color = palette.border)

                                        // Strategic share and trash actions
                                        Text("Document Storage Operations", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val notesStr = StringBuilder()
                                                    notesStr.append("# Reading Log: ${book.title}\n")
                                                    notesStr.append("By author: ${book.author}\n\n")
                                                    notesStr.append("## Personal Reflection Summary Review:\n")
                                                    notesStr.append("${book.customNotes ?: "No reflection summarized yet."}\n\n")
                                                    notesStr.append("## Annotations & Highlighting Clippings:\n")
                                                    currentBookHighlightsState.value.forEach { h ->
                                                        notesStr.append("- Page ${h.pageIndex + 1} (${h.chapterName}): \"${h.highlightedText}\"\n")
                                                        if (!h.noteText.isNullOrBlank()) {
                                                            notesStr.append("  *Annotation Thought*: ${h.noteText}\n")
                                                        }
                                                    }
                                                    copyToClipboard(context, notesStr.toString())
                                                    Toast.makeText(context, "Log formatted and copied as Markdown!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Export Notes", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Button(
                                                onClick = {
                                                    val shareIntent = Intent().apply {
                                                        action = Intent.ACTION_SEND
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, book.title)
                                                        putExtra(Intent.EXTRA_TEXT, "Log for ${book.title} which is written by ${book.author}.")
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Share Document Log"))
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share Doc", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Button(
                                            onClick = { showTrashDialog = true },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.85f)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Move Document to Trash Archive", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }

        // Trash soft delete confirmation dialog
        if (showTrashDialog) {
            AlertDialog(
                onDismissRequest = { showTrashDialog = false },
                title = { Text("Move to Trash?", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                text = { Text("Are you sure you want to move \"${book.title}\" to the Trash archive? You can restore it later from your Library collections.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showTrashDialog = false
                            showSettingsSheet = false
                            viewModel.moveCurrentBookToTrash()
                            Toast.makeText(context, "${book.title} moved to Trash shelf.", Toast.LENGTH_LONG).show()
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Confirm Move", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTrashDialog = false }) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
fun PdfPageItem(
    pdfFile: File, 
    pageIndex: Int, 
    highlights: List<com.example.ui.PdfHighlightCoordinate>,
    onSelectCoordinate: (com.example.ui.PdfHighlightCoordinate) -> Unit,
    currentTheme: com.example.ui.AuraTheme,
    invertImages: Boolean,
    zoomFactor: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(pdfFile, pageIndex) { mutableStateOf<Bitmap?>(null) }
    
    val themeColors = com.example.ui.screens.getThemeColors(currentTheme)
    val pdfBgColor = remember(themeColors) { themeColors.bg }
    
    LaunchedEffect(pdfFile, pageIndex, currentTheme, invertImages) {
        withContext(Dispatchers.IO) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            var page: PdfRenderer.Page? = null
            try {
                pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (pageIndex < renderer.pageCount) {
                    page = renderer.openPage(pageIndex)
                    
                    val screenWidth = context.resources.displayMetrics.widthPixels
                    val targetWidth = screenWidth.coerceAtMost(1080)
                    val targetHeight = (page.height * (targetWidth.toFloat() / page.width)).toInt()
                    
                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    
                    // Intelligent dark mode color transformations without color-inverting diagrams, illustrations, or charts
                    if (themeColors.isDark) {
                        val bgR = (themeColors.bg.red * 255).toInt().coerceIn(0, 255)
                        val bgG = (themeColors.bg.green * 255).toInt().coerceIn(0, 255)
                        val bgB = (themeColors.bg.blue * 255).toInt().coerceIn(0, 255)
                        
                        val textR = (themeColors.text.red * 255).toInt().coerceIn(0, 255)
                        val textG = (themeColors.text.green * 255).toInt().coerceIn(0, 255)
                        val textB = (themeColors.text.blue * 255).toInt().coerceIn(0, 255)
                        
                        val pixels = IntArray(bmp.width * bmp.height)
                        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                        
                        for (i in pixels.indices) {
                            val color = pixels[i]
                            val a = (color shr 24) and 0xff
                            val r = (color shr 16) and 0xff
                            val g = (color shr 8) and 0xff
                            val b = color and 0xff
                            
                            val gray = (r + g + b) / 3
                            val maxDiff = kotlin.math.abs(r - g).coerceAtLeast(kotlin.math.abs(g - b)).coerceAtLeast(kotlin.math.abs(b - r))
                            
                            if (gray > 220 && maxDiff < 15) {
                                // Map paper white background to Theme BG
                                pixels[i] = (a shl 24) or (bgR shl 16) or (bgG shl 8) or bgB
                            } else if (gray < 85 && maxDiff < 20) {
                                // Map dark letters to high-contrast theme text color
                                pixels[i] = (a shl 24) or (textR shl 16) or (textG shl 8) or textB
                            } else {
                                if (invertImages) {
                                    val invR = (255 - r).coerceIn(0, 255)
                                    val invG = (255 - g).coerceIn(0, 255)
                                    val invB = (255 - b).coerceIn(0, 255)
                                    pixels[i] = (a shl 24) or (invR shl 16) or (invG shl 8) or invB
                                } else {
                                    // Keep original graphics and illustration colors perfectly unchanged
                                    if (gray > 180) {
                                        val factor = (gray - 180) / 75f
                                        val newR = (bgR + (r - bgR) * (1f - factor)).toInt().coerceIn(0, 255)
                                        val newG = (bgG + (g - bgG) * (1f - factor)).toInt().coerceIn(0, 255)
                                        val newB = (bgB + (b - bgB) * (1f - factor)).toInt().coerceIn(0, 255)
                                        pixels[i] = (a shl 24) or (newR shl 16) or (newG shl 8) or newB
                                    }
                                }
                            }
                        }
                        bmp.setPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                    }
                    
                    bitmap = bmp
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try { page?.close() } catch (e: Exception) {}
                try { renderer?.close() } catch (e: Exception) {}
                try { pfd?.close() } catch (e: Exception) {}
            }
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(
                scaleX = zoomFactor,
                scaleY = zoomFactor,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
            )
            .aspectRatio(if (bitmap != null) bitmap!!.width.toFloat() / bitmap!!.height else 0.707f)
            .background(pdfBgColor)
            .pointerInput(pdfFile, pageIndex) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat()
                    val height = size.height.toFloat()
                    if (width > 0 && height > 0) {
                        val relX = offset.x / width
                        val relY = offset.y / height
                        onSelectCoordinate(com.example.ui.PdfHighlightCoordinate(relX, relY))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                modifier = Modifier.fillMaxSize()
            )
            
            Canvas(modifier = Modifier.fillMaxSize()) {
                highlights.forEach { h ->
                    val cx = h.x * size.width
                    val cy = h.y * size.height
                    
                    val color = try {
                        Color(android.graphics.Color.parseColor(h.colorHex))
                    } catch (e: Exception) {
                        Color(0xFFFFEB3B)
                    }
                    
                    drawCircle(
                        color = color.copy(alpha = 0.55f),
                        radius = 28f,
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = 8f,
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                }
            }
        } ?: run {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.707f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp))
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText("Aura Reading Clip", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Copied selected passage to clipboard!", Toast.LENGTH_SHORT).show()
}

@Composable
fun HighlightCircle(
    hex: String,
    displayColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(4.dp, CircleShape)
            .background(displayColor, CircleShape)
            .border(1.5.dp, Color.White, CircleShape)
            .clickable(onClick = onClick)
    )
}

@Composable
fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = LocalContentColor.current.copy(alpha = 0.8f))
    }
}

@Composable
fun ThemeCircle(
    label: String,
    bgColor: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .shadow(2.dp, CircleShape)
                .background(bgColor, CircleShape)
                .border(
                    width = if (active) 3.dp else 1.dp,
                    color = if (active) MaterialTheme.colorScheme.primary else Color.LightGray,
                    shape = CircleShape
                )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HighlightNoteDialog(
    palette: ThemePalette,
    onDismiss: () -> Unit,
    onAddHighlight: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Highlight Insight", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Add a custom study reflection key or thought tag to sync into your knowledge hub:", fontSize = 11.sp, color = palette.secondaryText)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Write personal definition or lesson summary...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("highlight_note_input")
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAddHighlight(note) }, modifier = Modifier.testTag("highlight_save_btn")) {
                Text("Highlight Passage")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip Note")
            }
        }
    )
}
