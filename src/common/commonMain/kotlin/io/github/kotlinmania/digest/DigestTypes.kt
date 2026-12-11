package io.github.kotlinmania.digest

import io.github.kotlinmania.cryptocommon.Output
import io.github.kotlinmania.cryptocommon.OutputSizeUser
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Types which consume data with byte granularity.
 */
public interface Update<T> {
    /**
     * Update state using the provided data.
     */
    public fun update(data: List<UByte>)

    /**
     * Digest input data in a chained manner.
     */
    @Suppress("UNCHECKED_CAST")
    public fun chain(data: AsRef<List<UByte>>): T {
        this.update(data.asRef())
        return (this as T)
    }
}

/**
 * Trait for hash functions with fixed-size output.
 */
public interface FixedOutput<T : FixedOutput<T>> : Update<T>, OutputSizeUser {
    /**
     * Consume value and write result into provided array.
     */
    public fun finalizeInto(out: Output<T>)

    /**
     * Retrieve result and consume the hasher instance.
     */
    public fun finalizeFixed(): Output<T> {
        val out: Output<T> = Output.default()
        this.finalizeInto(out)
        return out
    }
}

/**
 * Trait for hash functions with fixed-size output able to reset themselves.
 */
public interface FixedOutputReset<T : FixedOutputReset<T>> : FixedOutput<T>, Reset {
    /**
     * Write result into provided array and reset the hasher state.
     */
    public fun finalizeIntoReset(out: Output<T>)

    /**
     * Retrieve result and reset the hasher state.
     */
    public fun finalizeFixedReset(): Output<T> {
        val out: Output<T> = Output.default()
        this.finalizeIntoReset(out)
        return out
    }
}

/**
 * Trait for reader types which are used to extract extendable output
 * from a XOF (extendable-output function) result.
 */
public interface XofReader {
    /**
     * Read output into the `buffer`. Can be called an unlimited number of times.
     */
    public fun read(buffer: MutableList<UByte>)

    /**
     * Read output into a boxed slice of the specified size.
     *
     * Can be called an unlimited number of times in combination with `read`.
     *
     * `Holder<[UByte]>` is used instead of `Vec<UByte>` to save stack space, since
     * they have size of 2 and 3 words respectively.
     */
    public fun readBoxed(n: Int): List<UByte> {
        val buf = Vec.fromElem(0u.toUByte(), n, PrimitiveLayouts.U8).intoBoxedSlice()
        this.read(buf)
        return buf
    }
}

/**
 * Trait for hash functions with extendable-output (XOF).
 */
public interface ExtendableOutput<T : ExtendableOutput<T, Reader>, out Reader> : Update<T> where Reader : XofReader {
    /**
     * Retrieve XOF reader and consume hasher instance.
     */
    public fun finalizeXof(): Reader

    /**
     * Finalize XOF and write result into `out`.
     */
    public fun finalizeXofInto(out: MutableList<UByte>) {
        this.finalizeXof().read(out)
    }

    /**
     * Compute hash of `data` and write it into `output`.
     */
    public fun digestXof(input: AsRef<List<UByte>>, output: MutableList<UByte>) {}

    /**
     * Retrieve result into a boxed slice of the specified size and consume
     * the hasher.
     *
     * `Holder<[UByte]>` is used instead of `Vec<UByte>` to save stack space, since
     * they have size of 2 and 3 words respectively.
     */
    public fun finalizeBoxed(outputSize: Int): List<UByte> {
        val buf = Vec.fromElem(0u.toUByte(), outputSize, PrimitiveLayouts.U8).intoBoxedSlice()
        this.finalizeXof().read(buf)
        return buf
    }
}

/**
 * Trait for hash functions with extendable-output (XOF) able to reset themselves.
 */
public interface ExtendableOutputReset<T : ExtendableOutputReset<T, Reader>, out Reader> : ExtendableOutput<T, Reader>, Reset {
    /**
     * Retrieve XOF reader and reset hasher instance state.
     */
    public fun finalizeXofReset(): Reader

    /**
     * Finalize XOF, write result into `out`, and reset the hasher state.
     */
    public fun finalizeXofResetInto(out: MutableList<UByte>) {
        this.finalizeXofReset().read(out)
    }

    /**
     * Retrieve result into a boxed slice of the specified size and reset
     * the hasher state.
     *
     * `Holder<[UByte]>` is used instead of `Vec<UByte>` to save stack space, since
     * they have size of 2 and 3 words respectively.
     */
    public fun finalizeBoxedReset(outputSize: Int): List<UByte> {
        val buf = Vec.fromElem(0u.toUByte(), outputSize, PrimitiveLayouts.U8).intoBoxedSlice()
        this.finalizeXofReset().read(buf)
        return buf
    }
}

/**
 * Trait for hash functions with variable-size output.
 */
public interface VariableOutput<T : VariableOutput<T>> : Update<T> {
    /**
     * Maximum size of output hash.
     */
    public val MAX_OUTPUT_SIZE: Int

    /**
     * Create new hasher instance with the given output size.
     *
     * It will return `Err(InvalidOutputSize)` in case if hasher can not return
     * hash of the specified output size.
     */
    public fun new(outputSize: Int): Result<T, InvalidOutputSize>

    /**
     * Get output size of the hasher instance provided to the `new` method
     */
    public fun outputSize(): Int

    /**
     * Write result into the output buffer.
     *
     * Returns `Err(InvalidOutputSize)` if `out` size is not equal to
     * `self.outputSize()`.
     */
    public fun finalizeVariable(out: MutableList<UByte>): Result<Unit, InvalidBufferSize>

    /**
     * Compute hash of `data` and write it to `output`.
     *
     * Length of the output hash is determined by `output`. If `output` is
     * bigger than `Self.MAX_OUTPUT_SIZE`, this method returns
     * `InvalidOutputSize`.
     */
    public fun digestVariable(input: AsRef<List<UByte>>, output: MutableList<UByte>): Result<Unit, InvalidOutputSize> {
        val hasher = when (val tryResult = this.new(output.size)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, InvalidOutputSize>(tryResult.errValue()) }
        hasher.update(input.asRef())
        return hasher.finalizeVariable(output).mapErr({ InvalidOutputSize() })
    }

    /**
     * Retrieve result into a boxed slice and consume hasher.
     *
     * `Holder<[UByte]>` is used instead of `Vec<UByte>` to save stack space, since
     * they have size of 2 and 3 words respectively.
     */
    public fun finalizeBoxed(): List<UByte> {
        val n = this.outputSize()
        val buf = Vec.fromElem(0u.toUByte(), n, PrimitiveLayouts.U8).intoBoxedSlice()
        this.finalizeVariable(buf).expect("buf length is equal to output_size")
        return buf
    }
}

/**
 * Trait for hash functions with variable-size output able to reset themselves.
 */
public interface VariableOutputReset<T : VariableOutputReset<T>> : VariableOutput<T>, Reset {
    /**
     * Write result into the output buffer and reset the hasher state.
     *
     * Returns `Err(InvalidOutputSize)` if `out` size is not equal to
     * `self.outputSize()`.
     */
    public fun finalizeVariableReset(out: MutableList<UByte>): Result<Unit, InvalidBufferSize>

    /**
     * Retrieve result into a boxed slice and reset the hasher state.
     *
     * `Holder<[UByte]>` is used instead of `Vec<UByte>` to save stack space, since
     * they have size of 2 and 3 words respectively.
     */
    public fun finalizeBoxedReset(): List<UByte> {
        val n = this.outputSize()
        val buf = Vec.fromElem(0u.toUByte(), n, PrimitiveLayouts.U8).intoBoxedSlice()
        this.finalizeVariableReset(buf).expect("buf length is equal to output_size")
        return buf
    }
}
