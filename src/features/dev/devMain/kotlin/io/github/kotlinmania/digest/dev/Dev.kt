// port-lint: source dev.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.digest.dev

import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.digest.dev.rng.RNG

// Development-related functionality

/**
 * Feed ~1 MiB of pseudorandom data to an updatable state.
 */
public fun <D : Update<*>> feedRand16mib(d: D) {
    val buf = UByteArray(1024) { 0u.toUByte() }
    val rng = RNG
    val n = 16 * (1 shl 20) / buf.size
    for (unused in 0 until n) {
        rng.fill(buf)
        d.update(buf)
        // additional byte, so size of fed data
        // will not be multiple of block size
        d.update(listOf(42u.toUByte()))
    }
}

private const val NEW_TEST_TEMPLATE: String = "fun \$name() { import digest.dev.blobby.Blob2Iterator; val data = includeBytes(concat(\"data/\", \$testName, \".blb\")); forLoop(i, row) input Blob2Iterator.new(data).unwrap().enumerate() { val [input, output] = row.unwrap(); ifBranch val Some(desc) = \$testFunc.<\$hasher>(input, output) { panic(\"\\n\\\n                         Failed test №{}: {}\\n\\\n                         input:\\t{:?}\\n\\\n                         output:\\t{:?}\\n\", i, desc, input, output,); } } }"

private const val BENCH_UPDATE_TEMPLATE: String = "\$(fun \$name(b: Bencher) { val var d = \$init; val data = [0; \$bs]; b.iter(|| { digest.Update.update(d, data[..]); }); b.bytes = \$bs; }) *"

/**
 * Define hash function test
 */

public fun newTest(name: String = "", testName: String = "", hasher: String = "", testFunc: String = ""): String =
    arrayOf("\$name" to name, "\$testName" to testName, "\$hasher" to hasher, "\$testFunc" to testFunc).fold(NEW_TEST_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }

/**
 * Define [`Update`][Update] impl benchmark
 */

public fun benchUpdate(init: String = "", name: String = "", bs: String = ""): String =
    arrayOf("\$init" to init, "\$name" to name, "\$bs" to bs).fold(BENCH_UPDATE_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
