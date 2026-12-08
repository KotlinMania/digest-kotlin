package io.github.kotlinmania.digest

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * The error type used in variable hash traits.
 */
public open class InvalidOutputSize : Error {
    public open fun clone(): InvalidOutputSize = InvalidOutputSize()

    public open fun fmt(f: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append("invalid output size"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public companion object {
        public fun default(): InvalidOutputSize = InvalidOutputSize()
    }
}

/**
 * Buffer length is not equal to hash output size.
 */
public open class InvalidBufferSize : Error {
    public open fun clone(): InvalidBufferSize = InvalidBufferSize()

    public open fun fmt(f: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { f.append("invalid buffer length"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public companion object {
        public fun default(): InvalidBufferSize = InvalidBufferSize()
    }
}
