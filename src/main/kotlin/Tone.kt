import kotlin.math.abs

/**
 * @param toneNumber C: 0; Cis: 1; D: 3; ...; H: 11
 */

class Tone(val toneNumber: Int) {
    fun shift(steps: Int): Tone {
        return Tone((toneNumber + steps) % 12)
    }

    fun mirror(mirrorTone: Tone): Tone {
        val p0 = mirrorTone.toneNumber
        return Tone((2 * p0 - toneNumber + 12) % 12)

    }

    override fun toString(): String {
        return "$toneNumber"
    }
}