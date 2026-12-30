package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.dr460nf1r3.dragoneye.core.model.hasKnownAgeAt
import org.dr460nf1r3.dragoneye.core.model.isFreshAt
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.Duration
import java.time.Instant

private val SMALLEST = 8.sp
private val AGE_ICON = 16.dp

/**
 * For example "Updated 2 minutes ago", or the clock icon with "Saved 3 hours ago, 14:05" for a stale value. The short
 * form of a stale value is only "3 hours ago" next to the icon, and a screen reader still speaks the long one.
 */
@Composable
public fun DataAge(
    time: DataTime,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    isShort: Boolean = false,
    maxLines: Int = 2,
) {
    val now = currentMinute()
    val isStale = time.isStale
    val text = if (isStale) savedText(time.readAt, now) else updatedText(time.readAt, now)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
    ) {
        if (isStale) Icon(painterResource(R.drawable.ui_history), contentDescription = null, Modifier.size(AGE_ICON))
        Text(
            text = if (isStale && isShort) shortText(time.readAt, now) else text,
            style = style,
            autoSize =
                if (maxLines ==
                    1
                ) {
                    TextAutoSize.StepBased(minFontSize = SMALLEST, maxFontSize = style.fontSize)
                } else {
                    null
                },
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The clock icon of a stale value without its text, which a screen reader still speaks. */
@Composable
public fun AgeMark(
    time: DataTime,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(R.drawable.ui_history),
        contentDescription = savedText(readAt = time.readAt, now = currentMinute()),
        modifier = modifier.size(AGE_ICON),
    )
}

/** True if the data is too old to say what is true now, or if the newest attempt failed. */
public val DataTime.isStale: Boolean
    @Composable get() = isOutdated || !readAt.isFreshAt(currentMinute())

@Composable
@ReadOnlyComposable
private fun updatedText(
    readAt: Instant,
    now: Instant,
): String =
    if (readAt.isJustBefore(now)) {
        stringResource(R.string.ui_updated_now)
    } else {
        stringResource(R.string.ui_updated, startingAge(readAt, now))
    }

@Composable
@ReadOnlyComposable
private fun savedText(
    readAt: Instant,
    now: Instant,
): String =
    when {
        !readAt.hasRelativeAge(now) -> stringResource(R.string.ui_saved, timeText().nearMoment(readAt, now))
        readAt.isJustBefore(now) -> stringResource(R.string.ui_saved_now)
        else -> stringResource(R.string.ui_saved_age, startingAge(readAt, now), timeText().clock(readAt))
    }

@Composable
@ReadOnlyComposable
private fun shortText(
    readAt: Instant,
    now: Instant,
): String =
    when {
        !readAt.hasKnownAgeAt(now) -> timeText().nearMoment(readAt, now)
        readAt.isJustBefore(now) -> stringResource(R.string.ui_saved_now)
        else -> startingAge(readAt, now)
    }

// The German texts start with the age. The English ones do not, but an age below one day has no capital in English.
@Composable
@ReadOnlyComposable
private fun startingAge(
    readAt: Instant,
    now: Instant,
): String = timeText().age(readAt, now, AgePosition.START)

// After a day, the date says more than a number of hours. A time in the future has no age.
private fun Instant.hasRelativeAge(now: Instant): Boolean =
    hasKnownAgeAt(now) && Duration.between(this, now) < Duration.ofDays(1)

private fun Instant.isJustBefore(now: Instant): Boolean = Duration.between(this, now) < Duration.ofMinutes(1)
