/**
 * @param tones The tones, that are being played, see tone object
 * @param octave The octave, in which the tone is playing
 * @param duration The duration for the tone in eighth notes
 */

data class Node(val tones: List<Tone>, val octave: Int, val duration: Int)