package io.github.kotlinmania.digest

/** Fixed-size output bytes produced by an algorithm. */
typealias Output<S> = ByteArray

/** Fixed-size key bytes accepted by a keyed algorithm. */
typealias Key<S> = ByteArray

/** Fixed-size input block bytes consumed by a block-level algorithm. */
typealias Block<S> = ByteArray

/** Returns this key as a byte slice. */
fun ByteArray.asSlice(): ByteArray = this

/** Error used in variable hash traits. */
class InvalidOutputSize : IllegalArgumentException("invalid output size")

/** Buffer length is not equal to hash output size. */
class InvalidBufferSize : IllegalArgumentException("invalid buffer length")

/** Key length is not valid for a keyed algorithm. */
class InvalidLength : IllegalArgumentException("invalid key length")
