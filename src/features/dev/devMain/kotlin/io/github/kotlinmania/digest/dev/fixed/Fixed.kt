// port-lint: source dev/fixed.rs
package io.github.kotlinmania.digest.dev.fixed

import io.github.kotlinmania.digest.FixedOutput
import io.github.kotlinmania.digest.FixedOutputReset
import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.digest.digest.HashMarker
import io.github.kotlinmania.digest.digest.digestNewD
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.slice.chunks

/**
 * Fixed-output resettable digest test via the `Digest` trait
 */
public fun <D> fixedResetTest(input: List<UByte>, output: List<UByte>, cloneDFn: (D) -> D = { it }, newDFn: () -> D = { digestNewD<D>() }): String? where D : FixedOutputReset<D>, D : Update<*>, D : HashMarker {
    val hasher = newDFn<D>({ "" })
    // Test that it works when accepting the message all at once
    hasher.update(input)
    val hasher2 = cloneDFn(hasher)
    if (hasher.finalize() != output) {
        return "whole message"
    }
    // Test if reset works correctly
    hasher2.reset()
    hasher2.update(input)
    if (hasher2.finalizeReset() != output) {
        return "whole message after reset"
    }
    // Test that it works when accepting the message in chunks
    for (n in 1 until min(17, input.size)) {
        val hasher1 = newDFn<D>({ "" })
        for (chunk in input.chunks(n)) {
            hasher1.update(chunk)
            hasher2.update(chunk)
        }
        if (hasher1.finalize() != output) {
            return "message in chunks"
        }
        if (hasher2.finalizeReset() != output) {
            return "message in chunks"
        }
    }
    return null
}

/**
 * Variable-output resettable digest test
 */
public fun <D> fixedTest(input: List<UByte>, output: List<UByte>, defaultDFn: () -> D): String? where D : FixedOutput<D> {
    val hasher = defaultDFn()
    // Test that it works when accepting the message all at once
    hasher.update(input)
    if (hasher.finalizeFixed() != output) {
        return "whole message"
    }
    // Test that it works when accepting the message in chunks
    for (n in 1 until min(17, input.size)) {
        val hasher1 = defaultDFn()
        for (chunk in input.chunks(n)) {
            hasher1.update(chunk)
        }
        if (hasher1.finalizeFixed() != output) {
            return "message in chunks"
        }
    }
    return null
}
