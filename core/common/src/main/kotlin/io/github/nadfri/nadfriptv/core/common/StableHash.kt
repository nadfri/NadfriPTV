package io.github.nadfri.nadfriptv.core.common

private const val FNV_OFFSET_BASIS = -0x340d631b7bdddcdbL
private const val FNV_PRIME = 0x100000001b3L

/**
 * 64-bit FNV-1a hash of the string, stable across runs and devices (unlike [hashCode] on arbitrary
 * objects). Used to give M3U entries, which have no id, a short stable key.
 */
fun String.stableHash64(): Long {
    var hash = FNV_OFFSET_BASIS
    for (char in this) {
        hash = (hash xor char.code.toLong()) * FNV_PRIME
    }
    return hash
}

/** [stableHash64] written as 16 hexadecimal characters. */
fun String.stableKey(): String = stableHash64().toULong().toString(radix = 16).padStart(length = 16, padChar = '0')
