package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

// What makes it hard to know where the page leads or who can read it.
@Composable
internal fun AddressWarnings(page: WebPage) {
    if (page.hasOtherLetters) {
        NoticeCard(
            severity = Severity.WARNING,
            title = stringResource(R.string.ui_other_letters),
            explanation = stringResource(R.string.ui_other_letters_hint, page.host),
        )
    }
    if (!page.isEncrypted) {
        NoticeCard(
            severity = Severity.WARNING,
            title = stringResource(R.string.ui_not_encrypted),
            explanation = stringResource(R.string.ui_not_encrypted_hint),
        )
    }
}
