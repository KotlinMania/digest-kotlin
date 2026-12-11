// port-lint: source core_api/xof_reader.rs
package io.github.kotlinmania.digest.coreapi.xofreader

import io.github.kotlinmania.blockbuffer.EagerBuffer
import io.github.kotlinmania.cryptocommon.AlgorithmName
import io.github.kotlinmania.cryptocommon.typenum.IsLess
import io.github.kotlinmania.cryptocommon.typenum.Le
import io.github.kotlinmania.cryptocommon.typenum.NonZero
import io.github.kotlinmania.cryptocommon.typenum.U256
import io.github.kotlinmania.digest.XofReader
import io.github.kotlinmania.digest.coreapi.XofReaderCore
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.Formatter
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Wrapper around [XofReaderCore] implementations.
 *
 * It handles data buffering and implements the mid-level traits.
 */
public open class XofReaderCoreWrapper<T> internal constructor(
    public var core: T,
    bufferCtorArg: EagerBuffer<BlockSize>,
) : XofReader where T : XofReaderCore<T> {
    public var buffer: EagerBuffer<BlockSize> = bufferCtorArg
        internal set

    public open fun clone(): XofReaderCoreWrapper<T> = XofReaderCoreWrapper(core, buffer)

    public override fun read(buffer: MutableList<UByte>) {
        val core = this.core
        val buf = this.buffer
        buf.setData(buffer, { blocks ->
            for (block in blocks) {
                block = core.readBlock()
            }
        })
    }

    public companion object {
        public operator fun <T> invoke(
            core: T,
            buffer: EagerBuffer<BlockSize>,
        ): XofReaderCoreWrapper<T> where T : XofReaderCore<T> = XofReaderCoreWrapper<T>(
            core = core,
            bufferCtorArg = buffer,
        )
    }
}

public fun <T> XofReaderCoreWrapper<T>.fmt(f: Formatter, writeAlgNameTFn: (Formatter) -> Any?): Result<Unit, Error> where T : XofReaderCore<T>, T : AlgorithmName {
    when (val tryResult = writeAlgNameTFn(f)) {
        is Result.Ok<*, *> -> tryResult.okValue()
        is Result.Err<*, *> -> return Result.Err<Unit, Error>(tryResult.errValue())
    }
    return run {
        f.writeStr(" { .. }")
        Result.Ok<Unit, Error>(Unit)
    }
}
