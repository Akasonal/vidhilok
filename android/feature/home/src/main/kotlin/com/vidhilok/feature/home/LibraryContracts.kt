package com.vidhilok.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Text in each language; [pick] falls back to Hindi, then anything available. */
data class Localized(val mai: String?, val hi: String?, val en: String?) {
    fun pick(language: String): String =
        when (language) { "mai" -> mai; "hi" -> hi; else -> en } ?: hi ?: en ?: mai.orEmpty()
}

/** [mithila]: part of Vidhilok's own Mithila collection, listed in its own section for every language. */
data class BookSummary(val id: String, val title: Localized, val verseCount: Int, val mithila: Boolean = false)

/** [meaning] is the verse's translation or explanation, when the book has one. */
data class Verse(val id: String, val n: Int, val kind: String, val text: String, val meaning: Localized? = null)

data class Chapter(val n: Int, val title: Localized, val verses: List<Verse>)

data class Book(
    val id: String,
    val title: Localized,
    val about: Localized?,
    /** Acknowledgement of translators/publishers, shown at the end of the text and the About page. */
    val credit: Localized? = null,
    /** False until a Panditji has checked the text (PRD R-LIB-2); the reader says so. */
    val checked: Boolean,
    val chapters: List<Chapter>,
)

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
    data object NoNetwork : Load<Nothing>
    data object Error : Load<Nothing>
}

/** Books from our server; a book once opened is kept on the phone for offline reading. Implemented in :app. */
interface LibraryGateway {
    suspend fun books(): Load<List<BookSummary>>
    suspend fun book(id: String): Load<Book>
}

class LibraryViewModel(private val gateway: LibraryGateway) : ViewModel() {
    private val _books = MutableStateFlow<Load<List<BookSummary>>>(Load.Loading)
    val books: StateFlow<Load<List<BookSummary>>> = _books.asStateFlow()

    private val _book = MutableStateFlow<Load<Book>>(Load.Loading)
    val book: StateFlow<Load<Book>> = _book.asStateFlow()

    fun loadBooks(force: Boolean = false) {
        if (!force && _books.value is Load.Ready) return
        _books.value = Load.Loading
        viewModelScope.launch { _books.value = gateway.books() }
    }

    fun openBook(id: String) {
        val current = (_book.value as? Load.Ready)?.value
        if (current?.id == id) return
        _book.value = Load.Loading
        viewModelScope.launch { _book.value = gateway.book(id) }
    }
}
