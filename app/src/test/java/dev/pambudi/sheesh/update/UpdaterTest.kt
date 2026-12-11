package dev.pambudi.sheesh.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test
    fun newerMinorAndPatchAreDetected() {
        assertTrue(Updater.isNewer("1.3.0", "1.2.1"))
        assertTrue(Updater.isNewer("1.2.2", "1.2.1"))
        assertTrue(Updater.isNewer("2.0.0", "1.9.9"))
        assertTrue(Updater.isNewer("1.10.0", "1.9.0"))
    }

    @Test
    fun sameOrOlderIsNotNewer() {
        assertFalse(Updater.isNewer("1.2.1", "1.2.1"))
        assertFalse(Updater.isNewer("1.2.0", "1.2.1"))
        assertFalse(Updater.isNewer("1.2", "1.2.0"))
    }

    @Test
    fun suffixesAndPrefixesAreIgnored() {
        assertFalse(Updater.isNewer("1.2.1", "1.2.1-debug"))
        assertTrue(Updater.isNewer("v1.3.0", "1.2.1-debug"))
    }

    @Test
    fun notesAreTrimmedToPlainText() {
        val notes = "## What's new\n- **Update app** from `Setelan`\n\n\nMore"
        assertEquals("What's new\n• Update app from Setelan\nMore", Updater.trimNotes(notes))
        assertEquals("ab…", Updater.trimNotes("abcdef", maxChars = 2))
    }
}
