// port-lint: source mac.rs
package io.github.kotlinmania.digest.mac

import io.github.kotlinmania.cryptocommon.InvalidLength
import io.github.kotlinmania.cryptocommon.Key
import io.github.kotlinmania.cryptocommon.KeyInit
import io.github.kotlinmania.cryptocommon.Output
import io.github.kotlinmania.cryptocommon.OutputSizeUser
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.cryptocommon.typenum.Unsigned
import io.github.kotlinmania.digest.FixedOutput
import io.github.kotlinmania.digest.FixedOutputReset
import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.Formatter
import io.github.kotlinmania.rustlang.core.mem.ReprKind
import io.github.kotlinmania.rustlang.core.mem.StructLayout
import io.github.kotlinmania.rustlang.core.mem.StructTypeLayout
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.subtle.Choice
import io.github.kotlinmania.subtle.ConstantTimeEq

/**
 * Marker trait for Message Authentication algorithms.
 */
public interface MacMarker

/**
 * Convenience wrapper trait covering functionality of Message Authentication algorithms.
 *
 * This trait wraps [KeyInit], [Update], [FixedOutput], and [MacMarker]
 * traits and provides additional convenience methods.
 */
public interface Mac<T> : OutputSizeUser {
    /**
     * Create new value from fixed size key.
     */
    public fun new(key: Key<T>): T

    /**
     * Create new value from variable size key.
     */
    public fun newFromSlice(key: List<UByte>): Result<T, InvalidLength>

    /**
     * Update state using the provided data.
     */
    public fun update(data: List<UByte>)

    /**
     * Process input data in a chained manner.
     */
    public fun chainUpdate(data: AsRef<List<UByte>>): T

    /**
     * Obtain the result of a [Mac] computation as a [CtOutput] and consume
     * [Mac] instance.
     */
    public fun finalize(): CtOutput<T>

    /**
     * Obtain the result of a [Mac] computation as a [CtOutput] and reset
     * [Mac] instance.
     */
    public fun finalizeReset(): CtOutput<T>

    /**
     * Reset MAC instance to its initial state.
     */
    public fun reset()

    /**
     * Check if tag/code value is correct for the processed input.
     */
    public fun verify(tag: Output<T>): Result<Unit, MacError>

    /**
     * Check if tag/code value is correct for the processed input and reset
     * [Mac] instance.
     */
    public fun verifyReset(tag: Output<T>): Result<Unit, MacError>

    /**
     * Check truncated tag correctness using all bytes
     * of calculated tag.
     *
     * Returns `Error` if `tag` is not valid or not equal in length
     * to MAC's output.
     */
    public fun verifySlice(tag: List<UByte>): Result<Unit, MacError>

    /**
     * Check truncated tag correctness using all bytes
     * of calculated tag and reset [Mac] instance.
     *
     * Returns `Error` if `tag` is not valid or not equal in length
     * to MAC's output.
     */
    public fun verifySliceReset(tag: List<UByte>): Result<Unit, MacError>

    /**
     * Check truncated tag correctness using left side bytes
     * (i.e. `tag[.. n]`) of calculated tag.
     *
     * Returns `Error` if `tag` is not valid or empty.
     */
    public fun verifyTruncatedLeft(tag: List<UByte>): Result<Unit, MacError>

    /**
     * Check truncated tag correctness using right side bytes
     * (i.e. `tag[n ..]`) of calculated tag.
     *
     * Returns `Error` if `tag` is not valid or empty.
     */
    public fun verifyTruncatedRight(tag: List<UByte>): Result<Unit, MacError>
}

public fun <T> macNewT(key: Key<T>): T where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : KeyInit = macNewT<KeyInit>(key)

public fun <T> macNewFromSliceT(key: List<UByte>): Result<T, InvalidLength> where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : KeyInit = macNewFromSliceT<KeyInit>(key)

public fun <T> T.update(data: List<UByte>) where T : Update<*>, T : FixedOutput<T>, T : MacMarker {
    this.update(data)
}

public fun <T> T.chainUpdate(data: AsRef<List<UByte>>): T where T : Update<*>, T : FixedOutput<T>, T : MacMarker {
    this.update(data.asRef())
    return this
}

public fun <T> T.finalize(): CtOutput<T> where T : Update<*>, T : FixedOutput<T>, T : MacMarker = CtOutput.new(this.finalizeFixed())

public fun <T> T.finalizeReset(): CtOutput<T> where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : FixedOutputReset<T> = CtOutput.new(this.finalizeFixedReset())

public fun <T> T.reset() where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : Reset {
    this.reset()
}

public fun <T> T.verify(tag: Output<T>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker =
    if (this.finalize() == tag.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }

public fun <T> T.verifyReset(tag: Output<T>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : FixedOutputReset<T> =
    if (this.finalizeReset() == tag.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }

public fun <T> T.verifySlice(tag: List<UByte>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker {
    val n = tag.size
    if (n != T.OutputSize.USIZE) {
        return Result.Err<Unit, MacError>(MacError())
    }
    val choice = this.finalizeFixed().ctEq(tag)
    return if (choice.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }
}

public fun <T> T.verifySliceReset(tag: List<UByte>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker, T : FixedOutputReset<T> {
    val n = tag.size
    if (n != T.OutputSize.USIZE) {
        return Result.Err<Unit, MacError>(MacError())
    }
    val choice = this.finalizeFixedReset().ctEq(tag)
    return if (choice.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }
}

public fun <T> T.verifyTruncatedLeft(tag: List<UByte>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker {
    val n = tag.size
    if (n == 0 || n > T.OutputSize.USIZE) {
        return Result.Err<Unit, MacError>(MacError())
    }
    val choice = this.finalizeFixed()[0 until n].ctEq(tag)
    return if (choice.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }
}

public fun <T> T.verifyTruncatedRight(tag: List<UByte>): Result<Unit, MacError> where T : Update<*>, T : FixedOutput<T>, T : MacMarker {
    val n = tag.size
    if (n == 0 || n > T.OutputSize.USIZE) {
        return Result.Err<Unit, MacError>(MacError())
    }
    val m = T.OutputSize.USIZE - n
    val choice = this.finalizeFixed()[m until this.finalizeFixed().size].ctEq(tag)
    return if (choice.into()) {
        Result.Ok<Unit, MacError>(Unit)
    } else {
        Result.Err<Unit, MacError>(MacError())
    }
}

/**
 * Fixed size output value which provides a safe [Eq] implementation that
 * runs in constant time.
 *
 * It is useful for implementing Message Authentication Codes (MACs).
 */
public open class CtOutput<T : OutputSizeUser> internal constructor(
    bytesCtorArg: Output<T>,
) : ConstantTimeEq {
    public var bytes: Output<T> = bytesCtorArg
        internal set

    public open fun clone(): CtOutput<T> = CtOutput(bytes)

    /**
     * Get the inner [Output] array this type wraps.
     */
    public open fun intoBytes(): Output<T> = this.bytes

    public open fun ctEq(other: CtOutput<T>): Choice = this.bytes.ctEq(other.bytes)

    public open fun eq(x: CtOutput<T>): Boolean = this.ctEq(x).into()

    public companion object {
        public operator fun <T : OutputSizeUser> invoke(
            bytes: Output<T>,
        ): CtOutput<T> = CtOutput<T>(
            bytesCtorArg = bytes,
        )

        /**
         * Create a new [CtOutput] value.
         */
        public fun <T : OutputSizeUser> new(bytes: Output<T>): CtOutput<T> = CtOutput(bytes = bytes)

        public fun <T : OutputSizeUser> from(bytes: Output<T>): CtOutput<T> = CtOutput(bytes = bytes)

        public fun <T : OutputSizeUser> fromOutputT(bytes: Output<T>): CtOutput<T> = CtOutput.from(bytes.clone())
    }
}

/**
 * Error type for when the [Output] of a [Mac]
 * is not equal to the expected value.
 */
public open class MacError {
    public open fun clone(): MacError = MacError()

    override fun equals(other: Any?): Boolean = other is MacError

    override fun hashCode(): Int = 0

    public open fun fmt(f: Formatter): Result<Unit, Error> =
        run {
            f.writeStr("MAC tag mismatch")
            Result.Ok<Unit, Error>(Unit)
        }

    public companion object {
        public val TYPE_LAYOUT: StructTypeLayout<MacError> =
            StructTypeLayout(
                StructLayout.compute(
                    name = "MacError",
                    fields = emptyList(),
                    repr = ReprKind.RUST,
                ),
                { addr ->
                    MacError()
                },
                { addr, value ->
                },
            )

        public fun typeLayout(): StructTypeLayout<MacError> = TYPE_LAYOUT

        public fun default(): MacError = MacError()
    }
}
