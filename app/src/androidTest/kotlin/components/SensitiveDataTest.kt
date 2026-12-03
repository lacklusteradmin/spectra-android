package com.precipite.spectra.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.precipite.spectra.wallets.MaskedTextField
import com.precipite.spectra.wallets.SeedPhraseWordGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A secret typed or shown sits only on nodes marked sensitive data, which
 * Android gives to accessibility tools alone. Compose gives a
 * secure field's node its unmasked text, so a field that holds a secret
 * without the mark hands it to every accessibility service.
 */
@RunWith(AndroidJUnit4::class)
class SensitiveDataTest {
    @get:Rule
    val compose = createComposeRule()

    private val secret = "hunter2-secret"

    /** Whether each node of the unmerged tree whose text or field holds [text] is sensitive data. */
    private fun holdersAreSensitive(text: String): List<Boolean> =
        compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { it.config.getOrNull(SemanticsProperties.IsSensitiveData) == true }

    private fun typeSecret() {
        compose.onNode(hasSetTextAction()).performTextInput(secret)
    }

    @Test
    fun aSecureFieldIsNotSensitiveDataOnItsOwn() {
        compose.setContent { OutlinedSecureTextField(state = remember { TextFieldState() }) }
        typeSecret()
        val holders = holdersAreSensitive(secret)
        assertTrue(holders.isNotEmpty())
        assertNotEquals(listOf(true), holders.distinct())
    }

    @Test
    fun aWalletPasswordIsHeldOnlyBySensitiveNodes() {
        compose.setContent { WalletPasswordField(remember { TextFieldState() }) }
        typeSecret()
        assertEquals(listOf(true), holdersAreSensitive(secret).distinct())
    }

    @Test
    fun aMaskedPassphraseIsHeldOnlyBySensitiveNodes() {
        compose.setContent {
            var value by remember { mutableStateOf("") }
            MaskedTextField(value, { value = it }, revealable = true)
        }
        typeSecret()
        assertEquals(listOf(true), holdersAreSensitive(secret).distinct())
    }

    @Test
    fun aTypedSeedWordOrKeyIsHeldOnlyBySensitiveNodes() {
        compose.setContent {
            var value by remember { mutableStateOf("") }
            SecretWordField(value, { value = it })
        }
        typeSecret()
        assertEquals(listOf(true), holdersAreSensitive(secret).distinct())
    }

    @Test
    fun aShownSeedPhraseIsHeldOnlyBySensitiveNodes() {
        val words = listOf("abandon", "ability", "zoo")
        compose.setContent { SeedPhraseWordGrid(words) }
        words.forEach { word -> assertEquals(word, listOf(true), holdersAreSensitive(word).distinct()) }
    }
}
