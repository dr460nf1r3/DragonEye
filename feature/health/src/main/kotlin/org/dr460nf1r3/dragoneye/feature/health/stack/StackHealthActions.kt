package org.dr460nf1r3.dragoneye.feature.health.stack

internal data class StackHealthActions(
    val onBack: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onOpenTargets: () -> Unit = {},
    val onOpenRules: () -> Unit = {},
)
