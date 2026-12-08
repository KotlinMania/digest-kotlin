// port-lint: source dev/xof.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.digest.dev.xof

import io.github.kotlinmania.digest.ExtendableOutputReset
import io.github.kotlinmania.digest.XofReader
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.slice.chunks

/**
 * Resettable XOF test
 */
public fun <Reader, D> xofResetTest(input: List<UByte>, output: List<UByte>, defaultDFn: () -> D, cloneDFn: (D) -> D = { it }): String? where D : ExtendableOutputReset<*, Reader>, Reader : XofReader {
    val hasher = defaultDFn()
    val buf = UByteArray(1024) { 0u.toUByte() }
    val buf1 = ((buf).sliceArray(0 until output.size))
    // Test that it works when accepting the message all at once
    hasher.update(input)
    val hasher2 = cloneDFn(hasher)
    hasher.finalizeXofInto(buf1)
    if (!buf1.contentEquals(output)) {
        return "whole message"
    }
    buf1.forEach({ b -> b = 0u.toUByte() })
    // Test if reset works correctly
    hasher2.reset()
    hasher2.update(input)
    hasher2.finalizeXofResetInto(buf1.toMutableList())
    if (!buf1.contentEquals(output)) {
        return "whole message after reset"
    }
    buf1.forEach({ b -> b = 0u.toUByte() })
    // Test that it works when accepting the message in chunks
    for (n in 1 until min(17, input.size)) {
        val hasher1 = defaultDFn()
        for (chunk in input.chunks(n)) {
            hasher1.update(chunk)
            hasher2.update(chunk)
        }
        hasher1.finalizeXofInto(buf1)
        if (!buf1.contentEquals(output)) {
            return "message in chunks"
        }
        buf1.forEach({ b -> b = 0u.toUByte() })
        hasher2.finalizeXofResetInto(buf1.toMutableList())
        if (!buf1.contentEquals(output)) {
            return "message in chunks"
        }
        buf1.forEach({ b -> b = 0u.toUByte() })
    }
    return null
}
