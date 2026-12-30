package io.github.dizag.magnifier.core.voice

/**
 * What the stress model is asked about one sentence. The tables have a row for each word, one after another.
 *
 * @property ids the pieces of the sentence, by number
 * @property tokWord to which word each piece belongs, or -1
 * @property chars the letters of each word, by number: [wordCount] rows of [letterCount]
 * @property vpos at which letter each vowel of a word is: [wordCount] rows of [vowelCount]
 * @property vmask whether there is such a vowel, in the form of [vpos]
 * @property cap 1 for a word with a capital letter
 */
class StressBatch(
    val ids: LongArray,
    val tokWord: LongArray,
    val chars: LongArray,
    val vpos: LongArray,
    val vmask: BooleanArray,
    val cap: FloatArray,
    val letterCount: Int,
    val vowelCount: Int,
) {
    val wordCount: Int get() = cap.size

    /** The model takes several sentences and is told which pieces are not padding. Here there is only one. */
    val att: LongArray get() = LongArray(ids.size) { 1 }
}
