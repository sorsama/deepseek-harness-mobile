package com.labteto.dshmobile.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

/** `quoteBlock` writes the blockquote the harness reads back as a quotation. */
class QuoteTextTest {

    @Test
    fun everyLineOfThePassageCarriesItsOwnMarker() {
        assertEquals("> one\n> two", quoteBlock("one\ntwo"))
    }

    @Test
    fun aBlankLineInsideThePassageKeepsTheQuoteUnbroken() {
        assertEquals("> one\n>\n> two", quoteBlock("one\n\ntwo"))
    }

    @Test
    fun thePassageIsTrimmedBeforeItIsMarked() {
        assertEquals("> one", quoteBlock("\n  one  \n"))
    }

    @Test
    fun whitespaceAloneHasNothingToQuote() {
        assertEquals("", quoteBlock("   \n\t "))
    }

    @Test
    fun anEmptyPassageQuotesNothing() {
        assertEquals("", quoteBlock(""))
    }

    @Test
    fun aTrailingBlankLineDoesNotAddAnEmptyMarker() {
        assertEquals("> one", quoteBlock("one\n\n"))
    }
}
