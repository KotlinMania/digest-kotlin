// port-lint: source dev/rng.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.digest.dev.rng

import io.github.kotlinmania.rustlang.core.mem.chunksExactMut
import io.github.kotlinmania.rustlang.core.num.wrapping.Wrapping

// Xorshift RNG used for tests. Based on the `randXorshift` crate.

// chosen by fair dice roll. guaranteed to be random.

/**
 * Initial RNG state used in tests.
 */
public val RNG: XorShiftRng
    get() = XorShiftRng(x = Wrapping(0x07873B4Au), y = Wrapping(0xFAAB8FFEu), z = Wrapping(0x1745980Fu), w = Wrapping(0xB0ADB4F3u))

/**
 * Xorshift RNG instance/
 */
public open class XorShiftRng internal constructor(
    xCtorArg: Wrapping<UInt>,
    yCtorArg: Wrapping<UInt>,
    zCtorArg: Wrapping<UInt>,
    wCtorArg: Wrapping<UInt>,
) {
    public var x: Wrapping<UInt> = xCtorArg
        internal set

    public var y: Wrapping<UInt> = yCtorArg
        internal set

    public var z: Wrapping<UInt> = zCtorArg
        internal set

    public var w: Wrapping<UInt> = wCtorArg
        internal set

    public open fun fill(buf: UByteArray) {
        for (chunk in buf.chunksExactMut(4)) {
            run { val dstTmp0 = chunk; val srcTmp0 = run { val rawBits = this.nextU32(); ubyteArrayOf(rawBits.toUByte(), (rawBits shr 8).toUByte(), (rawBits shr 16).toUByte(), (rawBits shr 24).toUByte()) }; for (idxTmp0 in srcTmp0.indices) dstTmp0[idxTmp0] = srcTmp0[idxTmp0] }
        }
    }

    public open fun nextU32(): UInt {
        val x = this.x
        val t = x xor (x shl 11)
        this.x = this.y
        this.y = this.z
        this.z = this.w
        val w = this.w
        this.w = w xor (w shr 19) xor (t xor (t shr 8))
        return this.w.value
    }

    public companion object {
        public operator fun invoke(
            x: Wrapping<UInt>,
            y: Wrapping<UInt>,
            z: Wrapping<UInt>,
            w: Wrapping<UInt>,
        ): XorShiftRng = XorShiftRng(
            xCtorArg = x,
            yCtorArg = y,
            zCtorArg = z,
            wCtorArg = w,
        )
    }
}
