package com.example.data

import kotlinx.coroutines.flow.Flow

class BookRepository(private val bookDao: BookDao) {
    val allBooks: Flow<List<Book>> = bookDao.getAllBooks()
    val allHighlights: Flow<List<Highlight>> = bookDao.getAllHighlights()
    val allSessions: Flow<List<ReadingSession>> = bookDao.getAllSessions()
    val allBookmarks: Flow<List<Bookmark>> = bookDao.getAllBookmarks()

    suspend fun getBookById(id: Long): Book? = bookDao.getBookById(id)

    suspend fun insertBook(book: Book): Long {
        return bookDao.insertBook(book)
    }

    suspend fun updateBook(book: Book) {
        bookDao.updateBook(book)
    }

    suspend fun deleteBook(book: Book) {
        bookDao.deleteBook(book)
    }

    fun getBookmarksForBook(bookId: Long): Flow<List<Bookmark>> =
        bookDao.getBookmarksForBook(bookId)

    suspend fun insertBookmark(bookmark: Bookmark): Long =
        bookDao.insertBookmark(bookmark)

    suspend fun deleteBookmark(id: Long) =
        bookDao.deleteBookmark(id)

    fun getHighlightsForBook(bookId: Long): Flow<List<Highlight>> =
        bookDao.getHighlightsForBook(bookId)

    suspend fun insertHighlight(highlight: Highlight): Long =
        bookDao.insertHighlight(highlight)

    suspend fun updateHighlight(highlight: Highlight) {
        bookDao.updateHighlight(highlight)
    }

    suspend fun deleteHighlight(id: Long) =
        bookDao.deleteHighlight(id)

    suspend fun insertSession(session: ReadingSession): Long =
        bookDao.insertSession(session)
}
