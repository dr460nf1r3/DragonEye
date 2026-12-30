package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FOREIGN = "http://gr\u0430fana.example/runbooks/node-down?host=web-1&since=now-3h#steps"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AddressScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun `a page`() = picture(name = "Address", address = "https://wiki.example.org/runbooks/node-down?host=web-1")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `a page with warnings`() = picture(name = "Address_warnings_dark", address = FOREIGN)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `a page with warnings in German`() = picture(name = "Address_warnings_german", address = FOREIGN)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `an address of another app in German`() =
        picture(name = "Address_refused_german", address = "intent://scan#Intent;scheme=zxing;end")

    private fun picture(
        name: String,
        address: String,
    ) = compose.windowPicture(name) { AddressSheet(address = address, onDismiss = {}, onOpen = {}) }
}
