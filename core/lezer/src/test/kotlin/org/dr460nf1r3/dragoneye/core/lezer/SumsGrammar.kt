package org.dr460nf1r3.dragoneye.core.lezer

internal const val MAX: Int = 24
private const val NOT = 25

/**
 * A small language only for the tests. `lezer-generator` 1.8.0 made the tables from this grammar:
 *
 * ```
 * @precedence { call, times @left, plus @left }
 * @top Sums { expression }
 * expression { Number | Identifier | Call | List | Group | Sum | Max | Not }
 * Call { Identifier !call "(" (expression ("," expression)*)? ")" }
 * List { "[" Number* "]" }
 * Group { "(" expression ")" }
 * Sum { expression !times Times expression | expression !plus Plus expression }
 * Max { word<"max"> Number+ }
 * Not { @specialize<Identifier, "not"> expression }
 * word<text> { @extend<Identifier, text> }
 * @skip { space | Comment }
 * @tokens {
 *   Number { $[0-9]+ }
 *   Identifier { $[a-z]+ }
 *   Comment { "#" ![\n]* }
 *   Times { "*" }
 *   Plus { "+" }
 *   space { $[ \t\n]+ }
 * }
 * ```
 */
internal fun sumsGrammar(isMaxPermitted: (canShift: (Int) -> Boolean) -> Boolean = { it(MAX) }): Grammar =
    Grammar(
        Grammar.Tables(
            nodeNames = "⚠ Comment Sums Number Identifier Call List Group Sum Times Plus Max Not",
            repeatNodeCount = 2,
            topTerm = 2,
            wordNode = "Identifier",
            tokenGroups = 1,
            states =
                "\$zOYQPOOOnQPO'#CnO!SQPO'#CbOYQPO'#CcQ![QPOOOYQPO'#ChOOQO'#Cn'#CnO!dQPO'#CgO!iQPO,58{OOQO'#Cj'#" +
                    "CjO!pQPO,58|OOQO,58|,58|O!xQPO,58}OYQPO,59OOYQPO,59OO#TQPO,59SO#fQPO,59ROOQO1G.g1G.gO#zQPO1G.gO" +
                    "OQO-E6h-E6hOOQO1G.h1G.hOOQO1G.i1G.iOOQO1G.j1G.jO\$YQPO1G.jOYQPO'#CiO\$kQPO7+\$ROOQO7+\$R7+\$RO" +
                    "\$sQPO,59TOOQO-E6g-E6gOOQO<<Gm<<Gm",
            stateData =
                "%R~OaOSPOS~ORUOSPOcROfQOhVOiTO~OcWOXbXYbX_bXebXdbX~ORXOgZO~OX]OY^O~ORXO~OeaO~PYORXOgdO~OX]OY^Oe" +
                    "eO~OX]OY^O_[ae[ad[a~ORXOXZaYZa_ZaeZadZa~OX]OY^OdhOejO~OX]OYWi_WieWidWi~OdhOemO~OX]OY^Od]ae]a~O",
            goto = "!dcPPPPPddddPPddmsPPP}_UORTW]^hQibRliQYQQ`VTcY`QSOQ[RQ_TQbWQf]Qg^Rkh",
            tokenData =
                "#v~R]XYzYZzpqzst!Yxy!qyz!vz{!{{|#Q|}#V!Q![#[!}#O#d#P#Q#i#T#o#n~!PRa~XYzYZzpqz~!_SP~OY!YZ;'S!Y;'" +
                    "S;=`!k<%lO!Y~!nP;=`<%l!Y~!vOc~~!{Oe~~#QOX~~#VOY~~#[Od~~#aPR~!Q![#[~#iOf~~#nOg~~#sPS~#T#o#n",
        ),
        listOf(
            Specializer { word, _ -> Specializer.Meaning(NOT, isAlternative = false).takeIf { word == "not" } },
            Specializer { word, canShift ->
                Specializer.Meaning(MAX, isAlternative = true).takeIf { word == "max" && isMaxPermitted(canShift) }
            },
        ),
    )
