package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.layoutString

/** The smallest layout of a tile. No service shows it yet, because the watch has no alerts. */
internal fun countLayout(
    context: Context,
    device: DeviceParameters,
    firing: Int,
): LayoutElement =
    materialScope(context, device) {
        primaryLayout(
            titleSlot = { text(context.getString(R.string.tile_title).layoutString) },
            mainSlot = { text("$firing".layoutString, typography = Typography.NUMERAL_LARGE) },
            bottomSlot = { text(context.getString(R.string.tile_firing).layoutString) },
        )
    }
