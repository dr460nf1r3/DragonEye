package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

private const val FIRST_FACTOR = 0xcc9e2d51u
private const val SECOND_FACTOR = 0x1b873593u
private const val FIRST_MIX = 0x85ebca6bu
private const val SECOND_MIX = 0xc2b2ae35u
private const val STEP = 0xe6546b64u
private const val STEP_FACTOR = 5u
private const val FIRST_TURN = 15
private const val SECOND_TURN = 13
private const val HALF = 16
private const val BLOCK = 4
private const val BYTE = 8
private const val BYTE_MASK = 0xff

/**
 * The hash of the lower bytes of a text, 32 bits of MurmurHash3 with the seed 0.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/murmur3.ts of Grafana 13.4.0 (MIT).
 */
internal fun murmurHash(text: String): UInt {
    var hash = 0u
    for (block in text.chunked(BLOCK)) {
        val bits =
            block.foldIndexed(0u) { index, sum, letter ->
                sum or (letter.code and BYTE_MASK).toUInt().shl(BYTE * index)
            }
        hash = hash xor (bits * FIRST_FACTOR).rotateLeft(FIRST_TURN) * SECOND_FACTOR
        if (block.length == BLOCK) hash = hash.rotateLeft(SECOND_TURN) * STEP_FACTOR + STEP
    }
    hash = hash xor text.length.toUInt()
    hash = (hash xor (hash shr HALF)) * FIRST_MIX
    hash = (hash xor (hash shr SECOND_TURN)) * SECOND_MIX
    return hash xor (hash shr HALF)
}
