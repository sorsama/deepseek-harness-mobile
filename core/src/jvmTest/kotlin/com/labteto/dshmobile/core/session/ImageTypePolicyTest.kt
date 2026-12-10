package com.labteto.dshmobile.core.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The host is told what the bytes are, whatever the picker said. */
class ImageTypePolicyTest {

    private val accepted = listOf("image/png", "image/jpeg", "image/webp", "image/gif")

    @Test
    fun aTypeTheHostTakesIsAnsweredInTheHostsOwnSpelling() {
        assertEquals("image/png", imageTypeForHost("image/png", accepted))
    }

    @Test
    fun theSuffixOfThePickersMimeIsNotCaseSensitive() {
        assertEquals("image/jpeg", imageTypeForHost("IMAGE/JPEG", listOf("image/JPEG")))
    }

    @Test
    fun aPictureTheHostNeverNamesHasToBeReEncoded() {
        assertNull(imageTypeForHost("image/heic", accepted))
    }

    @Test
    fun aWildcardIsNotAFileType() {
        assertNull(imageTypeForHost("image/*", accepted))
    }

    @Test
    fun bytesThatDidNotDecodeTellsTheHostNothing() {
        assertNull(imageTypeForHost(null, accepted))
        assertNull(imageTypeForHost("   ", accepted))
    }
}
