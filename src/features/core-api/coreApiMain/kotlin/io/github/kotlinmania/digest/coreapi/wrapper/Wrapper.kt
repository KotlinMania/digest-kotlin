// port-lint: source core_api/wrapper.rs
package io.github.kotlinmania.digest.coreapi.wrapper

import io.github.kotlinmania.blockbuffer.BlockBuffer
import io.github.kotlinmania.cryptocommon.AlgorithmName
import io.github.kotlinmania.cryptocommon.BlockSizeUser
import io.github.kotlinmania.cryptocommon.InvalidLength
import io.github.kotlinmania.cryptocommon.Key
import io.github.kotlinmania.cryptocommon.KeyInit
import io.github.kotlinmania.cryptocommon.KeySizeUser
import io.github.kotlinmania.cryptocommon.Output
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.cryptocommon.typenum.IsLess
import io.github.kotlinmania.cryptocommon.typenum.Le
import io.github.kotlinmania.cryptocommon.typenum.NonZero
import io.github.kotlinmania.cryptocommon.typenum.U256
import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.digest.coreapi.Buffer
import io.github.kotlinmania.digest.coreapi.BufferKindUser
import io.github.kotlinmania.digest.coreapi.ExtendableOutputCore
import io.github.kotlinmania.digest.coreapi.FixedOutputCore
import io.github.kotlinmania.digest.coreapi.UpdateCore
import io.github.kotlinmania.digest.coreapi.XofReaderCore
import io.github.kotlinmania.digest.coreapi.xofreader.XofReaderCoreWrapper
import io.github.kotlinmania.digest.digest.HashMarker
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.Formatter
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Reader<T> = XofReaderCoreWrapper<T.ReaderCore>

/**
 * Wrapper around [BufferKindUser].
 *
 * It handles data buffering and implements the slice-based traits.
 */
public open class CoreWrapper<T, BufferKind> internal constructor(
    public var core: T,
    bufferCtorArg: BlockBuffer<BlockSize, BufferKind>,
) : Sealed,
    CoreProxy<T> where T : BufferKindUser<BufferKind> {
    public var buffer: BlockBuffer<BlockSize, BufferKind> = bufferCtorArg
        internal set

    public open fun clone(): CoreWrapper<T, BufferKind> = CoreWrapper(core, buffer)

    /**
     * Decompose wrapper into inner parts.
     */
    public open fun decompose(): Pair<T, Buffer<T>> {
        val core = this.core
        val buffer = this.buffer
        return Pair(core, buffer)
    }

    public companion object {
        public operator fun <T, BufferKind> invoke(
            core: T,
            buffer: BlockBuffer<BlockSize, BufferKind>,
        ): CoreWrapper<T, BufferKind> where T : BufferKindUser<BufferKind> = CoreWrapper<T, BufferKind>(
            core = core,
            bufferCtorArg = buffer,
        )

        /**
         * Create new wrapper from `core`.
         */
        public fun <BufferKind, T> fromCore(core: T): CoreWrapper<T, BufferKind> where T : BufferKindUser<BufferKind> {
            val buffer: CoreWrapper<T, BufferKind> = CoreWrapper.default()
            return CoreWrapper(core = core, buffer = buffer)
        }
    }
}

public class CoreWrapperHashMarkerAdapter<T, BufferKind>(
    public val value: CoreWrapper<T, BufferKind>,
) : HashMarker where T : BufferKindUser<BufferKind>, T : HashMarker

public fun <T, BufferKind> CoreWrapper<T, BufferKind>.asHashMarker(): HashMarker where T : BufferKindUser<BufferKind>, T : HashMarker = CoreWrapperHashMarkerAdapter<T, BufferKind>(this)

// this blanket impl is needed for HMAC

public fun <BufferKind, T> keyInitNewCoreWrapperT(key: Key<CoreWrapper<T, BufferKind>>, newTFn: (Key<CoreWrapper<T, BufferKind>>) -> Any?): CoreWrapper<T, BufferKind> where T : BufferKindUser<BufferKind>, T : KeyInit = CoreWrapper(core = newTFn(key), buffer = Default.default())

public fun <BufferKind, T> keyInitNewFromSliceCoreWrapperT(key: List<UByte>, newFromSliceTFn: (List<UByte>) -> Any?): Result<CoreWrapper<T, BufferKind>, InvalidLength> where T : BufferKindUser<BufferKind>, T : KeyInit {
    return Result.Ok<CoreWrapper<T, BufferKind>, InvalidLength>(CoreWrapper(core = when (val tryResult = newFromSliceTFn(key)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CoreWrapper<T, BufferKind>, InvalidLength>(tryResult.errValue()) }, buffer = Default.default()))
}

public fun <BufferKind, T> CoreWrapper<T, BufferKind>.fmt(f: Formatter, writeAlgNameTFn: (Formatter) -> Any?): Result<Unit, Error> where T : BufferKindUser<BufferKind>, T : AlgorithmName {
    when (val tryResult = writeAlgNameTFn(f)) {
        is Result.Ok<*, *> -> tryResult.okValue()
        is Result.Err<*, *> -> return Result.Err<Unit, Error>(tryResult.errValue())
    }
    return run {
        f.writeStr(" { .. }")
        Result.Ok<Unit, Error>(Unit)
    }
}

public fun <BufferKind, T> CoreWrapper<T, BufferKind>.reset() where T : BufferKindUser<BufferKind>, T : Reset {
    this.core.reset()
    this.buffer.reset()
}

public fun <BufferKind, T> CoreWrapper<T, BufferKind>.update(input: List<UByte>) where T : BufferKindUser<BufferKind>, T : UpdateCore<T> {
    val core = this.core
    val buffer = this.buffer
    buffer.digestBlocks(input, { blocks -> core.updateBlocks(blocks) })
}

internal class CoreWrapperUpdateAdapter<T, BufferKind>(
    private val value: CoreWrapper<T, BufferKind>,
) : Update<CoreWrapperUpdateAdapter<T, BufferKind>> where T : BufferKindUser<BufferKind>, T : UpdateCore<T> {
    public override fun update(input: List<UByte>) = this.value.update(input)
}

internal fun <T, BufferKind> CoreWrapper<T, BufferKind>.asUpdate(): CoreWrapperUpdateAdapter<T, BufferKind> where T : BufferKindUser<BufferKind>, T : UpdateCore<T> = CoreWrapperUpdateAdapter<T, BufferKind>(this)

public fun <BufferKind, T> CoreWrapper<T, BufferKind>.finalizeInto(out: Output<CoreWrapper<T, BufferKind>>) where T : FixedOutputCore<T, BufferKind> {
    val selfMut = this.clone()
    val core = selfMut.core
    val buffer = selfMut.buffer
    core.finalizeFixedCore(buffer, out)
}

public fun <BufferKind, T> CoreWrapper<T, BufferKind>.finalizeIntoReset(out: Output<CoreWrapper<T, BufferKind>>) where T : FixedOutputCore<T, BufferKind>, T : Reset {
    val core = this.core
    val buffer = this.buffer
    core.finalizeFixedCore(buffer, out)
    core.reset()
    buffer.reset()
}

public fun <ReaderCore, BufferKind, T> CoreWrapper<T, BufferKind>.finalizeXof(): XofReaderCoreWrapper<ReaderCore> where T : ExtendableOutputCore<T, ReaderCore, BufferKind>, ReaderCore : XofReaderCore<ReaderCore> {
    var (core, buffer) = this.decompose()
    val core1 = core.finalizeXofCore(buffer)
    val buffer1: XofReaderCoreWrapper<ReaderCore> = XofReaderCoreWrapper.default()
    return CoreWrapper.Reader(core = core1, buffer = buffer1)
}

public fun <ReaderCore, BufferKind, T> CoreWrapper<T, BufferKind>.finalizeXofReset(): XofReaderCoreWrapper<ReaderCore> where T : ExtendableOutputCore<T, ReaderCore, BufferKind>, T : Reset, ReaderCore : XofReaderCore<ReaderCore> {
    val core = this.core
    val buffer = this.buffer
    val readerCore = core.finalizeXofCore(buffer)
    core.reset()
    buffer.reset()
    val buffer1: XofReaderCoreWrapper<ReaderCore> = XofReaderCoreWrapper.default()
    return CoreWrapper.Reader(core = readerCore, buffer = buffer1)
}

// Note: replace with an inherent associated type on stabilization:
// https://github.com/rust-lang/rust/issues/8995

/**
 * A proxy trait to a core type implemented by [CoreWrapper]
 */
public interface CoreProxy<out Core>
