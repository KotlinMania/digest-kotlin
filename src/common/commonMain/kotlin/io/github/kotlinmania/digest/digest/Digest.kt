// port-lint: source digest.rs
package io.github.kotlinmania.digest.digest

import io.github.kotlinmania.cryptocommon.Output
import io.github.kotlinmania.cryptocommon.OutputSizeUser
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.cryptocommon.typenum.Unsigned
import io.github.kotlinmania.digest.FixedOutput
import io.github.kotlinmania.digest.FixedOutputReset
import io.github.kotlinmania.digest.InvalidBufferSize
import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.digest.finalizeInto
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Marker trait for cryptographic hash functions.
 */
public interface HashMarker

/**
 * Convenience wrapper trait covering functionality of cryptographic hash
 * functions with fixed output size.
 *
 * This trait wraps [Update], [FixedOutput], [Default], and
 * [HashMarker] traits and provides additional convenience methods.
 */
public interface Digest<T> : OutputSizeUser {
    /**
     * Create new hasher instance.
     */
    public fun new(): T

    /**
     * Create new hasher instance which has processed the provided data.
     */
    public fun newWithPrefix(data: AsRef<List<UByte>>): T

    /**
     * Process data, updating the internal state.
     */
    public fun update(data: AsRef<List<UByte>>)

    /**
     * Process input data in a chained manner.
     */
    public fun chainUpdate(data: AsRef<List<UByte>>): T

    /**
     * Retrieve result and consume hasher instance.
     */
    public fun finalize(): Output<T>

    /**
     * Write result into provided array and consume the hasher instance.
     */
    public fun finalizeInto(out: Output<T>)

    /**
     * Retrieve result and reset hasher instance.
     */
    public fun finalizeReset(): Output<T>

    /**
     * Write result into provided array and reset the hasher instance.
     */
    public fun finalizeIntoReset(out: Output<T>)

    /**
     * Reset hasher instance to its initial state.
     */
    public fun reset()

    /**
     * Get output size of the hasher
     */
    public fun outputSize(): Int

    /**
     * Compute hash of `data`.
     */
    public fun digest(data: AsRef<List<UByte>>): Output<T>
}

public fun <D> digestNewD(defaultDFn: () -> D): D where D : FixedOutput<D>, D : Update<*>, D : HashMarker = defaultDFn()

public fun <D> digestNewWithPrefixD(data: AsRef<List<UByte>>, defaultDFn: () -> D): D where D : FixedOutput<D>, D : Update<*>, D : HashMarker {
    val h = defaultDFn()
    h.update(data.asRef())
    return h
}

public fun <D> D.update(data: AsRef<List<UByte>>) where D : FixedOutput<D>, D : Update<*>, D : HashMarker {
    this.update(data.asRef())
}

public fun <D> D.chainUpdate(data: AsRef<List<UByte>>): D where D : FixedOutput<D>, D : Update<*>, D : HashMarker {
    this.update(data.asRef())
    return this
}

public fun <D> D.finalize(): Output<D> where D : FixedOutput<D>, D : Update<*>, D : HashMarker = this.finalizeFixed()

public fun <D> D.finalizeInto(out: Output<D>) where D : FixedOutput<D>, D : Update<*>, D : HashMarker {
    this.finalizeInto(out)
}

public fun <D> D.finalizeReset(): Output<D> where D : FixedOutput<D>, D : Update<*>, D : HashMarker, D : FixedOutputReset<D> = this.finalizeFixedReset()

public fun <D> D.finalizeIntoReset(out: Output<D>) where D : FixedOutput<D>, D : Update<*>, D : HashMarker, D : FixedOutputReset<D> {
    this.finalizeIntoReset(out)
}

public fun <D> D.reset() where D : FixedOutput<D>, D : Update<*>, D : HashMarker, D : Reset {
    this.reset()
}

public fun <D> digestOutputSizeD(): Int where D : FixedOutput<D>, D : Update<*>, D : HashMarker = D.OutputSize.toUsize()

public fun <D> digestD(data: AsRef<List<UByte>>, defaultDFn: () -> D): Output<D> where D : FixedOutput<D>, D : Update<*>, D : HashMarker {
    val hasher = defaultDFn()
    hasher.update(data.asRef())
    return hasher.finalize()
}

/**
 * Modification of the [Digest] trait suitable for trait objects.
 */
public interface DynDigest {
    /**
     * Digest input data.
     *
     * This method can be called repeatedly for use with streaming messages.
     */
    public fun update(data: List<UByte>)

    /**
     * Retrieve result and reset hasher instance
     */
    public fun finalizeReset(): List<UByte> {
        val result = Vec.fromElem(0, this.outputSize())
        this.finalizeIntoReset(result.asMutSlice()).unwrap()
        return result.intoBoxedSlice()
    }

    /**
     * Retrieve result and consume boxed hasher instance
     */
    public fun finalize(): List<UByte> {
        val result = Vec.fromElem(0, this.outputSize())
        this.finalizeIntoReset(result.asMutSlice()).unwrap()
        return result.intoBoxedSlice()
    }

    /**
     * Write result into provided array and consume the hasher instance.
     *
     * Returns error if buffer length is not equal to `outputSize`.
     */
    public fun finalizeInto(buf: MutableList<UByte>): Result<Unit, InvalidBufferSize>

    /**
     * Write result into provided array and reset the hasher instance.
     *
     * Returns error if buffer length is not equal to `outputSize`.
     */
    public fun finalizeIntoReset(out: MutableList<UByte>): Result<Unit, InvalidBufferSize>

    /**
     * Reset hasher instance to its initial state.
     */
    public fun reset()

    /**
     * Get output size of the hasher
     */
    public fun outputSize(): Int

    /**
     * Clone hasher state into a boxed trait object
     */
    public fun boxClone(): DynDigest
}

public fun <D> D.update(data: List<UByte>) where D : Update<*>, D : FixedOutputReset<D>, D : Reset {
    this.update(data)
}

public fun <D> D.finalizeInto(buf: MutableList<UByte>): Result<Unit, InvalidBufferSize> where D : Update<*>, D : FixedOutputReset<D>, D : Reset =
    if (buf.size == this.outputSize()) {
        this.finalizeInto(Output.fromMutSlice(buf))
        Result.Ok<Unit, InvalidBufferSize>(Unit)
    } else {
        Result.Err<Unit, InvalidBufferSize>(InvalidBufferSize())
    }

public fun <D> D.finalizeIntoReset(buf: MutableList<UByte>): Result<Unit, InvalidBufferSize> where D : Update<*>, D : FixedOutputReset<D>, D : Reset =
    if (buf.size == this.outputSize()) {
        this.finalizeIntoReset(Output.fromMutSlice(buf))
        Result.Ok<Unit, InvalidBufferSize>(Unit)
    } else {
        Result.Err<Unit, InvalidBufferSize>(InvalidBufferSize())
    }

public fun <D> D.outputSize(toUsizeDFn: () -> Int): Int where D : Update<*>, D : FixedOutputReset<D>, D : Reset = toUsizeDFn()

public fun <D> D.boxClone(): DynDigest where D : Update<*>, D : FixedOutputReset<D>, D : Reset = this.clone()

public fun DynDigest.clone(): DynDigest = this.boxClone()
