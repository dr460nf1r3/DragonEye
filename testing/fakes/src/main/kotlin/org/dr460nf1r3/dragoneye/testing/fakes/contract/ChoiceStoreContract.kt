package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What each [ChoiceStore] does. A subclass runs these tests on its store, so a fake cannot differ from the files. */
abstract class ChoiceStoreContract {
    protected val home: Profile = SAMPLE_PROFILE
    protected val work: Profile = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    protected abstract val store: ChoiceStore

    @Test
    fun `gives back each type of value`() =
        runTest {
            val filter = LabelFilter(label = "job", operator = LabelFilter.Operator.ONE_OF, values = listOf("a", "b"))
            val selection =
                VariableSelection(
                    values =
                        mapOf(
                            "job" to VariableValue.All,
                            "host" to valueOf("a\"\\\$b"),
                            "filters" to VariableValue.Filtered(listOf(filter), groups = listOf("job")),
                        ),
                    sections = mapOf(SectionKey("0/1") to mapOf("job" to valueOf("node"))),
                )

            store.write(home, "node", selection)

            assertEquals(selection, store.read(home, "node"))
        }

    @Test
    fun `each profile and dashboard has its own choice`() =
        runTest {
            assertNull(store.read(home, "node"))
            store.write(home, "node", choosing("a"))
            store.write(work, "node", choosing("b"))
            store.write(home, "disk", choosing("c"))

            store.delete(home, "disk")
            store.delete(home, "unknown")

            assertEquals(choosing("a"), store.read(home, "node"))
            assertNull(store.read(home, "disk"))
            assertEquals(choosing("b"), store.read(work, "node"))
        }

    @Test
    fun `drops the choice that was written first`() =
        runTest {
            store.write(work, "0", choosing("other profile"))
            repeat(ChoiceStore.LIMIT) { store.write(home, "$it", choosing("$it")) }
            store.write(home, "0", choosing("again"))
            store.write(home, "new", choosing("new"))

            assertEquals(choosing("again"), store.read(home, "0"))
            assertNull(store.read(home, "1"))
            assertEquals(choosing("2"), store.read(home, "2"))
            assertEquals(choosing("other profile"), store.read(work, "0"))
        }

    @Test
    fun `keeps two choices that come at the same time`() =
        runTest {
            listOf("node", "disk").map { uid -> launch { store.write(home, uid, choosing(uid)) } }.joinAll()

            assertEquals(choosing("node"), store.read(home, "node"))
            assertEquals(choosing("disk"), store.read(home, "disk"))
        }

    protected fun choosing(value: String): VariableSelection = VariableSelection(mapOf("job" to valueOf(value)))

    private fun valueOf(text: String) = VariableValue.Chosen(listOf(VariableOption(text = text, value = text)))
}
