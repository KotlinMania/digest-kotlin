// port-lint: source dev/variable.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.digest.dev.variable

import io.github.kotlinmania.digest.InvalidOutputSize
import io.github.kotlinmania.digest.VariableOutput
import io.github.kotlinmania.digest.VariableOutputReset
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.chunks

/**
 * Variable-output resettable digest test
 */
public fun <D> variableResetTest(input: List<UByte>, output: List<UByte>, newDFn: (Int) -> Result<D, InvalidOutputSize>): String? where D : VariableOutputReset<D> {
    val hasher = newDFn(output.size, { Result.default() }).unwrap()
    val buf = UByteArray(128) { 0u.toUByte() }
    val buf1 = ((buf).sliceArray(0 until output.size))
    // Test that it works when accepting the message all at once
    hasher.update(input)
    val hasher2 = hasher.clone()
    hasher.finalizeVariable(buf1).unwrap()
    if (!buf1.contentEquals(output)) {
        return "whole message"
    }
    buf1.forEach({ b -> b = 0u.toUByte() })
    // Test if reset works correctly
    hasher2.reset()
    hasher2.update(input)
    hasher2.finalizeVariableReset(buf1).unwrap()
    if (!buf1.contentEquals(output)) {
        return "whole message after reset"
    }
    buf1.forEach({ b -> b = 0u.toUByte() })
    // Test that it works when accepting the message in chunks
    for (n in 1 until min(17, input.size)) {
        val hasher1 = newDFn(output.size, { Result.default() }).unwrap()
        for (chunk in input.chunks(n)) {
            hasher1.update(chunk)
            hasher2.update(chunk)
        }
        hasher1.finalizeVariable(buf1).unwrap()
        if (!buf1.contentEquals(output)) {
            return "message in chunks"
        }
        buf1.forEach({ b -> b = 0u.toUByte() })
        hasher2.finalizeVariableReset(buf1).unwrap()
        if (!buf1.contentEquals(output)) {
            return "message in chunks"
        }
        buf1.forEach({ b -> b = 0u.toUByte() })
    }
    return null
}

/**
 * Variable-output resettable digest test
 */
public fun <D> variableTest(input: List<UByte>, output: List<UByte>, newDFn: (Int) -> Result<D, InvalidOutputSize>): String? where D : VariableOutput<D> {
    val hasher = newDFn(output.size, { Result.default() }).unwrap()
    val buf = UByteArray(128) { 0u.toUByte() }
    val buf1 = ((buf).sliceArray(0 until output.size))
    // Test that it works when accepting the message all at once
    hasher.update(input)
    hasher.finalizeVariable(buf1).unwrap()
    if (!buf1.contentEquals(output)) {
        return "whole message"
    }
    buf1.forEach({ b -> b = 0u.toUByte() })
    // Test that it works when accepting the message in chunks
    for (n in 1 until min(17, input.size)) {
        val hasher1 = newDFn(output.size, { Result.default() }).unwrap()
        for (chunk in input.chunks(n)) {
            hasher1.update(chunk)
        }
        hasher1.finalizeVariable(buf1).unwrap()
        if (!buf1.contentEquals(output)) {
            return "message in chunks"
        }
        buf1.forEach({ b -> b = 0u.toUByte() })
    }
    return null
}
