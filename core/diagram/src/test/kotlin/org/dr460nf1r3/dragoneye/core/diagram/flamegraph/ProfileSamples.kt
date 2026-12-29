package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf

private val CALL = Regex("""\[(\d)[^\[]*]""")

internal fun profileFrame(
    levels: List<Int>,
    values: List<Number>,
    own: List<Number> = values.map { 0 },
    names: List<String> = levels.indices.map(Int::toString),
) = Frame(
    refId = "A",
    name = "profile",
    fields =
        listOf(
            fieldOf("level", *levels.toTypedArray()),
            fieldOf("value", *values.toTypedArray()),
            fieldOf("self", *own.toTypedArray()),
            fieldOf("label", names),
        ),
)

internal fun Frame.with(
    laterValues: List<Number>,
    laterOwn: List<Number>,
) = copy(
    fields =
        fields +
            fieldOf("valueRight", *laterValues.toTypedArray()) +
            fieldOf("selfRight", *laterOwn.toTypedArray()),
)

internal fun read(frame: Frame): Profile = (profileOf(frame) as ProfileResult.Read).profile

/**
 * The digit of a call is its name, and its length is its cost. Ported from
 * packages/grafana-flamegraph/src/FlameGraph/testHelpers.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun drawnProfile(text: String): Profile {
    val calls =
        text.lines().flatMapIndexed { level, line ->
            CALL.findAll(line).map { Triple(level, it.range, it.groupValues[1]) }
        }
    val sorted = calls.sortedWith(compareBy({ (_, range) -> range.first }, { (level) -> level }))
    val values = sorted.map { (_, range) -> range.count() }
    val own =
        sorted.map { (level, range) ->
            range.count() -
                calls.filter { (below, part) -> below == level + 1 && part.first in range }.sumOf { it.second.count() }
        }
    return read(
        profileFrame(levels = sorted.map { it.first }, values = values, own = own, names = sorted.map { it.third }),
    )
}

/** A function that needs half of the time. */
internal fun halfProfile() =
    profileFrame(
        levels = listOf(0, 1),
        values = listOf(100, 50),
        own = listOf(50, 50),
        names = listOf("total", "f"),
    )

/** A shop that spends most of its time in the database. */
internal fun shopProfile() =
    profileFrame(
        levels = listOf(0, 1, 2, 3, 3, 2, 3, 4, 1, 2, 2, 1, 1, 1),
        values = listOf(4_000, 2_600, 1_500, 900, 400, 900, 700, 350, 1_100, 600, 300, 8, 6, 5),
        own = listOf(281, 200, 200, 900, 400, 200, 350, 350, 200, 600, 300, 8, 6, 5),
        names =
            listOf(
                "total",
                "net/http.(*conn).serve",
                "github.com/acme/shop/pkg/cart.(*Cart).Load",
                "database/sql.(*DB).Query",
                "encoding/json.Unmarshal",
                "github.com/acme/shop/pkg/stock.(*Stock).Reserve",
                "database/sql.(*DB).Query",
                "crypto/tls.(*Conn).Read",
                "runtime.gcBgMarkWorker",
                "runtime.scanobject",
                "runtime.greyobject",
                "runtime.mcall",
                "runtime.morestack",
                "runtime.futex",
            ),
    ).inMilliseconds()

internal fun Frame.inMilliseconds() =
    copy(fields = fields.map { if (it.name == "level") it else it.copy(options = FieldOptions(unit = "ms")) })
