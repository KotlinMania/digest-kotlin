import Testing
import DigestKotlin
import KotlinStdlib

private typealias CoreApi = ExportedKotlinPackages.io.github.kotlinmania.digest.coreapi
private typealias DigestFmt = ExportedKotlinPackages.io.github.kotlinmania.digest.fmt
private typealias KtByteArray = ExportedKotlinPackages.kotlin.ByteArray

@Suite("Digest Swift Export Tests")
struct DigestExportTests {
    @Test("BufferKind sealed class and TruncSide enum bridge cleanly")
    func bufferKindAndTruncSideWork() {
        let eager: CoreApi.BufferKind = CoreApi.Eager.shared
        let lazy: CoreApi.BufferKind = CoreApi.Lazy.shared
        #expect(eager !== lazy)
        #expect(CoreApi.TruncSide.Left != CoreApi.TruncSide.Right)
        #expect(CoreApi.TruncSide.Left.description == "Left")
        #expect(CoreApi.TruncSide.Right.description == "Right")
    }

    @Test("Buffer emits blocks, pads big/little-endian lengths, and resets cleanly")
    func bufferTracksBytesPadsAndResets() {
        let buffer = CoreApi.Buffer(blockSize: 64)
        #expect(buffer.size == 0)
        #expect(buffer.getPos() == 0)

        var emittedCount = 0
        let input = KtByteArray(size: 67) { i in Int8(truncatingIfNeeded: i) }
        buffer.digestBlocks(data: input) { blocks in
            emittedCount += blocks.count
        }
        #expect(emittedCount == 1)
        #expect(buffer.size == 3)
        #expect(buffer.remainingBytes().size == 3)

        var paddedLeCount = 0
        var lastLeByte: Int8 = 0
        buffer.len64PaddingLe(dataLen: 24) { block in
            paddedLeCount += 1
            lastLeByte = block[56]
        }
        #expect(paddedLeCount == 1)
        #expect(lastLeByte == 24)
        #expect(buffer.size == 0)
        #expect(buffer.getPos() == 0)

        let shortInput = KtByteArray(size: 3) { i in Int8(i + 1) }
        buffer.digestBlocks(data: shortInput) { _ in }
        var paddedBeLastByte: Int8 = 0
        buffer.len64PaddingBe(dataLen: 24) { block in
            paddedBeLastByte = block[63]
        }
        #expect(paddedBeLastByte == 24)
        #expect(buffer.getPos() == 0)
    }

    @Test("Formatter and CtOutput operate cleanly through Swift Export")
    func formatterAndCtOutputWork() {
        let formatter = DigestFmt.Formatter()
        _ = formatter.writeString(value: "Sha256")
        #expect(formatter.toString() == "Sha256")

        let aBytes = KtByteArray(size: 3) { i in Int8(i + 1) }
        let bBytes = KtByteArray(size: 3) { i in Int8(i + 1) }
        let cBytes = KtByteArray(size: 3) { i in Int8(i + 2) }
        let a = CtOutput.Companion.shared.new(bytes: aBytes)
        let b = CtOutput.Companion.shared.from(bytes: bBytes)
        let c = CtOutput(bytes: cBytes)
        #expect(a == b)
        #expect(a != c)
        #expect(a.intoBytes().size == 3)
        #expect(a.intoBytes()[0] == 1)
    }
}
