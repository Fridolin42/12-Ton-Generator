import kotlin.random.Random

class ToneRow(random: Random) {
    val row: List<Tone> = (0..11).map { Tone(it) }.toList().shuffled(random).toMutableList()

    fun baseRow(shift: Int): MutableList<Tone> {
        return row.map { it.shift(shift) }.toMutableList()
    }

    fun crabRow(shift: Int): MutableList<Tone> {
        return row.reversed().map { it.shift(shift) }.toMutableList()
    }

    fun reversalRow(shift: Int): MutableList<Tone> {
        return row.map { it.mirror(row.first()).shift(shift) }.toMutableList()
    }

    fun crabReversalRow(shift: Int): MutableList<Tone> {
        return row.reversed().map { it.mirror(row.first()).shift(shift) }.toMutableList()
    }

    override fun toString(): String {
        return "ToneRow(row=$row)"
    }
}