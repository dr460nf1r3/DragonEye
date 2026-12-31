package org.dr460nf1r3.dragoneye.core.alerts.template

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SilenceTemplateTest {
    private val now = Instant.parse("2026-12-27T06:00:00Z")
    private val web = LabelMatcher(name = "instance", value = "web-1")
    private val reboot =
        SilenceTemplate(name = "Reboot", matchers = listOf(web), minutes = 30, comment = "New kernel")

    @Test
    fun `a silence from a template starts now and has the current user as its creator`() {
        val expected =
            SilenceDraft(
                matchers = listOf(web),
                end = now + Duration.ofMinutes(30),
                creator = "Dragon",
                comment = "New kernel",
            )

        assertEquals(expected, reboot.toDraft(now, creator = "Dragon"))
    }

    @Test
    fun `a template has the length of the silence in whole minutes`() {
        val draft = reboot.toDraft(now, creator = "Dragon")
        val lengths =
            mapOf(
                draft to 30,
                draft.copy(start = now + Duration.ofMillis(700)) to 30,
                draft.copy(start = now + Duration.ofMinutes(20)) to 10,
                draft.copy(start = now - Duration.ofHours(1)) to 90,
                draft.copy(end = now) to 1,
                draft.copy(end = Instant.parse("9999-12-31T00:00:00Z")) to SilenceTemplate.MAX_MINUTES,
            )

        assertEquals(lengths.values.toList(), lengths.keys.map { it.toTemplate(now).minutes })
        assertEquals(reboot.copy(name = ""), draft.toTemplate(now))
    }

    @Test
    fun `the templates are in the order of their names, and a new name does not leave the old one`() {
        val all = listOf("backup", "Upgrade").fold(emptyList<SilenceTemplate>()) { all, name -> all.with(named(name)) }

        val added = all.with(reboot)
        assertEquals(listOf("backup", "Reboot", "Upgrade"), added.map { it.name })
        assertEquals(listOf("backup", "Upgrade", "Zone"), added.with(named("Zone"), "Reboot").map { it.name })
        assertEquals(all, added.without("Reboot"))
    }

    @Test
    fun `a changed template takes the place of the one before`() {
        val longer = reboot.copy(minutes = 60)

        assertEquals(listOf(longer), listOf(reboot).with(longer, replaced = "Reboot"))
    }

    @Test
    fun `a template without a comment is valid, and one that no silence could use is not`() {
        val wrong =
            listOf(
                named(" "),
                reboot.copy(matchers = emptyList()),
                reboot.copy(matchers = listOf(web.copy(value = "("))).withPattern(),
                reboot.copy(minutes = 0),
                reboot.copy(minutes = SilenceTemplate.MAX_MINUTES + 1),
            )

        assertEquals(true, reboot.copy(comment = "").isValid)
        assertEquals(List(wrong.size) { false }, wrong.map { it.isValid })
    }

    private fun named(name: String) = reboot.copy(name = name)

    private fun SilenceTemplate.withPattern() =
        copy(matchers = matchers.map { it.copy(operation = LabelMatcher.Operation.MATCHES) })
}
