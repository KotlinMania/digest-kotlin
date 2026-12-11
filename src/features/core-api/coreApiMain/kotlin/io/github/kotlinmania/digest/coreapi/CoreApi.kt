// port-lint: source core_api.rs
package io.github.kotlinmania.digest.coreapi

import io.github.kotlinmania.blockbuffer.BlockBuffer
import io.github.kotlinmania.blockbuffer.BufferKind
import io.github.kotlinmania.cryptocommon.Block
import io.github.kotlinmania.cryptocommon.BlockSizeUser
import io.github.kotlinmania.cryptocommon.Output
import io.github.kotlinmania.cryptocommon.OutputSizeUser
import io.github.kotlinmania.cryptocommon.typenum.IsLess
import io.github.kotlinmania.cryptocommon.typenum.Le
import io.github.kotlinmania.cryptocommon.typenum.NonZero
import io.github.kotlinmania.cryptocommon.typenum.U256
import io.github.kotlinmania.digest.InvalidOutputSize
import io.github.kotlinmania.rustlang.core.result.Result

// Low-level traits operating on blocks and wrappers around them.
//
// Usage of traits in this module in user code is discouraged. Instead use
// core algorithm wrapped by the wrapper types, which implement the
// higher-level traits.

/**
 * Buffer type used by type which implements [BufferKindUser].
 */
public typealias Buffer<S> = BlockBuffer<BlockSize, BufferKind>

/**
 * Types which consume data in blocks.
 */
public interface UpdateCore<T> : BlockSizeUser {
    /**
     * Update state using the provided data blocks.
     */
    public fun updateBlocks(blocks: List<Block<T>>)
}

/**
 * Types which use [BlockBuffer] functionality.
 */
public interface BufferKindUser<out BufferKind> : BlockSizeUser

/**
 * Core trait for hash functions with fixed output size.
 */
public interface FixedOutputCore<T : FixedOutputCore<T, BufferKind>, out BufferKind> : UpdateCore<T>, BufferKindUser<BufferKind>, OutputSizeUser {
    /**
     * Finalize state using remaining data stored in the provided block buffer,
     * write result into provided array and leave `self` in a dirty state.
     */
    public fun finalizeFixedCore(buffer: Buffer<T>, out: Output<T>)
}

/**
 * Core trait for hash functions with extendable (XOF) output size.
 */
public interface ExtendableOutputCore<T : ExtendableOutputCore<T, ReaderCore, BufferKind>, out ReaderCore, out BufferKind> : UpdateCore<T>, BufferKindUser<BufferKind> {
    /**
     * Retrieve XOF reader using remaining data stored in the block buffer
     * and leave hasher in a dirty state.
     */
    public fun finalizeXofCore(buffer: Buffer<T>): ReaderCore
}

/**
 * Core reader trait for extendable-output function (XOF) result.
 */
public interface XofReaderCore<T> : BlockSizeUser {
    /**
     * Read next XOF block.
     */
    public fun readBlock(): Block<T>
}

/**
 * Core trait for hash functions with variable output size.
 *
 * Maximum output size is equal to [OutputSizeUser.OutputSize].
 * Users are expected to truncate result returned by the
 * [finalizeVariableCore] to `outputSize` passed to the [new] method
 * during construction. Truncation side is defined by the [TruncSide]
 * associated constant.
 *
 * [finalizeVariableCore]: VariableOutputCore.finalizeVariableCore
 * [new]: VariableOutputCore.new
 * [TruncSide]: VariableOutputCore.TruncSide
 */
public interface VariableOutputCore<T : VariableOutputCore<T, BufferKind>, out BufferKind> : UpdateCore<T>, OutputSizeUser, BufferKindUser<BufferKind> {
    /**
     * Side which should be used in a truncated result.
     */
    public val TRUNC_SIDE: TruncSide

    /**
     * Initialize hasher state for given output size.
     *
     * Returns [InvalidOutputSize] if `outputSize` is not valid for
     * the algorithm, e.g. if it's bigger than the [OutputSize]
     * associated type.
     *
     * [OutputSize]: OutputSizeUser.OutputSize
     */
    public fun new(outputSize: Int): Result<T, InvalidOutputSize>

    /**
     * Finalize hasher and write full hashing result into the `out` buffer.
     *
     * The result must be truncated to `outputSize` used during hasher
     * construction. Truncation side is defined by the [TruncSide]
     * associated constant.
     *
     * [TruncSide]: VariableOutputCore.TruncSide
     */
    public fun finalizeVariableCore(buffer: Buffer<T>, out: Output<T>)
}

/**
 * Type which used for defining truncation side in the [VariableOutputCore]
 * trait.
 */
public sealed class TruncSide {
    /**
     * Truncate left side, i.e. `out[.. n]`.
     */
    public data object Left : TruncSide()

    /**
     * Truncate right side, i.e. `out[m ..]`.
     */
    public data object Right : TruncSide()

    private fun kmDiscriminant(): Int =
        when (this) {
            Left -> 0
            Right -> 1
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}
