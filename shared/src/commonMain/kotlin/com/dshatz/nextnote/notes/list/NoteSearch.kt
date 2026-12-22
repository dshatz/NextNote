package com.dshatz.nextnote.notes.list

import com.dshatz.nextnote.data.LocalNote

/** Lowercase whitespace-separated words of [query]; empty when the query is blank. */
internal fun parseSearchTerms(query: String): List<String> =
    query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

/**
 * Notes whose title, content or folder contain every term, ignoring case.
 * Notes with more terms in the title come first; otherwise the input order is kept.
 */
internal fun searchNotes(notes: List<LocalNote>, terms: List<String>): List<LocalNote> {
    if (terms.isEmpty()) return notes
    return notes
        .filter { note ->
            val title = note.title.lowercase()
            val content = note.content.lowercase()
            val category = note.category.lowercase()
            terms.all { it in title || it in content || it in category }
        }
        .sortedByDescending { note ->
            val title = note.title.lowercase()
            terms.count { it in title }
        }
}

/** The first lines of [content] to show in a card, starting at the first line containing a term if any. */
internal fun previewLines(content: String, terms: List<String>, maxLines: Int = 5): String {
    val lines = content.lines()
    val start = terms.takeIf { it.isNotEmpty() }
        ?.let { lines.indexOfFirst { line -> val l = line.lowercase(); terms.any { it in l } } }
        ?.takeIf { it >= 0 }
        ?: lines.indexOfFirst { it.isNotBlank() }.coerceAtLeast(0)
    return lines.drop(start).take(maxLines).joinToString("\n")
}
