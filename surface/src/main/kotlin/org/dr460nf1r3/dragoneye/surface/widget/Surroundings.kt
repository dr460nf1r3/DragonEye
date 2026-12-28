package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/**
 * What is around the value: the [top] above it, and the [age] below it. An old value has a clock in its age, or next
 * to it if the age has no space.
 */
internal data class Surroundings(
    val top: String? = null,
    val age: String? = null,
)

/** The least important part leaves first: the reason of an old value, then its time, then the title. */
internal fun SurfaceText.cardChoices(
    title: String,
    content: SurfaceContent<*>,
): List<Surroundings> {
    val ages = listOfNotNull(age(content), (content as? SurfaceContent.Stale)?.let(::shortAge))
    return ages.map { Surroundings(top = title, age = it) } + Surroundings(top = title)
}

/** A row has one part next to the value. The time of an old value is more important than the [title]. */
internal fun SurfaceText.rowChoices(
    title: String,
    content: SurfaceContent<*>,
): List<Surroundings> {
    val old = content as? SurfaceContent.Stale
    return listOfNotNull(old?.let { Surroundings(age = shortAge(it)) }, Surroundings(top = title))
}
