package org.dr460nf1r3.dragoneye.core.alerts.template

/** Adds the [template] in the place of the one with the name [replaced]. One with the same name is replaced too. */
public fun List<SilenceTemplate>.with(
    template: SilenceTemplate,
    replaced: String? = null,
): List<SilenceTemplate> =
    (without(template.name).without(replaced) + template)
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

public fun List<SilenceTemplate>.without(name: String?): List<SilenceTemplate> = filterNot { it.name == name }
