package io.github.kotlinmania.digest

/** Types which consume data with byte granularity. */
interface Update {
    /** Update state using the provided data. */
    fun update(data: ByteArray)

    /** Digest input data in a chained manner. */
    fun chain(data: ByteArray): Update {
        update(data)
        return this
    }
}

/** Types which can reset themselves to their initial state. */
interface Reset {
    /** Reset the value to its initial state. */
    fun reset()
}

/** Types with a fixed output size. */
interface OutputSizeUser {
    /** Output size in bytes. */
    val outputSize: Int
}

/** Types with a fixed input block size. */
interface BlockSizeUser {
    /** Block size in bytes. */
    val blockSize: Int
}

/** Types with a fixed key size. */
interface KeySizeUser {
    /** Key size in bytes. */
    val keySize: Int
}

/** Types initialized from a key. */
interface KeyInit<S> {
    /** Create a value from a fixed-size key. */
    fun new(key: Key<S>): S

    /** Create a value from a variable-size key. */
    fun newFromSlice(key: ByteArray): Result<S>
}
