package io.github.dizag.trackpad.core.hid

enum class FieldKind { INPUT, OUTPUT, FEATURE }

/** A collection instance; instances are told apart by identity. */
class ParsedCollection(val type: Int)

/** One main item with the state that applied to it. Usages are `page shl 16 or usage`. */
class ParsedField(
    val kind: FieldKind,
    val reportId: Int,
    val size: Int,
    val count: Int,
    val flags: Int,
    val usages: List<Int>,
    val logical: Pair<Int, Int>,
    val physical: Pair<Int, Int>,
    val unitExponent: Int,
    val collections: List<ParsedCollection>,
) {
    val bits: Int get() = size * count
}

class ParsedDescriptor(val fields: List<ParsedField>) {
    fun inputBits(reportId: Int) = bits(FieldKind.INPUT, reportId)
    fun outputBits(reportId: Int) = bits(FieldKind.OUTPUT, reportId)
    fun featureBits(reportId: Int) = bits(FieldKind.FEATURE, reportId)

    private fun bits(kind: FieldKind, reportId: Int) =
        fields.filter { it.kind == kind && it.reportId == reportId }.sumOf { it.bits }
}

/** Parses HID short items; fails on anything it does not understand and on unbalanced collections. */
fun parse(bytes: ByteArray): ParsedDescriptor {
    val fields = mutableListOf<ParsedField>()
    val open = mutableListOf<ParsedCollection>()
    val global = mutableMapOf<Int, Pair<Int, Int>>() // tag -> (unsigned, signed)
    val usages = mutableListOf<Int>()
    var usageMin: Int? = null
    var at = 0

    fun unsigned(tag: Int) = global[tag]?.first ?: 0
    fun signed(tag: Int) = global[tag]?.second ?: 0

    while (at < bytes.size) {
        val prefix = bytes[at++].toInt() and 0xFF
        val length = intArrayOf(0, 1, 2, 4)[prefix and 0x03]
        check(at + length <= bytes.size) { "truncated item at ${at - 1}" }
        var value = 0
        for (i in 0 until length) value = value or ((bytes[at + i].toInt() and 0xFF) shl (8 * i))
        at += length
        val signedValue = if (length == 0) 0 else value shl (32 - 8 * length) shr (32 - 8 * length)

        fun usage() = if (length == 4) value else (unsigned(USAGE_PAGE) shl 16) or value

        fun field(kind: FieldKind) {
            check(open.isNotEmpty()) { "field outside a collection" }
            fields += ParsedField(
                kind = kind,
                reportId = unsigned(REPORT_ID),
                size = unsigned(REPORT_SIZE),
                count = unsigned(REPORT_COUNT),
                flags = value,
                usages = usages.toList(),
                logical = signed(LOGICAL_MIN) to signed(LOGICAL_MAX),
                physical = signed(PHYSICAL_MIN) to signed(PHYSICAL_MAX),
                // Four bits with a sign.
                unitExponent = unsigned(UNIT_EXPONENT) shl 28 shr 28,
                collections = open.toList(),
            )
        }

        when (val tag = prefix and 0xFC) {
            USAGE_PAGE, LOGICAL_MIN, LOGICAL_MAX, PHYSICAL_MIN, PHYSICAL_MAX,
            UNIT_EXPONENT, REPORT_SIZE, REPORT_ID, REPORT_COUNT -> global[tag] = value to signedValue
            USAGE -> usages += usage()
            USAGE_MIN -> usageMin = usage()
            USAGE_MAX -> usages += checkNotNull(usageMin) { "usage max without min" }..usage()
            INPUT -> field(FieldKind.INPUT)
            OUTPUT -> field(FieldKind.OUTPUT)
            FEATURE -> field(FieldKind.FEATURE)
            COLLECTION -> open += ParsedCollection(value)
            END_COLLECTION -> {
                check(open.isNotEmpty()) { "end of a collection that was never opened" }
                open.removeAt(open.lastIndex)
            }
            else -> error("unknown item 0x${prefix.toString(16)} at ${at - length - 1}")
        }
        // Local items apply only up to the next main item.
        if (prefix and 0x0C == 0) {
            usages.clear()
            usageMin = null
        }
    }
    check(open.isEmpty()) { "${open.size} collections left open" }
    return ParsedDescriptor(fields)
}

private const val USAGE_PAGE = 0x04
private const val USAGE = 0x08
private const val LOGICAL_MIN = 0x14
private const val USAGE_MIN = 0x18
private const val LOGICAL_MAX = 0x24
private const val USAGE_MAX = 0x28
private const val PHYSICAL_MIN = 0x34
private const val PHYSICAL_MAX = 0x44
private const val UNIT_EXPONENT = 0x54
private const val REPORT_SIZE = 0x74
private const val INPUT = 0x80
private const val REPORT_ID = 0x84
private const val OUTPUT = 0x90
private const val REPORT_COUNT = 0x94
private const val COLLECTION = 0xA0
private const val FEATURE = 0xB0
private const val END_COLLECTION = 0xC0
