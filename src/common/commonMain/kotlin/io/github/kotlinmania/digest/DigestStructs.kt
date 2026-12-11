package io.github.kotlinmania.digest

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.fmt.Formatter
import io.github.kotlinmania.rustlang.core.mem.ReprKind
import io.github.kotlinmania.rustlang.core.mem.StructLayout
import io.github.kotlinmania.rustlang.core.mem.StructTypeLayout
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * The error type used in variable hash traits.
 */
public open class InvalidOutputSize : Error {
    public open fun clone(): InvalidOutputSize = InvalidOutputSize()

    public open fun fmt(f: Formatter): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> =
        run {
            f.writeStr("invalid output size")
            Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit)
        }

    public companion object {
        public val TYPE_LAYOUT: StructTypeLayout<InvalidOutputSize> =
            StructTypeLayout(
                StructLayout.compute(
                    name = "InvalidOutputSize",
                    fields = emptyList(),
                    repr = ReprKind.RUST,
                ),
                { addr ->
                    InvalidOutputSize()
                },
                { addr, value ->
                },
            )

        public fun typeLayout(): StructTypeLayout<InvalidOutputSize> = TYPE_LAYOUT

        public fun default(): InvalidOutputSize = InvalidOutputSize()
    }
}

/**
 * Buffer length is not equal to hash output size.
 */
public open class InvalidBufferSize : Error {
    public open fun clone(): InvalidBufferSize = InvalidBufferSize()

    override fun equals(other: Any?): Boolean = other is InvalidBufferSize

    override fun hashCode(): Int = 0

    public open fun fmt(f: Formatter): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> =
        run {
            f.writeStr("invalid buffer length")
            Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit)
        }

    public companion object {
        public val TYPE_LAYOUT: StructTypeLayout<InvalidBufferSize> =
            StructTypeLayout(
                StructLayout.compute(
                    name = "InvalidBufferSize",
                    fields = emptyList(),
                    repr = ReprKind.RUST,
                ),
                { addr ->
                    InvalidBufferSize()
                },
                { addr, value ->
                },
            )

        public fun typeLayout(): StructTypeLayout<InvalidBufferSize> = TYPE_LAYOUT

        public fun default(): InvalidBufferSize = InvalidBufferSize()
    }
}
