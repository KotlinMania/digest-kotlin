// port-lint: source core_api/rt_variable.rs
package io.github.kotlinmania.digest.coreapi.rtvariable

import io.github.kotlinmania.blockbuffer.BlockBuffer
import io.github.kotlinmania.cryptocommon.AlgorithmName
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.cryptocommon.typenum.IsLess
import io.github.kotlinmania.cryptocommon.typenum.Le
import io.github.kotlinmania.cryptocommon.typenum.NonZero
import io.github.kotlinmania.cryptocommon.typenum.U256
import io.github.kotlinmania.cryptocommon.typenum.Unsigned
import io.github.kotlinmania.digest.InvalidBufferSize
import io.github.kotlinmania.digest.InvalidOutputSize
import io.github.kotlinmania.digest.Update
import io.github.kotlinmania.digest.VariableOutput
import io.github.kotlinmania.digest.coreapi.TruncSide
import io.github.kotlinmania.digest.coreapi.UpdateCore
import io.github.kotlinmania.digest.coreapi.VariableOutputCore
import io.github.kotlinmania.digest.digest.HashMarker
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.Formatter
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * Wrapper around [VariableOutputCore] which selects output size
 * at run time.
 */
public open class RtVariableCoreWrapper<T, BufferKind> internal constructor(
    public var core: T,
    bufferCtorArg: BlockBuffer<BlockSize, BufferKind>,
    internal var outputSize: Int,
) : Update<RtVariableCoreWrapper<T, BufferKind>>,
    VariableOutput<RtVariableCoreWrapper<T, BufferKind>> where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T> {
    public var buffer: BlockBuffer<BlockSize, BufferKind> = bufferCtorArg
        internal set

    public open fun clone(): RtVariableCoreWrapper<T, BufferKind> = RtVariableCoreWrapper(core, buffer, outputSize)

    public open fun finalizeDirty(out: MutableList<UByte>): Result<Unit, InvalidBufferSize> {
        val core = this.core
        val buffer = this.buffer
        val outputSize = this.outputSize
        if (out.size != outputSize || out.size > RtVariableCoreWrapper.MAX_OUTPUT_SIZE) {
            return Result.Err<Unit, InvalidBufferSize>(InvalidBufferSize())
        }
        val fullRes = Result.default()
        core.finalizeVariableCore(buffer, fullRes)
        val n = out.size
        val m = fullRes.len() - n
        when (core.TRUNC_SIDE) {
            TruncSide.Left -> run { val dstTmp0 = out; val srcTmp0 = fullRes[0 until n]; for (idxTmp0 in srcTmp0.indices) dstTmp0[idxTmp0] = srcTmp0[idxTmp0] }
            TruncSide.Right -> run { val dstTmp1 = out; val srcTmp1 = fullRes[m until fullRes.size]; for (idxTmp1 in srcTmp1.indices) dstTmp1[idxTmp1] = srcTmp1[idxTmp1] }
        }
        return Result.Ok<Unit, InvalidBufferSize>(Unit)
    }

    public override fun update(data: List<UByte>) {
        val core = this.core
        val buffer = this.buffer
        buffer.digestBlocks(data, { blocks -> core.updateBlocks(blocks) })
    }

    public override val MAX_OUTPUT_SIZE: Int
        get() = Companion.MAX_OUTPUT_SIZE

    public override fun new(outputSize: Int): Result<RtVariableCoreWrapper<T, BufferKind>, InvalidOutputSize> = Companion.new<BufferKind, T>(outputSize)

    public override fun outputSize(): Int = this.outputSize

    public override fun finalizeVariable(out: MutableList<UByte>): Result<Unit, InvalidBufferSize> = this.finalizeDirty(out)

    public companion object {
        public operator fun <T, BufferKind> invoke(
            core: T,
            buffer: BlockBuffer<BlockSize, BufferKind>,
            outputSize: Int,
        ): RtVariableCoreWrapper<T, BufferKind> where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T> = RtVariableCoreWrapper<T, BufferKind>(
            core = core,
            bufferCtorArg = buffer,
            outputSize = outputSize,
        )

        public val MAX_OUTPUT_SIZE: Int = T.OutputSize.USIZE

        public fun <BufferKind, T> new(outputSize: Int, newTFn: (Int) -> Result<T, InvalidOutputSize>): Result<RtVariableCoreWrapper<T, BufferKind>, InvalidOutputSize> where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T> {
            val buffer = Result.default()
            return newTFn(outputSize).map({ core -> RtVariableCoreWrapper(core = core, buffer = buffer, outputSize = outputSize) })
        }
    }
}

public class RtVariableCoreWrapperHashMarkerAdapter<T, BufferKind>(
    public val value: RtVariableCoreWrapper<T, BufferKind>,
) : HashMarker where T : VariableOutputCore<T, BufferKind>, T : HashMarker

public fun <T, BufferKind> RtVariableCoreWrapper<T, BufferKind>.asHashMarker(): HashMarker where T : VariableOutputCore<T, BufferKind>, T : HashMarker = RtVariableCoreWrapperHashMarkerAdapter<T, BufferKind>(this)

public fun <BufferKind, T> RtVariableCoreWrapper<T, BufferKind>.reset() where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T>, T : Reset {
    this.buffer.reset()
    this.core.reset()
}

public fun <BufferKind, T> RtVariableCoreWrapper<T, BufferKind>.finalizeVariableReset(out: MutableList<UByte>): Result<Unit, InvalidBufferSize> where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T>, T : Reset {
    when (val tryResult = this.finalizeDirty(out)) {
        is Result.Ok<*, *> -> tryResult.okValue()
        is Result.Err<*, *> -> return Result.Err<Unit, InvalidBufferSize>(tryResult.errValue())
    }
    this.core.reset()
    this.buffer.reset()
    return Result.Ok<Unit, InvalidBufferSize>(Unit)
}

public fun <BufferKind, T> RtVariableCoreWrapper<T, BufferKind>.fmt(f: Formatter, writeAlgNameTFn: (Formatter) -> Any?): Result<Unit, Error> where T : VariableOutputCore<T, BufferKind>, T : UpdateCore<T>, T : AlgorithmName {
    when (val tryResult = writeAlgNameTFn(f)) {
        is Result.Ok<*, *> -> tryResult.okValue()
        is Result.Err<*, *> -> return Result.Err<Unit, Error>(tryResult.errValue())
    }
    return run {
        f.writeStr(" { .. }")
        Result.Ok<Unit, Error>(Unit)
    }
}
