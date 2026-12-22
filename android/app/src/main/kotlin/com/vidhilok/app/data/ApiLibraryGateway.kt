package com.vidhilok.app.data

import android.content.Context
import com.vidhilok.core.network.ApiException
import com.vidhilok.core.network.BookResponse
import com.vidhilok.core.network.LangText
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.home.Book
import com.vidhilok.feature.home.BookSummary
import com.vidhilok.feature.home.Chapter
import com.vidhilok.feature.home.LibraryGateway
import com.vidhilok.feature.home.Load
import com.vidhilok.feature.home.Localized
import com.vidhilok.feature.home.Verse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Books from the server. Every book opened once is saved as a file on the phone,
 * so it can be read later without internet (PRD F5: download for offline).
 */
class ApiLibraryGateway(private val api: VidhilokApi, context: Context) : LibraryGateway {
    private val dir = File(context.applicationContext.filesDir, "books").apply { mkdirs() }

    override suspend fun books(): Load<List<BookSummary>> = try {
        Load.Ready(api.books().books.map { BookSummary(it.id, it.title.toLocalized(), it.verses, it.collection == "mithila") })
    } catch (e: ApiException) {
        offlineList() ?: Load.Error
    } catch (e: IOException) {
        offlineList() ?: Load.NoNetwork
    }

    override suspend fun book(id: String): Load<Book> {
        val file = File(dir, "${id.filter { it.isLetterOrDigit() || it == '-' }}.json")
        return try {
            val text = api.bookJson(id)
            val book = api.parseBook(text).toBook()
            withContext(Dispatchers.IO) { file.writeText(text) }
            Load.Ready(book)
        } catch (e: Exception) {
            val saved = withContext(Dispatchers.IO) { runCatching { api.parseBook(file.readText()).toBook() }.getOrNull() }
            when {
                saved != null -> Load.Ready(saved)
                e is IOException && e !is ApiException -> Load.NoNetwork
                else -> Load.Error
            }
        }
    }

    /** Without internet, the list shows the books already saved on the phone. */
    private suspend fun offlineList(): Load<List<BookSummary>>? = withContext(Dispatchers.IO) {
        val saved = dir.listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
            runCatching { api.parseBook(f.readText()) }.getOrNull()?.let { r ->
                BookSummary(r.book.id, r.book.title.toLocalized(), r.chapters.sumOf { it.verses.size }, r.book.collection == "mithila")
            }
        }
        if (saved.isEmpty()) null else Load.Ready(saved)
    }

    private fun LangText.toLocalized() = Localized(mai, hi, en)

    private fun BookResponse.toBook() = Book(
        id = book.id,
        title = book.title.toLocalized(),
        about = book.about?.toLocalized(),
        credit = book.credit?.toLocalized(),
        checked = book.checkedBy != null,
        chapters = chapters.map { ch ->
            Chapter(ch.n, ch.title.toLocalized(), ch.verses.map { Verse(it.id, it.n, it.kind, it.original, it.meaning?.toLocalized()) })
        },
    )
}
