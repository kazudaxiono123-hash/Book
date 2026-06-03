package com.example.ui

import android.app.Application
import com.squareup.moshi.JsonClass
import android.speech.tts.TextToSpeech
import android.util.Log
import android.net.Uri
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import java.util.Locale

// App Theme modes
enum class AuraTheme {
    LIGHT, SEPIA, DARK, AMOLED, GRAY_PAPER, SEPIA_CONTRAST, TWILIGHT, CONSOLE
}

// Typography settings
data class ReaderTypography(
    val fontFamily: String = "Serif", // Serif, Sans, Monospace, System
    val fontSizeSp: Float = 18f,
    val lineSpacingMultiplier: Float = 1.4f,
    val paragraphSpacingDp: Int = 12,
    val horizontalMarginDp: Int = 20,
    val alignment: String = "Justify" // Left, Justify
)

// Active reading state
data class ActiveReadingState(
    val book: Book,
    val totalEstimatedPages: Int = 0,
    val currentPageIndex: Int = 0,
    val currentParagraphIndex: Int = 0,
    val chapterName: String = "Introduction",
    val textSegment: String = ""
)

// Search match result
data class SearchMatch(
    val bookId: Long,
    val bookTitle: String,
    val bookAuthor: String,
    val coverColorHex: String,
    val paragraphText: String,
    val chapterName: String,
    val pageIndex: Int
)

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class PdfHighlightCoordinate(
    val x: Float,
    val y: Float,
    val colorHex: String = "#FFEB3B"
)

class ReaderViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val db = BookDatabase.getDatabase(application, viewModelScope)
    private val repository = BookRepository(db.bookDao())

    // --- State Streams ---
    val allBooks: StateFlow<List<Book>> = repository.allBooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHighlights: StateFlow<List<Highlight>> = repository.allHighlights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<ReadingSession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<Bookmark>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- UI/UX Configurations ---
    private val prefs = application.getSharedPreferences("aura_reader_prefs", Context.MODE_PRIVATE)

    var currentTheme by mutableStateOf(AuraTheme.SEPIA)
        private set

    var isGridView by mutableStateOf(true)
        private set

    var typographySettings by mutableStateOf(ReaderTypography())
        private set

    // Saved reading preferences
    var isVerticalScrollPdf by mutableStateOf(true)
        private set
    var isKeepScreenAwake by mutableStateOf(false)
        private set
    var isHideStatusBar by mutableStateOf(false)
        private set
    var isHideNavigationBar by mutableStateOf(false)
        private set
    var currentLanguage by mutableStateOf("english")
        private set
    var followSystemTheme by mutableStateOf(true)
        private set
    var currentOrientation by mutableStateOf("auto") // auto, portrait, landscape
        private set
    private var _preferredName by mutableStateOf("")
    val preferredName: String get() = _preferredName

    // --- Per-document saved configurations ---
    var invertImagesForNightPdf by mutableStateOf(false)
        private set
    var isSingleColumnMode by mutableStateOf(true)
        private set
    var isTwoPagesLandscape by mutableStateOf(false)
        private set
    var isPageMarginsOn by mutableStateOf(true)
        private set
    var textDirection by mutableStateOf("LTR") // "LTR" or "RTL"
        private set
    var zoomFactor by mutableStateOf(1.0f)
        private set
    var pageFlippingMode by mutableStateOf("vertical") // "vertical", "horizontal", "page_by_page"
        private set

    // --- Active Reader State ---
    var selectedBook by mutableStateOf<Book?>(null)
        private set

    var activeReadingState by mutableStateOf<ActiveReadingState?>(null)
        private set

    val currentBookBookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val currentBookHighlights = MutableStateFlow<List<Highlight>>(emptyList())

    // --- PDF Highlight Coordinate Persistence ---
    private val _currentPdfPageHighlights = MutableStateFlow<Map<Int, List<PdfHighlightCoordinate>>>(emptyMap())
    val currentPdfPageHighlights: StateFlow<Map<Int, List<PdfHighlightCoordinate>>> = _currentPdfPageHighlights.asStateFlow()

    // --- Search Engine state ---
    var searchQuery by mutableStateOf("")
    var searchMatches by mutableStateOf<List<SearchMatch>>(emptyList())
        private set
    var searchIsSearching by mutableStateOf(false)
        private set

    // --- Text Selection & Contextual Floating Menu Options ---
    var selectedTextRange by mutableStateOf<String?>(null)
    var aiExplanationText by mutableStateOf<String?>(null)
    var isQueryingAi by mutableStateOf(false)
    var activeAiActionType by mutableStateOf("") // "Explain", "Summarize", "Translate"

    // --- Local TTS State ---
    private var textToSpeech: TextToSpeech? = null
    var isTtsPlaying by mutableStateOf(false)
        private set
    var ttsErrorState by mutableStateOf<String?>(null)

    // --- Active Timer State ---
    private var activeReadingStartTimestamp: Long = 0
    private var autoSaveJob: Job? = null

    // --- Shelves & Collections ---
    val availableShelves = mutableStateListOf(
        "Philosophy", 
        "Science", 
        "Hindu Scriptures", 
        "Fiction", 
        "Research Papers", 
        "Personal Documents", 
        "Custom Libraries",
        "Completed",
        "Want to Read",
        "Favorites"
    )

    fun createCustomLibrary(name: String) {
        if (name.isNotBlank() && !availableShelves.contains(name)) {
            availableShelves.add(name)
            prefs.edit().putStringSet("custom_shelves", availableShelves.toSet()).apply()
        }
    }

    fun updateBook(book: Book) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBook(book)
        }
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBook(book)
        }
    }

    fun updateBookMetadata(
        book: Book,
        title: String,
        author: String,
        series: String?,
        volumeNumber: String?,
        language: String,
        description: String?,
        category: String,
        tags: String?,
        publicationYear: String?,
        customNotes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // Keep the format clean
            val updated = book.copy(
                title = title,
                author = author,
                series = series,
                volumeNumber = volumeNumber,
                language = language,
                description = description,
                category = category,
                tags = tags,
                publicationYear = publicationYear,
                customNotes = customNotes,
                modificationDate = System.currentTimeMillis()
            )
            repository.updateBook(updated)
            // If the active viewed book is this, refresh selectedBook state
            viewModelScope.launch(Dispatchers.Main) {
                if (selectedBook?.id == book.id) {
                    selectedBook = updated
                }
            }
        }
    }

    fun updateBookCover(book: Book, coverColorHex: String, coverImageUri: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = book.copy(
                coverColorHex = coverColorHex,
                coverImageUri = coverImageUri,
                modificationDate = System.currentTimeMillis()
            )
            repository.updateBook(updated)
            viewModelScope.launch(Dispatchers.Main) {
                if (selectedBook?.id == book.id) {
                    selectedBook = updated
                }
            }
        }
    }

    init {
        textToSpeech = TextToSpeech(application, this)
        
        // Restore SharedPreferences values
        val savedTheme = prefs.getString("current_theme", AuraTheme.SEPIA.name) ?: AuraTheme.SEPIA.name
        try { currentTheme = AuraTheme.valueOf(savedTheme) } catch(e: Exception) {}
        
        isGridView = prefs.getBoolean("is_grid_view", true)
        
        val savedFont = prefs.getString("typo_font", "Serif") ?: "Serif"
        val savedSize = prefs.getFloat("typo_size", 18f)
        val savedSpacing = prefs.getFloat("typo_spacing", 1.4f)
        val savedMargin = prefs.getInt("typo_margin", 20)
        val savedAlign = prefs.getString("typo_align", "Justify") ?: "Justify"
        typographySettings = ReaderTypography(
            fontFamily = savedFont,
            fontSizeSp = savedSize,
            lineSpacingMultiplier = savedSpacing,
            horizontalMarginDp = savedMargin,
            alignment = savedAlign
        )

        // Restore custom shelves
        val savedShelves = prefs.getStringSet("custom_shelves", null)
        if (savedShelves != null) {
            availableShelves.clear()
            availableShelves.addAll(savedShelves)
        }

        // Restore reading settings
        isVerticalScrollPdf = prefs.getBoolean("is_vertical_scroll_pdf", true)
        isKeepScreenAwake = prefs.getBoolean("is_keep_screen_awake", false)
        isHideStatusBar = prefs.getBoolean("is_hide_status_bar", false)
        isHideNavigationBar = prefs.getBoolean("is_hide_navigation_bar", false)
        currentLanguage = prefs.getString("current_language", "english") ?: "english"
        followSystemTheme = prefs.getBoolean("follow_system_theme", true)
        currentOrientation = prefs.getString("current_orientation", "auto") ?: "auto"
        _preferredName = prefs.getString("preferred_user_name", "") ?: ""

        startAutoSaveTimer()
    }

    // --- Theme Control ---
    fun setTheme(theme: AuraTheme) {
        currentTheme = theme
        prefs.edit().putString("current_theme", theme.name).apply()
        // Override follow system theme if user manually sets theme
        followSystemTheme = false
        prefs.edit().putBoolean("follow_system_theme", false).apply()
    }

    fun setGridViewEnabled(grid: Boolean) {
        isGridView = grid
        prefs.edit().putBoolean("is_grid_view", grid).apply()
    }

    fun updateVerticalScrollPdf(enabled: Boolean) {
        isVerticalScrollPdf = enabled
        prefs.edit().putBoolean("is_vertical_scroll_pdf", enabled).apply()
    }

    fun updateKeepScreenAwake(enabled: Boolean) {
        isKeepScreenAwake = enabled
        prefs.edit().putBoolean("is_keep_screen_awake", enabled).apply()
    }

    fun updateHideStatusBar(enabled: Boolean) {
        isHideStatusBar = enabled
        prefs.edit().putBoolean("is_hide_status_bar", enabled).apply()
    }

    fun updateHideNavigationBar(enabled: Boolean) {
        isHideNavigationBar = enabled
        prefs.edit().putBoolean("is_hide_navigation_bar", enabled).apply()
    }

    fun setLanguage(lang: String) {
        currentLanguage = lang.lowercase()
        prefs.edit().putString("current_language", lang.lowercase()).apply()
    }

    fun updateFollowSystemTheme(enabled: Boolean) {
        followSystemTheme = enabled
        prefs.edit().putBoolean("follow_system_theme", enabled).apply()
    }

    // --- Modern Document Specific Setters ---
    fun updateBookFlippingMode(mode: String) {
        val bookId = selectedBook?.id ?: return
        pageFlippingMode = mode
        isVerticalScrollPdf = mode == "vertical"
        prefs.edit().putString("book_${bookId}_flipping_mode", mode).apply()
    }
    
    fun updateBookTheme(theme: AuraTheme) {
        val bookId = selectedBook?.id ?: return
        currentTheme = theme
        followSystemTheme = false
        prefs.edit().putBoolean("book_${bookId}_follow_system_theme", false).apply()
        prefs.edit().putString("book_${bookId}_theme", theme.name).apply()
    }
    
    fun updateBookFollowSystemTheme(enabled: Boolean) {
        val bookId = selectedBook?.id ?: return
        followSystemTheme = enabled
        prefs.edit().putBoolean("book_${bookId}_follow_system_theme", enabled).apply()
    }
    
    fun updateBookInvertImages(enabled: Boolean) {
        val bookId = selectedBook?.id ?: return
        invertImagesForNightPdf = enabled
        prefs.edit().putBoolean("book_${bookId}_invert_images", enabled).apply()
    }
    
    fun updateBookSingleColumnMode(enabled: Boolean) {
        val bookId = selectedBook?.id ?: return
        isSingleColumnMode = enabled
        prefs.edit().putBoolean("book_${bookId}_single_column", enabled).apply()
    }
    
    fun updateBookTwoPagesLandscape(enabled: Boolean) {
        val bookId = selectedBook?.id ?: return
        isTwoPagesLandscape = enabled
        prefs.edit().putBoolean("book_${bookId}_two_pages_landscape", enabled).apply()
    }
    
    fun updateBookPageMarginsOn(enabled: Boolean) {
        val bookId = selectedBook?.id ?: return
        isPageMarginsOn = enabled
        prefs.edit().putBoolean("book_${bookId}_page_margins", enabled).apply()
    }
    
    fun updateBookTextDirection(dir: String) {
        val bookId = selectedBook?.id ?: return
        textDirection = dir
        prefs.edit().putString("book_${bookId}_text_direction", dir).apply()
    }
    
    fun updateBookZoomFactor(factor: Float) {
        val bookId = selectedBook?.id ?: return
        zoomFactor = factor
        prefs.edit().putFloat("book_${bookId}_zoom_factor", factor).apply()
    }

    fun updateBookCustomNotes(notes: String) {
        val b = selectedBook ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBook(b.copy(customNotes = notes))
            selectedBook = b.copy(customNotes = notes)
        }
    }

    fun moveCurrentBookToTrash() {
        val b = selectedBook ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBook(b.copy(category = "Trash"))
        }
    }

    fun setPreferredName(name: String) {
        _preferredName = name.trim()
        prefs.edit().putString("preferred_user_name", _preferredName).apply()
    }

    fun updateCurrentOrientation(orient: String) {
        currentOrientation = orient.lowercase()
        prefs.edit().putString("current_orientation", orient.lowercase()).apply()
    }

    fun updateFontFamily(font: String) {
        typographySettings = typographySettings.copy(fontFamily = font)
        prefs.edit().putString("typo_font", font).apply()
    }

    fun increaseFontSize() {
        val next = (typographySettings.fontSizeSp + 1f).coerceAtMost(32f)
        typographySettings = typographySettings.copy(fontSizeSp = next)
        prefs.edit().putFloat("typo_size", next).apply()
    }

    fun decreaseFontSize() {
        val next = (typographySettings.fontSizeSp - 1f).coerceAtLeast(12f)
        typographySettings = typographySettings.copy(fontSizeSp = next)
        prefs.edit().putFloat("typo_size", next).apply()
    }

    fun updateLineSpacing(spacing: Float) {
        typographySettings = typographySettings.copy(lineSpacingMultiplier = spacing)
        prefs.edit().putFloat("typo_spacing", spacing).apply()
    }

    fun updateMargin(margin: Int) {
        typographySettings = typographySettings.copy(horizontalMarginDp = margin)
        prefs.edit().putInt("typo_margin", margin).apply()
    }

    fun updateAlignment(align: String) {
        typographySettings = typographySettings.copy(alignment = align)
        prefs.edit().putString("typo_align", align).apply()
    }

    fun toggleFavorite(book: Book) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBook(book.copy(isFavorite = !book.isFavorite))
        }
    }

    // --- Book Reading Session Actions ---
    fun selectBook(book: Book) {
        selectedBook = book
        activeReadingStartTimestamp = System.currentTimeMillis()
        
        val bookId = book.id
        val isPdf = book.content.startsWith("pdf://")
        
        // Load per-document settings or fallback to defaults
        pageFlippingMode = prefs.getString("book_${bookId}_flipping_mode", if (isPdf) "vertical" else "page_by_page") ?: (if (isPdf) "vertical" else "page_by_page")
        isVerticalScrollPdf = pageFlippingMode == "vertical"
        
        followSystemTheme = prefs.getBoolean("book_${bookId}_follow_system_theme", true)
        val defaultTheme = if (isPdf) AuraTheme.LIGHT.name else AuraTheme.SEPIA.name
        val savedTheme = prefs.getString("book_${bookId}_theme", defaultTheme) ?: defaultTheme
        try { currentTheme = AuraTheme.valueOf(savedTheme) } catch(e: Exception) { currentTheme = if (isPdf) AuraTheme.LIGHT else AuraTheme.SEPIA }
        
        invertImagesForNightPdf = prefs.getBoolean("book_${bookId}_invert_images", false)
        isSingleColumnMode = prefs.getBoolean("book_${bookId}_single_column", true)
        isTwoPagesLandscape = prefs.getBoolean("book_${bookId}_two_pages_landscape", false)
        isPageMarginsOn = prefs.getBoolean("book_${bookId}_page_margins", true)
        textDirection = prefs.getString("book_${bookId}_text_direction", "LTR") ?: "LTR"
        zoomFactor = prefs.getFloat("book_${bookId}_zoom_factor", 1.0f)

        val totalPages = if (isPdf) {
            try {
                val pdfFile = File(book.content.removePrefix("pdf://"))
                if (pdfFile.exists()) {
                    val pfd = android.os.ParcelFileDescriptor.open(pdfFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = android.graphics.pdf.PdfRenderer(pfd)
                    val count = renderer.pageCount
                    renderer.close()
                    pfd.close()
                    count
                } else {
                    1
                }
            } catch (e: Exception) {
                1
            }
        } else {
            val paragraphs = book.content.split("\n\n").filter { it.isNotBlank() }
            paragraphs.size
        }

        val rawPageNum = book.currentPage.coerceIn(0, totalPages - 1)
        
        val activeChapter = if (isPdf) {
            "Page ${rawPageNum + 1}"
        } else {
            val paragraphs = book.content.split("\n\n").filter { it.isNotBlank() }
            determineChapter(paragraphs, rawPageNum)
        }

        activeReadingState = ActiveReadingState(
            book = book,
            totalEstimatedPages = totalPages,
            currentPageIndex = rawPageNum,
            currentParagraphIndex = rawPageNum,
            chapterName = activeChapter,
            textSegment = if (isPdf) {
                "Page ${rawPageNum + 1} of PDF"
            } else {
                val paragraphs = book.content.split("\n\n").filter { it.isNotBlank() }
                paragraphs.getOrElse(rawPageNum) { "End of Book Content." }
            }
        )

        // Observe highlights and bookmarks reactively
        observeHighlightsAndBookmarks(book.id)
    }

    private fun observeHighlightsAndBookmarks(bookId: Long) {
        loadPdfHighlights(bookId)
        viewModelScope.launch {
            repository.getBookmarksForBook(bookId).collect {
                currentBookBookmarks.value = it
            }
        }
        viewModelScope.launch {
            repository.getHighlightsForBook(bookId).collect {
                currentBookHighlights.value = it
            }
        }
    }

    private fun determineChapter(paragraphs: List<String>, idx: Int): String {
        for (i in idx downTo 0) {
            val txt = paragraphs.getOrNull(i) ?: continue
            if (txt.startsWith("CHAPTER") || txt.startsWith("PART")) {
                return txt.substringBefore("\n").trim()
            }
        }
        return "Introduction"
    }

    fun nextPage() {
        activeReadingState?.let { state ->
            val isPdf = state.book.content.startsWith("pdf://")
            val totalPages = state.totalEstimatedPages
            if (state.currentPageIndex < totalPages - 1) {
                val nextIndex = state.currentPageIndex + 1
                val chapter = if (isPdf) "Page ${nextIndex + 1}" else {
                    val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                    determineChapter(paragraphs, nextIndex)
                }
                activeReadingState = state.copy(
                    currentPageIndex = nextIndex,
                    currentParagraphIndex = nextIndex,
                    chapterName = chapter,
                    textSegment = if (isPdf) "Page ${nextIndex + 1} of PDF" else {
                        val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                        paragraphs[nextIndex]
                    }
                )
                saveReadingProgressImmediately()
            }
        }
    }

    fun prevPage() {
        activeReadingState?.let { state ->
            val isPdf = state.book.content.startsWith("pdf://")
            if (state.currentPageIndex > 0) {
                val prevIndex = state.currentPageIndex - 1
                val chapter = if (isPdf) "Page ${prevIndex + 1}" else {
                    val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                    determineChapter(paragraphs, prevIndex)
                }
                activeReadingState = state.copy(
                    currentPageIndex = prevIndex,
                    currentParagraphIndex = prevIndex,
                    chapterName = chapter,
                    textSegment = if (isPdf) "Page ${prevIndex + 1} of PDF" else {
                        val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                        paragraphs[prevIndex]
                    }
                )
                saveReadingProgressImmediately()
            }
        }
    }

    fun jumpToPage(pageIndex: Int) {
        activeReadingState?.let { state ->
            val isPdf = state.book.content.startsWith("pdf://")
            val totalPages = state.totalEstimatedPages
            val index = pageIndex.coerceIn(0, totalPages - 1)
            val chapter = if (isPdf) "Page ${index + 1}" else {
                val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                determineChapter(paragraphs, index)
            }
            activeReadingState = state.copy(
                currentPageIndex = index,
                currentParagraphIndex = index,
                chapterName = chapter,
                textSegment = if (isPdf) "Page ${index + 1} of PDF" else {
                    val paragraphs = state.book.content.split("\n\n").filter { it.isNotBlank() }
                    paragraphs[index]
                }
            )
            saveReadingProgressImmediately()
        }
    }

    fun saveReadingProgressImmediately() {
        val state = activeReadingState ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val originalBook = repository.getBookById(state.book.id) ?: return@launch
            val updated = originalBook.copy(
                currentPage = state.currentPageIndex,
                lastReadDate = System.currentTimeMillis()
            )
            repository.updateBook(updated)
            
            // Check if read is finished
            if (state.currentPageIndex == state.totalEstimatedPages - 1 && originalBook.category != "Completed") {
                repository.updateBook(updated.copy(category = "Completed"))
            }
        }
    }

    fun endReadingSession() {
        val state = activeReadingState ?: return
        saveReadingProgressImmediately()
        
        // Log duration session for metrics
        val durationMs = System.currentTimeMillis() - activeReadingStartTimestamp
        val durationSeconds = durationMs / 1000
        if (durationSeconds > 5) { // Only log if read more than 5s
            viewModelScope.launch(Dispatchers.IO) {
                val pagesRead = (state.currentPageIndex - state.book.currentPage).coerceAtLeast(0)
                repository.insertSession(
                    ReadingSession(
                        bookId = state.book.id,
                        durationSeconds = durationSeconds,
                        pagesRead = pagesRead + 1
                    )
                )
            }
        }
        
        // Stop audio reading
        stopBookNarrative()
        
        // Reset states
        selectedBook = null
        activeReadingState = null
        selectedTextRange = null
        aiExplanationText = null
    }

    private fun startAutoSaveTimer() {
        autoSaveJob = viewModelScope.launch {
            while (true) {
                delay(15000) // Auto-save progress every 15s in background
                saveReadingProgressImmediately()
            }
        }
    }

    // --- Bookmarks management ---
    fun toggleBookmarkAtCurrentPage() {
        val state = activeReadingState ?: return
        val currentBookId = state.book.id
        val currentPage = state.currentPageIndex
        val currentChapter = state.chapterName
        
        val existing = currentBookBookmarks.value.find { it.page == currentPage }
        viewModelScope.launch(Dispatchers.IO) {
            if (existing != null) {
                repository.deleteBookmark(existing.id)
            } else {
                repository.insertBookmark(
                    Bookmark(
                        bookId = currentBookId,
                        page = currentPage,
                        chapter = currentChapter,
                        note = "Page ${currentPage + 1}"
                    )
                )
            }
        }
    }

    // --- Highlights management ---
    fun createHighlight(colorHex: String, noteText: String? = null) {
        val state = activeReadingState ?: return
        val text = selectedTextRange ?: return
        
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertHighlight(
                Highlight(
                    bookId = state.book.id,
                    highlightedText = text,
                    chapterName = state.chapterName,
                    pageIndex = state.currentPageIndex,
                    colorHex = colorHex,
                    noteText = noteText,
                    tags = state.book.title
                )
            )
            // Clear selections after highlighting
            selectedTextRange = null
        }
    }

    fun removeHighlight(highlightId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteHighlight(highlightId)
        }
    }

    fun loadPdfHighlights(bookId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val jsonStr = prefs.getString("pdf_highlights_$bookId", null)
            if (jsonStr != null) {
                try {
                    val moshi = com.squareup.moshi.Moshi.Builder()
                        .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
                        .build()
                    val type = com.squareup.moshi.Types.newParameterizedType(
                        Map::class.java,
                        String::class.java,
                        com.squareup.moshi.Types.newParameterizedType(List::class.java, PdfHighlightCoordinate::class.java)
                    )
                    val adapter = moshi.adapter<Map<String, List<PdfHighlightCoordinate>>>(type)
                    val parsed = adapter.fromJson(jsonStr)
                    if (parsed != null) {
                        _currentPdfPageHighlights.value = parsed.mapKeys { it.key.toIntOrNull() ?: 0 }
                        return@launch
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            _currentPdfPageHighlights.value = emptyMap()
        }
    }

    fun savePdfHighlights(bookId: Long, highlightsMap: Map<Int, List<PdfHighlightCoordinate>>) {
        _currentPdfPageHighlights.value = highlightsMap
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stringMap = highlightsMap.mapKeys { it.key.toString() }
                val moshi = com.squareup.moshi.Moshi.Builder()
                    .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
                    .build()
                val type = com.squareup.moshi.Types.newParameterizedType(
                    Map::class.java,
                    String::class.java,
                    com.squareup.moshi.Types.newParameterizedType(List::class.java, PdfHighlightCoordinate::class.java)
                )
                val adapter = moshi.adapter<Map<String, List<PdfHighlightCoordinate>>>(type)
                val jsonStr = adapter.toJson(stringMap)
                prefs.edit().putString("pdf_highlights_$bookId", jsonStr).apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addPdfHighlight(bookId: Long, pageIndex: Int, coordinate: PdfHighlightCoordinate) {
        val currentMap = _currentPdfPageHighlights.value.toMutableMap()
        val list = currentMap[pageIndex]?.toMutableList() ?: mutableListOf()
        list.add(coordinate)
        currentMap[pageIndex] = list
        savePdfHighlights(bookId, currentMap)
    }

    fun clearPdfHighlights(bookId: Long, pageIndex: Int) {
        val currentMap = _currentPdfPageHighlights.value.toMutableMap()
        currentMap.remove(pageIndex)
        savePdfHighlights(bookId, currentMap)
    }

    // --- Import Book Engine ---
    fun importBookMetadata(title: String, author: String, category: String, textContent: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Pick an aesthetic vibrant palette color
            val aestheticColors = listOf("#D4AF37", "#8B0000", "#1C2A38", "#2E5894", "#4361EE", "#2A9D8F", "#E76F51", "#7209B7")
            val randomColorHex = aestheticColors.random()
            
            val formattedContent = if (textContent.trim().split("\n\n").size < 3) {
                "CHAPTER 1: ${title.uppercase()}\n\n" +
                textContent.trim() + "\n\n" +
                "CHAPTER 2: REFLECTION\n\n" +
                "The pages fold as knowledge expands. Welcome to your custom bookshelf library where summaries shape understanding."
            } else {
                textContent
            }

            val totalParagraphs = formattedContent.split("\n\n").filter { it.isNotBlank() }.size
            
            val newBook = Book(
                title = title,
                author = author,
                totalPages = totalParagraphs,
                currentPage = 0,
                lastReadDate = System.currentTimeMillis(),
                estimateTimeRemainingMinutes = totalParagraphs * 2,
                coverColorHex = randomColorHex,
                category = category,
                language = "English",
                description = "Self-imported digital text. Synced and cataloged dynamically within your Aura Private Vault.",
                content = formattedContent
            )
            
            repository.insertBook(newBook)
        }
    }

    // --- UI Global Library Search ---
    fun onSearchQueryChanged(query: String) {
        searchQuery = query
        if (query.isBlank()) {
            searchMatches = emptyList()
            return
        }

        searchIsSearching = true
        viewModelScope.launch(Dispatchers.Default) {
            val results = mutableListOf<SearchMatch>()
            val books = allBooks.value
            
            for (book in books) {
                // Instantly search titles, authors, and text details
                if (book.title.contains(query, ignoreCase = true) || book.author.contains(query, ignoreCase = true)) {
                    results.add(
                        SearchMatch(
                            bookId = book.id,
                            bookTitle = book.title,
                            bookAuthor = book.author,
                            coverColorHex = book.coverColorHex,
                            paragraphText = book.description ?: "Open this book to browse.",
                            chapterName = "About the Book",
                            pageIndex = book.currentPage
                        )
                    )
                }
                
                val paragraphs = book.content.split("\n\n").filter { it.isNotBlank() }
                paragraphs.forEachIndexed { idx, pText ->
                    if (pText.contains(query, ignoreCase = true)) {
                        // Find matching chapter before it
                        val chap = determineChapter(paragraphs, idx)
                        results.add(
                            SearchMatch(
                                bookId = book.id,
                                bookTitle = book.title,
                                bookAuthor = book.author,
                                coverColorHex = book.coverColorHex,
                                paragraphText = pText.trim(),
                                chapterName = chap,
                                pageIndex = idx
                            )
                        )
                    }
                }
            }
            
            searchMatches = results.take(40) // Limit display
            searchIsSearching = false
        }
    }

    // --- AI Explanations and Summarizations ---
    fun selectTextForAction(text: String) {
        selectedTextRange = text
        aiExplanationText = null
    }

    fun performAiAction(actionType: String) {
        val selected = selectedTextRange ?: return
        val originalTitle = activeReadingState?.book?.title ?: "Select Book"
        activeAiActionType = actionType
        isQueryingAi = true
        aiExplanationText = null

        viewModelScope.launch {
            val systemPrompt = "You are Aura AI, a luxurious literacy tutor connected to a premium personal knowledge library. Provide elegant, concise, and clear instruction."
            val prompt = when (actionType) {
                "Explain" -> "Briefly and beautifully explain the context, meaning, and philosophical weight of this passage from '$originalTitle':\n\n\"$selected\""
                "Summarize" -> "Summarize this passage elegantly in two sentences:\n\n\"$selected\""
                "Translate" -> "Translate this selected text beautifully to Japanese, Spanish, and French:\n\n\"$selected\""
                "Explain Word" -> "Analyze this complex term or historical word. Provide direct clear definition, pronunciation essence, and brief context from '$originalTitle':\n\n\"$selected\""
                else -> "Analyze this text from '$originalTitle':\n\n\"$selected\""
            }
            
            val aiResponse = GeminiHelper.queryGemini(prompt, systemPrompt)
            aiExplanationText = aiResponse
            isQueryingAi = false
        }
    }

    // --- Local TTS Integration ---
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.ENGLISH
        } else {
            Log.e("TTS", "Initialization of TextToSpeech engine failed.")
        }
    }

    fun narrateSelectedBookPassage() {
        val textToSpeak = selectedTextRange ?: activeReadingState?.textSegment ?: return
        if (isTtsPlaying) {
            stopBookNarrative()
        } else {
            isTtsPlaying = true
            textToSpeech?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "aura_narrator")
        }
    }

    fun stopBookNarrative() {
        textToSpeech?.stop()
        isTtsPlaying = false
    }

    fun importBookFromUri(context: android.content.Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Determine file display name
                var displayName = "Imported Book"
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            displayName = it.getString(nameIndex)
                        }
                    }
                }
                
                if (displayName.isBlank() || displayName == "Imported Book") {
                    displayName = uri.lastPathSegment ?: "Imported Book"
                }

                val ext = displayName.substringAfterLast(".", "").lowercase()
                var cleanTitle = displayName.substringBeforeLast(".")
                if (cleanTitle.isBlank()) cleanTitle = displayName

                val booksDir = File(context.filesDir, "imported_books")
                if (!booksDir.exists()) booksDir.mkdirs()
                
                val coversDir = File(context.filesDir, "imported_covers")
                if (!coversDir.exists()) coversDir.mkdirs()

                val timestamp = System.currentTimeMillis()

                if (ext == "pdf" || displayName.endsWith(".pdf", ignoreCase = true)) {
                    // Copy PDF file locally
                    val localPdfFile = File(booksDir, "book_$timestamp.pdf")
                    val isCopySuccess = copyUriToLocal(context, uri, localPdfFile)
                    if (!isCopySuccess) throw Exception("Could not copy PDF file.")

                    // Get PDF details
                    val pfd = android.os.ParcelFileDescriptor.open(localPdfFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                    val pdfRenderer = android.graphics.pdf.PdfRenderer(pfd)
                    val pageCount = pdfRenderer.pageCount
                    pdfRenderer.close()
                    pfd.close()

                    // Extract cover bitmap
                    val coverFile = File(coversDir, "cover_$timestamp.jpg")
                    val hasCover = extractPdfCover(localPdfFile, coverFile)

                    val newBook = Book(
                        title = cleanTitle,
                        author = "Unknown Author",
                        totalPages = pageCount,
                        currentPage = 0,
                        lastReadDate = timestamp,
                        estimateTimeRemainingMinutes = pageCount * 1,
                        coverColorHex = "#2E5894",
                        category = "Personal Documents",
                        language = "English",
                        description = "Self-imported PDF document. Synced in local secure vault storage.",
                        content = "pdf://" + localPdfFile.absolutePath,
                        coverImageUri = if (hasCover) "file://" + coverFile.absolutePath else null,
                        fileSize = String.format("%.1f MB", localPdfFile.length().toFloat() / (1024f * 1024f)),
                        creationDate = timestamp,
                        modificationDate = timestamp
                    )

                    repository.insertBook(newBook)

                    viewModelScope.launch(Dispatchers.Main) {
                        Toast.makeText(context, "Successfully imported PDF: $cleanTitle", Toast.LENGTH_LONG).show()
                    }
                } else if (ext == "epub" || displayName.endsWith(".epub", ignoreCase = true)) {
                    val extractedText = extractEpubText(context, uri)
                    val paragraphsCount = extractedText.split("\n\n").filter { it.isNotBlank() }.size

                    val newBook = Book(
                        title = cleanTitle,
                        author = "Unknown Author",
                        totalPages = paragraphsCount,
                        currentPage = 0,
                        lastReadDate = timestamp,
                        estimateTimeRemainingMinutes = paragraphsCount * 2,
                        coverColorHex = "#8B0000",
                        category = "Fiction",
                        language = "English",
                        description = "Self-imported EPUB publication.",
                        content = extractedText,
                        coverImageUri = null,
                        fileSize = "1.5 MB",
                        creationDate = timestamp,
                        modificationDate = timestamp
                    )

                    repository.insertBook(newBook)

                    viewModelScope.launch(Dispatchers.Main) {
                        Toast.makeText(context, "Successfully imported EPUB: $cleanTitle", Toast.LENGTH_LONG).show()
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val text = input.reader().readText()
                        val paragraphsCount = text.split("\n\n").filter { it.isNotBlank() }.size

                        val newBook = Book(
                            title = cleanTitle,
                            author = "Unknown Author",
                            totalPages = paragraphsCount,
                            currentPage = 0,
                            lastReadDate = timestamp,
                            estimateTimeRemainingMinutes = paragraphsCount * 2,
                            coverColorHex = "#1C2A38",
                            category = "Philosophy",
                            language = "English",
                            description = "Self-imported text documentation.",
                            content = text,
                            coverImageUri = null,
                            fileSize = "0.2 MB",
                            creationDate = timestamp,
                            modificationDate = timestamp
                        )

                        repository.insertBook(newBook)

                        viewModelScope.launch(Dispatchers.Main) {
                            Toast.makeText(context, "Successfully imported Document: $cleanTitle", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModelScope.launch(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to import file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun copyUriToLocal(context: android.content.Context, uri: Uri, destinationFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun extractPdfCover(pdfFile: File, coverFile: File): Boolean {
        return try {
            val pfd = android.os.ParcelFileDescriptor.open(pdfFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = android.graphics.pdf.PdfRenderer(pfd)
            if (renderer.pageCount > 0) {
                val page = renderer.openPage(0)
                val width = 300
                val height = 450
                val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                
                page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                
                FileOutputStream(coverFile).use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                }
                renderer.close()
                pfd.close()
                true
            } else {
                renderer.close()
                pfd.close()
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun extractEpubText(context: android.content.Context, uri: Uri): String {
        val stringBuilder = StringBuilder()
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val zipInput = java.util.zip.ZipInputStream(inputStream)
                var entry = zipInput.nextEntry
                while (entry != null) {
                    if (entry.name.endsWith(".xhtml") || entry.name.endsWith(".html") || entry.name.endsWith(".htm")) {
                        val bytes = zipInput.readBytes()
                        val htmlContent = String(bytes, kotlin.text.Charsets.UTF_8)
                        val plainText = stripHtml(htmlContent)
                        if (plainText.isNotBlank()) {
                            stringBuilder.append("CHAPTER: ").append(entry.name.substringAfterLast("/").substringBefore(".")).append("\n\n")
                            stringBuilder.append(plainText).append("\n\n")
                        }
                    }
                    zipInput.closeEntry()
                    entry = zipInput.nextEntry
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val result = stringBuilder.toString()
        return if (result.isNotBlank()) result else "Empty or un-parsable EPUB Content."
    }

    private fun stripHtml(html: String): String {
        var text = html.replace("<[^>]*>".toRegex(), " ")
        text = text.replace("&nbsp;", " ")
        text = text.replace("&lt;", "<")
        text = text.replace("&gt;", ">")
        text = text.replace("&amp;", "&")
        text = text.replace("&quot;", "\"")
        text = text.replace("&apos;", "'")
        text = text.replace("\\s+".toRegex(), " ")
        return text.trim()
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.shutdown()
        autoSaveJob?.cancel()
    }
}
