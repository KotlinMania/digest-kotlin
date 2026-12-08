// port-lint: source core_api/ct_variable.rs
package io.github.kotlinmania.digest.coreapi.ctvariable

import io.github.kotlinmania.cryptocommon.AlgorithmName
import io.github.kotlinmania.cryptocommon.Block
import io.github.kotlinmania.cryptocommon.BlockSizeUser
import io.github.kotlinmania.cryptocommon.OutputSizeUser
import io.github.kotlinmania.cryptocommon.Reset
import io.github.kotlinmania.cryptocommon.genericarray.ArrayLength
import io.github.kotlinmania.cryptocommon.genericarray.GenericArray
import io.github.kotlinmania.cryptocommon.typenum.IsLess
import io.github.kotlinmania.cryptocommon.typenum.IsLessOrEqual
import io.github.kotlinmania.cryptocommon.typenum.Le
import io.github.kotlinmania.cryptocommon.typenum.LeEq
import io.github.kotlinmania.cryptocommon.typenum.NonZero
import io.github.kotlinmania.cryptocommon.typenum.U256
import io.github.kotlinmania.digest.InvalidOutputSize
import io.github.kotlinmania.digest.coreapi.Buffer
import io.github.kotlinmania.digest.coreapi.BufferKindUser
import io.github.kotlinmania.digest.coreapi.FixedOutputCore
import io.github.kotlinmania.digest.coreapi.TruncSide
import io.github.kotlinmania.digest.coreapi.UpdateCore
import io.github.kotlinmania.digest.coreapi.VariableOutputCore
import io.github.kotlinmania.digest.digest.HashMarker
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.copyFromSlice
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * Dummy type used with [CtVariableCoreWrapper] in cases when
 * resulting hash does not have a known OID.
 */
public open class NoOid {
    public open fun clone(): NoOid = NoOid()

    public companion object
}

/**
 * Wrapper around [VariableOutputCore] which selects output size
 * at compile time.
 */
public open class CtVariableCoreWrapper<T, OutSize, O, BufferKind> internal constructor(
    public var inner: T,
    outCtorArg: PhantomData<Pair<OutSize, O>>,
) : BlockSizeUser, UpdateCore<CtVariableCoreWrapper<T, OutSize, O, BufferKind>>, OutputSizeUser, BufferKindUser<BufferKind>, FixedOutputCore<CtVariableCoreWrapper<T, OutSize, O, BufferKind>, BufferKind>, Reset where T : VariableOutputCore<T, BufferKind>, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize> {
    public var out: PhantomData<Pair<OutSize, O>> = outCtorArg
        internal set

    public open fun clone(): CtVariableCoreWrapper<T, OutSize, O, BufferKind> = CtVariableCoreWrapper(inner, out)

    public override fun updateBlocks(blocks: List<Block<CtVariableCoreWrapper<T, OutSize, O, BufferKind>>>) {
        this.inner.updateBlocks(blocks)
    }

    public override fun finalizeFixedCore(buffer: Buffer<CtVariableCoreWrapper<T, OutSize, O, BufferKind>>, out: GenericArray<UByte, OutSize>) {
        val fullRes = Unit
        this.inner.finalizeVariableCore(buffer, fullRes)
        val n = out.len()
        val m = fullRes.len() - n
        when (fullRes.TRUNC_SIDE) {
            TruncSide.Left -> out.copyFromSlice(fullRes[0 until n])
            TruncSide.Right -> out.copyFromSlice(fullRes[m until fullRes.size])
        }
    }

    public open fun reset() {
        var selfMut = this
        selfMut = CtVariableCoreWrapper.default()
    }

    public companion object {
        public operator fun <T, OutSize, O, BufferKind> invoke(
            inner: T,
            out: PhantomData<Pair<OutSize, O>>,
        ): CtVariableCoreWrapper<T, OutSize, O, BufferKind> where T : VariableOutputCore<T, BufferKind>, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize> = CtVariableCoreWrapper<T, OutSize, O, BufferKind>(
            inner = inner,
            outCtorArg = out,
        )

        public fun <BufferKind, T, OutSize, O> default(newTFn: (Int) -> Result<T, InvalidOutputSize>): CtVariableCoreWrapper<T, OutSize, O, BufferKind> where T : VariableOutputCore<T, BufferKind>, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize> = CtVariableCoreWrapper<T, OutSize, O>(inner = newTFn(OutSize.USIZE).unwrap(), out = PhantomData())
    }
}

public class CtVariableCoreWrapperHashMarkerAdapter<T, OutSize, O, BufferKind>(
    public val value: CtVariableCoreWrapper<T, OutSize, O, BufferKind>,
) : HashMarker where T : VariableOutputCore<T, BufferKind>, T : HashMarker, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize>

public fun <T, OutSize, O, BufferKind> CtVariableCoreWrapper<T, OutSize, O, BufferKind>.asHashMarker(): HashMarker where T : VariableOutputCore<T, BufferKind>, T : HashMarker, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize> = CtVariableCoreWrapperHashMarkerAdapter<T, OutSize, O, BufferKind>(this)

public fun <BufferKind, T, OutSize, O> algorithmNameWriteAlgNameCtVariableCoreWrapperTOutSizeO(f: StringBuilder, writeAlgNameTFn: (StringBuilder) -> Any?): Result<Unit, Error> where T : VariableOutputCore<T, BufferKind>, T : AlgorithmName, OutSize : ArrayLength<UByte>, OutSize : IsLessOrEqual<OutputSize> {
    when (val tryResult = writeAlgNameTFn(f)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
    f.append("_")
    return run { f.append("${OutSize.USIZE}"); Result.Ok<Unit, Error>(Unit) }
}

private const val IMPL_OID_CARRIER_TEMPLATE: String = "public class \$name; class AssociatedOid forLoop \$name { const Oid: ObjectIdentifier = ObjectIdentifier.newUnwrap(\$oid); }"

/**
 * Implement dummy type with hidden docs which is used to "carry" hasher
 * OID for [CtVariableCoreWrapper].
 */

public fun implOidCarrier(name: String = "", oid: String = ""): String =
    arrayOf("\$name" to name, "\$oid" to oid).fold(IMPL_OID_CARRIER_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
