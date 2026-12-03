package com.precipite.spectra.components

import android.content.ClipDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A copied secret leaves the clipboard after its minute unless a clip copied
 * since can be read there: from the background, where no clip can be read,
 * it is cleared whatever the clipboard holds.
 */
@RunWith(AndroidJUnit4::class)
class SecretClipboardTest {
    private val clip = ClipDescription("Spectra", arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN))

    @Test
    fun theSecretOrAnUnreadableClipIsClearedAndALaterCopyIsKept() {
        assertTrue(secretClipboardOutlived(null, 42))
        assertTrue(secretClipboardOutlived(clip, clip.timestamp))
        assertFalse(secretClipboardOutlived(clip, clip.timestamp + 1))
    }
}
