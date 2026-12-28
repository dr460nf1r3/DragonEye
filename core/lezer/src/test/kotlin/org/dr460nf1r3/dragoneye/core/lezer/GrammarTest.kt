package org.dr460nf1r3.dragoneye.core.lezer

import org.junit.Assert.assertEquals
import org.junit.Test

/** The expected trees come from `@lezer/lr` 1.4.10 and the parser that `lezer-generator` made from the same grammar. */
class GrammarTest {
    private val grammar = sumsGrammar()

    @Test
    fun `reads a text that follows the grammar`() {
        assertTrees(
            "1" to "Sums(Number)",
            "1+2*3" to "Sums(Sum(Number,Plus,Sum(Number,Times,Number)))",
            "(1+2)*3" to "Sums(Sum(Group(Sum(Number,Plus,Number)),Times,Number))",
            "f()" to "Sums(Call(Identifier))",
            "f(1,a+2)" to "Sums(Call(Identifier,Number,Sum(Identifier,Plus,Number)))",
            "[1 2 3]" to "Sums(List(Number,Number,Number))",
            "1 # one\n+ 2" to "Sums(Sum(Number,Comment,Plus,Number))",
        )
    }

    @Test
    fun `a text with an error also gives a tree`() {
        assertTrees(
            "" to "Sums(⚠)",
            "?" to "Sums(⚠)",
            "+" to "Sums(⚠(Plus))",
            "1+" to "Sums(Sum(Number,Plus,⚠))",
            "1 2" to "Sums(Number,⚠(Number))",
            "1 + ? 2" to "Sums(Sum(Number,Plus,⚠,Number))",
            "(1+2" to "Sums(Group(Sum(Number,Plus,Number),⚠))",
            "f(1," to "Sums(Call(Identifier,Number,⚠))",
            "f(1 2)" to "Sums(Call(Identifier,Number,⚠(Number)))",
            "f(1)) + 2" to "Sums(Sum(Call(Identifier,Number),⚠,Plus,Number))",
            "[1 2" to "Sums(List(Number,Number,⚠))",
            "[1 a 2]" to "Sums(List(Number,⚠(Identifier),Number))",
        )
    }

    @Test
    fun `a keyword is never a name`() {
        assertTrees(
            "not a" to "Sums(Not(Identifier))",
            "not not 1" to "Sums(Not(Not(Number)))",
            "not" to "Sums(Not(⚠))",
        )
    }

    @Test
    fun `an alternative meaning counts only where the text fits it`() {
        assertTrees(
            "max 1 2" to "Sums(Max(Number,Number))",
            "max" to "Sums(Identifier)",
            "max+1" to "Sums(Sum(Identifier,Plus,Number))",
            "max(1)" to "Sums(Call(Identifier,Number))",
        )
    }

    @Test
    fun `a word can ask what the grammar permits at its place`() {
        val answers = mutableListOf<Boolean>()
        val asking = sumsGrammar { canShift -> canShift(MAX).also(answers::add) }

        asking.parse("max + [max")

        assertEquals(listOf(true, false), answers.distinct())
    }

    private fun assertTrees(vararg trees: Pair<String, String>) {
        assertEquals(trees.toList(), trees.map { (text, _) -> text to grammar.parse(text).toString() })
    }
}
