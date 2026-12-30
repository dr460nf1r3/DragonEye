package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider
import java.time.Clock

class DragonEyeRuleSetProvider : RuleSetProvider {
    override val ruleSetId: RuleSetId = RuleSetId("dragoneye")

    override fun instance(): RuleSet =
        RuleSet(
            ruleSetId,
            listOf(
                ::AllocationInDraw,
                ::CommentInFunctionBody,
                ::ConsoleOutput,
                ::DeprecatedM3,
                ::HardcodedColor,
                ::HardcodedMotion,
                ::HardcodedSpacing,
                ::HardcodedTextStyle,
                ::NotNullAssertion,
                ::RegexForAndroid,
                ::SidewaysScroll,
                { config -> SuppressionWithoutReason(config, Clock.systemDefaultZone()) },
                ::TokenInLog,
                ::UnsharedComponent,
                ::UnsharedWearComponent,
                ::VagueClassName,
                ::WallClockAccess,
            ),
        )
}
