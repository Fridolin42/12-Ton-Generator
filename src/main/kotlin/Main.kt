import java.io.File
import javax.sound.midi.*
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random


fun main() {
    val random = Random(1337)
    val toneRow = ToneRow(random)

    println("Grundreihe 0: " + toneRow.baseRow(0))
    println("Krebs 0: " + toneRow.crabRow(0))
    println("Umkehrung 0: " + toneRow.reversalRow(0))
    println("Krebsumkehrung 0" + toneRow.crabReversalRow(0))

    println("\nErste Reihe:")
    val r1 = generateTrail(toneRow, random, startWithBase = true)
    println("\nZweite Reihe:")
    val r2 = generateTrail(toneRow, random, 16)

    println("\nDritte Reihe:")
    val r3 = generateTrail(toneRow, random, 24)
    println("\nVierte Reihe:")
    val r4 = generateTrail(toneRow, random, 24)

    println("\nFünfte Reihe:")
    val r5 = generateTrail(toneRow, random, 30)
    println("\nSechste Reihe:")
    val r6 = generateTrail(toneRow, random, 30)

    nodesToMidi(r1, r2, r3, r4, r5, r6, "music.mid")
}

fun generateTrail(baseRow: ToneRow, random: Random, startDelay: Int = 0, startWithBase: Boolean = false): MutableList<Node> {
    val durationPool = (1..8).toMutableList()
    durationPool.shuffle()

    val trail = mutableListOf<Node>()

    if (startDelay > 0) {
        trail.add(Node(listOf(Tone(-1)), 1, startDelay))
    }

    if (startWithBase) {
        trail.addAll(rhythmicizationOfToneRow(baseRow.baseRow(0), 6, random))
        println("Grundreihe 1; Basisgeschwindigkeit: 6 Achtelschläge")
    }

    repeat(4) {
        trail.addAll(rhythmicizationOfToneRow(randomRow(baseRow, random), durationPool[0], random))
        println("; Basisgeschwindigkeit: ${durationPool[0]} Achtelschläge")
        durationPool.removeFirst()
    }

    return trail
}

fun randomRow(baseRow: ToneRow, random: Random): MutableList<Tone> {
    val i = random.nextInt(0, 12)
    when (random.nextInt(0, 4)) {
        0 -> {
            print("Grundreihe $i")
            return baseRow.baseRow(i)
        }
        1 -> {
            print("Krebs $i")
            return baseRow.crabRow(i)
        }
        2 -> {
            print("Umkehrung $i")
            return baseRow.reversalRow(i)
        }
        3 -> {
            print("Krebsumkehrung $i")
            return baseRow.crabReversalRow(i)
        }
    }
    throw Exception("Wired Stuff happened")
}

fun rhythmicizationOfToneRow(tones: MutableList<Tone>, duration: Int, random: Random): MutableList<Node> {
    val nodes = mutableListOf<Node>()
    while (tones.isNotEmpty()) {
        if (random.nextDouble() < 0.1) nodes.add(Node(listOf(Tone(-1)), 0, max(1, duration + random.nextInt(-2, 3))))

        val toneList = mutableListOf<Tone>()

        var toneNumbers = 1
        while (tones.size > toneNumbers && toneNumbers < 3 && random.nextDouble() < 0.3) toneNumbers++
        while (toneNumbers > 0) {
            toneList.add(tones[0])
            tones.removeFirst()
            toneNumbers--
        }

        nodes.add(Node(toneList, 0, max(1, duration + random.nextInt(-2, 3))))
    }
    return nodes
}

//thanks, ChatGPT, for this function ;)
fun nodesToMidi(
    row1RH: List<Node>, // Spieler 1, rechte Hand
    row1LH: List<Node>, // Spieler 1, linke Hand
    row2RH: List<Node>, // Spieler 2, rechte Hand
    row2LH: List<Node>, // Spieler 2, linke Hand
    row3RH: List<Node>, // Spieler 3, rechte Hand
    row3LH: List<Node>, // Spieler 3, linke Hand
    fileName: String,
    ppq: Int = 480,
    baseMidiPitchC4: Int = 60 // C4 = 60
) {
    val ticksPerEighth = ppq / 2 // 1 Achtelnote = ppq/2 Ticks

    // MIDI setup: Sequence Format 1 (multitrack)
    val sequence = Sequence(Sequence.PPQ, ppq)

    // Tempo-Track (Track 0) mit Tempo-Meta
    val tempoTrack = sequence.createTrack()
    val tempo = 500_000 // 120 BPM
    val tempoBytes = byteArrayOf(
        ((tempo shr 16) and 0xFF).toByte(),
        ((tempo shr 8) and 0xFF).toByte(),
        (tempo and 0xFF).toByte()
    )
    val tempoMsg = MetaMessage()
    tempoMsg.setMessage(0x51, tempoBytes, tempoBytes.size)
    tempoTrack.add(MidiEvent(tempoMsg, 0))

    // Kanal -> GM Program (0-based)
    // 0,1 = Piano; 2 = Violin (40); 3 = Cello (42); 4 = Harp (46)
    val progMap = mapOf(
        0 to 0,   // Piano (Spieler 1, beide Hände auf Kanal 0)
        1 to 0,   // Piano (Spieler 2, beide Hände auf Kanal 1)
        2 to 0,   // Piano
    )

    // Stimmen: (nodeList, channel, basePitchOffset)
    val voices = listOf(
        Triple(row1RH, 0, baseMidiPitchC4 + 12), // Spieler1 RH -> Kanal 0
        Triple(row1LH, 0, baseMidiPitchC4 - 24), // Spieler1 LH -> Kanal 0 (gleicher Kanal = beidhändig)

        Triple(row2RH, 1, baseMidiPitchC4 - 12), // Spieler2 RH -> Kanal 1
        Triple(row2LH, 1, baseMidiPitchC4 - 36), // Spieler2 LH -> Kanal 1 (gleicher Kanal = beidhändig)

        Triple(row3RH, 2, baseMidiPitchC4 + 24),
        Triple(row3LH, 2, baseMidiPitchC4 + 12),
    )

    // Erstelle für jeden verwendeten Kanal einen eigenen Track und schreibe Program/Bank-Select dort (Tick 0)
    val channelTracks = mutableMapOf<Int, Track>()
    for ((channel, program) in progMap) {
        val tr = sequence.createTrack()
        // Bank Select MSB (controller 0)
        val bankMsb = ShortMessage()
        bankMsb.setMessage(ShortMessage.CONTROL_CHANGE, channel, 0, 0)
        tr.add(MidiEvent(bankMsb, 0))
        // Bank Select LSB (controller 32)
        val bankLsb = ShortMessage()
        bankLsb.setMessage(ShortMessage.CONTROL_CHANGE, channel, 32, 0)
        tr.add(MidiEvent(bankLsb, 0))
        // Program Change
        val prog = ShortMessage()
        prog.setMessage(ShortMessage.PROGRAM_CHANGE, channel, program)
        tr.add(MidiEvent(prog, 0))
        // Set volume (CC 7) auf 100 als Ausgangswert
        val vol = ShortMessage()
        vol.setMessage(ShortMessage.CONTROL_CHANGE, channel, 7, 100)
        tr.add(MidiEvent(vol, 0))

        channelTracks[channel] = tr
    }

    // Zeitzeiger je Stimme (Ticks)
    val ticks = LongArray(voices.size) { 0L }

    for ((idx, triple) in voices.withIndex()) {
        val (nodeList, channel, basePitch) = triple
        val track = channelTracks[channel] ?: continue // nur verwendete Kanäle

        for (node in nodeList) {
            val durationTicks = max(1L, node.duration.toLong() * ticksPerEighth.toLong())

            val isRest = node.tones.isEmpty() || node.tones.all { it.toneNumber == -1 }
            if (isRest) {
                ticks[idx] += durationTicks
                continue
            }

            val velocity = when (channel) {
                2 -> 96  // Violine etwas leiser
                3 -> 96  // Cello
                4 -> 88  // Harfe sanfter
                else -> 110 // Pianos
            }

            val noteOns = mutableListOf<MidiEvent>()
            val noteOffs = mutableListOf<MidiEvent>()

            for (tone in node.tones) {
                if (tone.toneNumber == -1) continue
                var midiNote = basePitch + node.octave * 12 + tone.toneNumber
                midiNote = min(127, max(0, midiNote))

                val on = ShortMessage()
                on.setMessage(ShortMessage.NOTE_ON, channel, midiNote, velocity)
                noteOns.add(MidiEvent(on, ticks[idx]))

                val off = ShortMessage()
                // Manche Sequencer bevorzugen NOTE_ON velocity 0 statt NOTE_OFF,
                // NOTE_OFF ist aber korrekt gemäß MIDI-Spec.
                off.setMessage(ShortMessage.NOTE_OFF, channel, midiNote, 0)
                noteOffs.add(MidiEvent(off, ticks[idx] + durationTicks))
            }

            // Events in den Kanal-Track schreiben
            for (e in noteOns) track.add(e)
            for (e in noteOffs) track.add(e)

            ticks[idx] += durationTicks
        }
    }

    // MIDI-Datei schreiben (Format 1 wegen mehreren Tracks)
    val file = File(fileName)
    MidiSystem.write(sequence, 1, file)
    println("MIDI-Datei erzeugt: ${file.absolutePath}")
}