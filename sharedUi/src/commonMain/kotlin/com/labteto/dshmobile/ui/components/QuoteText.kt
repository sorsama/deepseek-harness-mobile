package com.labteto.dshmobile.ui.components

/**
 * A passage laid out as a Markdown blockquote, the way the harness writes one.
 *
 * The web client quotes into the composer with one `> ` per line, so a quote that arrives here as a
 * blockquote is what the agent already reads, and what a reader recognises: the reply's words can be
 * told apart from the reader's own. A blank line inside the passage keeps the quote unbroken and
 * carries the marker alone, since a bare blank line would end it in Markdown.
 *
 * Text that is only whitespace has nothing to quote and comes back empty, so the caller can treat
 * that as "nothing to insert" rather than writing an empty marker into the draft.
 */
fun quoteBlock(text: String): String {
    val passage = text.trim()
    if (passage.isEmpty()) return ""
    return passage.lineSequence()
        .joinToString("\n") { line -> if (line.isBlank()) ">" else "> $line" }
}
