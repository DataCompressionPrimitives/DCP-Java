# Developing DCP-Java

This document describes the architecture, repository layout, build and test
workflow, examples, public dataset fixtures, CI/CD and release process.

## Architecture

DCP-Java is a small Java 8 library built around three ideas:

1. **Everything is a bit stream.** Primitives implement
   `BitStreamSerializable<T>` and codecs implement `BitStreamCodec<H>`; neither
   requires the caller to materialize a `byte[]` for the whole payload.
2. **One streaming contract for codecs.** `encodeTo` receives both the output
   stream and the input stream; `decodeFrom` receives both input and output
   streams. The hint carries only the framing information a codec needs.
3. **Readable implementations over micro-optimized blobs.** Shared helpers keep
   bit conventions and validation consistent: `BitUtil` owns single-field
   fixed-width bit I/O, `BitStreamCodecSupport` owns codec-facing primitive,
   byte, double, framed and multi-value fixed-width packing helpers,
   `ArithmeticCodingEngine`/`AdaptiveFrequencyModel` own entropy coding models,
   and `PrefixCodecSupport`/`CanonicalHuffman` own prefix-code construction.

### Layer map

```text
org.dcp.io
  BitInputStream / BitOutputStream       bit and byte access, flush, metrics
  impl/ByteArrayBit*Stream               in-memory streams
  impl/ChannelBit*Stream                 buffered NIO channel streams

org.dcp.entities
  primitives/                            variable-length and fixed-width integers
  array/ object/                         structured serializers
  bit/                                   Bit, BitBuffer, BitStreamCodec<H>, BitStreamCodecSupport,
                                         BufferingBitStreamCodec, ProgressiveHint, SeekableChunkCodec
  codes/                                 byte-stream compression codecs, columnar encoders
                                         (FrameOfReference, ByteStreamSplit, AlpCodec),
                                         tANS and RFC 9842 shared-dictionary transport
  transform/                             BitStreamTransform<H>, ChainedBitStreamCodec<H>,
                                         TransformGraphCodec<H>
  graphics/                              Morton3D, smallest-three quaternions, octahedral normals
                                         and their BitStreamTransform stages
  video/                                 temporal latent conditioning, refresh blending, film grain
  audio/                                 normalized factorized and semantic audio RVQ helpers
  radio/                                 FT8 CRC framing, APRS Base-91 and fountain primitives
  integrity/                             configurable Crc and Sha256 helpers
  entropy/                               shared arithmetic engine and adaptive frequency models
  symbol/                                Symbol, SymbolMultiton, SymbolSequenceCodec,
                                         Trie<T>, StringTrie, Morse/Varicode/Smaz/VariableName codecs
  lossy/                                 quantization, group-wise tensor quantization,
                                         orthogonal max-error float blocks and dimensionality/reduction samplers
  signal/                                FFT, DCT, DWT (Haar/5-3/9-7 lifting), MDCT, Hadamard math
  specialized/                           motion prediction, predictive filters, time-series/deltas, rolling hash/CDC, perceptual weights, color/sample helpers
  succinct/                              rank/select bit vectors, wavelet trees and compressed queries

examples/src/main                      runnable use-case examples
examples/src/test                      example tests and public fixtures
src/main                              library implementation
src/test                              library tests
util/                                 BitUtil (single-field raw bit fields), ZigZagUtil
```

### Placement and simplicity rules

- All classes that encode or decode a sequence to/from a `BitOutputStream` /
  `BitInputStream` belong in `codes/`. The former `columnar/` package was
  consolidated into `codes/`. Architecture-mandated composable/container
  abstractions are the explicit exceptions: `BitStreamTransform` and
  `ChainedBitStreamCodec` live in `transform/`, while `ProgressiveHint`,
  `SeekableChunkCodec` and `BufferingBitStreamCodec` live in `bit/`; shared
  CRC/SHA-256 helpers live in `integrity/`.
- `BitUtil` contains only primitive fixed-width bit/byte operations on a single
  field. No arrays, no length prefixes, no block headers.
- Framed writing (length prefixes, block headers, multi-value loops that carry
  framing) lives only in `BitStreamCodecSupport` or in the codec classes that
  call it. `BitStreamCodecSupport` owns framed, multi-value fixed-width and
  little-endian byte packing helpers.
- Do not add methods to the `BitStreamCodec` interface itself; keep it to
  `encodeTo` / `decodeFrom`.
- Prefer `Constants` for shared bit/byte widths and symbol limits. No magic `32`, `64`,
  `8`, `0xFF`, etc. in codec logic. Protocol- or algorithm-specific values (sample-rate
  limits, quantization maxima, degree thresholds) stay as named `private static final`
  constants in the owning class, with public constants only when callers need them.
- Prefer streaming and in-place forms. Avoid full intermediate buffers when a
  direct reconstruction is possible.
- Prefer composition of existing helpers over new parallel implementations.
  Deterministic seeded mixing lives in `org.dcp.util.Mix64Util`; compare
  reconstructed media with `org.dcp.examples.ExampleMetrics` instead of local
  SNR/PSNR copies.
- Codec byte-length hints use `Long` (never `Integer`/`int`); as many byte
  codecs as possible use `long` counters and streaming loops. Validate
  `Integer.MAX_VALUE` only at unavoidable Java array/collection boundaries.
- Example and test helpers must use try-with-resources for output streams and
  `final` locals, avoiding unnecessary materialized copies.

### Designing primitives: hints, constants and iteration

Primitive design is iterative. Start with the smallest explicit API that makes the
primitive testable, refine it when tests or real use expose a better shape, and
record the accepted pattern here so later code reuses it instead of growing a
parallel convention.

#### Hints

- Use an immutable hint when a decoder needs out-of-band context that the payload
  does not carry, or when a caller wants progressive/streaming limits. Keep every
  hint constructor validating its fields and every accessor side-effect free.
- Byte-stream codecs keep using `BitStreamCodec<Long>` length hints. Do not
  introduce `Integer` length hints or add methods to `BitStreamCodec`.
- Document exactly what a hint controls and what it ignores on the wire, on
  prefixes and on null input. Self-describing formats validate the hint or ignore
  it; prefix formats document that unread trailing data remains in the stream.
- Current hint patterns:
  - `SeekableChunkCodec.Hint` carries total length and chunk size.
  - `SharedDictionaryHint` carries a defensive dictionary copy and content length.
  - `TokenArithmeticCodec.Hint` carries immutable caller-supplied distributions.
  - `ProgressiveHint` carries logical unit count, optional max bits and optional
    quality-layer cutoff; `MatryoshkaVectorQuantizer` uses quality layers, and
    `SemanticAudioRvq` maps layer 0 to the semantic token and layer `k` to adding
    scale `k - 1`. Its prefix read leaves later scale tokens unread; its logical
    unit count and bit limit are validated by the hint but not interpreted by the
    frame helper.
  - `XorFountainCodec.Hint` plus `XorFountainCodec.StreamCodec` is a
    `BitStreamCodec<XorFountainCodec.Hint>` whose hint carries block size,
    original length, symbol count and seed; the stream header keeps only magic,
    version and symbol payloads.
  - Streaming geometry transforms use `Long` unit-count hints.
- Keep algorithm/configuration parameters explicit when they are part of the
  API object rather than stream framing (for example `SinusoidalVocoder` sample
  rate and sinusoid count, `GaussianSplatLod` cluster size, and fixed FT8/APRS
  protocol constants). Do not add a hint class just to imitate the pattern.

#### Constants and literals

- `Constants` holds shared bit/byte widths and symbol limits such as
  `BITS_IN_A_SHORT`, `BITS_IN_AN_INT` and `MAXIMUM_SYMBOL_VALUE`.
- Protocol- or algorithm-specific values stay as named `private static final`
  constants in the owning class (sample-rate limits, quantization maxima, degree
  thresholds, spatial/matrix dimensions); promote them to `public` only when
  callers need them. Prefer descriptive names over explanatory comments.
- Keep unavoidable literals limited to loop indices, mathematical identities
  (`0.0`, `1.0`, `2.0`), standard matrix/array index layouts and fixed published
  test vectors.

### Bit streams and metrics

`BitInputStream` and `BitOutputStream` expose both bit operations (`readBit`,
`writeBit`, `readByte`, `writeByte`, `readBytes`, `writeBytes`) and `flushBits`.
`BitOutputStream` extends `Closeable`; its default `close()` calls `flushBits()`,
so try-with-resources flushes trailing bits automatically. The channel-backed
implementations use an 8 KiB buffer and aligned byte fast paths; the byte-array
implementations are growable in-memory streams.

`BitStreamMetrics` counts bits/bytes read and written plus flushes, and is
available via `metrics()` on the supplied stream. Codecs do not depend on the
concrete stream implementation.

### Codec hint contract

Byte codecs use `BitStreamCodec<Long>`:

- `encodeTo(..., hint)` reads exactly `hint` input bytes and writes the codec
  payload.
- `decodeFrom(..., hint)` produces exactly `hint` decoded bytes when the format
  does not carry its own length; self-describing formats may validate the hint
  or ignore it when null.
- Length hints are always `Long` at codec boundaries. Do not introduce
  `BitStreamCodec<Integer>` or primitive `int` length hints. Use `long`
  counters in streaming paths; array-backed codecs may validate
  `hint <= Integer.MAX_VALUE` and fail with a clear error.
- No implicit 32-bit length header is written by the codec. Callers that need
  length framing provide it in their own container or hint.
- Some encode paths are two-pass and buffer the hinted input internally for
  frequency tables or match finding. Those codecs implement the marker
  interface `BufferingBitStreamCodec` (for example `HuffmanCodec`,
  `CanonicalHuffmanCodec`, `ShannonFanoCodec`, `TunstallCodec`, `AnsCodec`,
  `InterleavedAnsCodec`, `BpeCodec`, `BurrowsWheelerCodec`, `FsstCodec`,
  `LzCodec`, `LzwCodec`, `BrotliCodec`, `SnappyCodec`, `SmazCodec`,
  `VariableNameCodec`). The marker adds no methods; callers can check it to
  budget memory for the hinted input plus codec tables. Decode paths stream
  output.

Examples of payload decisions:

- `RangeCodec`, `AnsCodec`, `ArithmeticCodec`, `PpmCodec`, `DmcCodec`,
  `CabacCodec`, `CtwCodec`, `NgramCodec`, `HuffmanCodec`, `ShannonFanoCodec`,
  `AcbCodec` decode using the supplied hint.
- `LzwCodec` is a trie-backed LZW codec with 12-bit codes and dictionary reset; `LzCodec`, `BrotliCodec` and `SnappyCodec` share `Lz77MatchFinder` hash-chain matching; `CanonicalHuffmanCodec` and `AdaptiveHuffmanCodec` cover explicit canonical and adaptive Huffman coding; `InterleavedAnsCodec` adds multi-state rANS over the shared `AnsCodec` table.
- `RollingHash`/`ContentDefinedChunker` provide deduplication primitives; `HadamardTransform` and `PerceptualWeights` cover additional signal/lossy hooks.
- `TimeSeriesCodec` provides delta-of-delta timestamp coding and Gorilla-style XOR double coding; `DiscreteWaveletTransform` requires even-length inputs; `ModifiedDiscreteCosineTransform` provides forward/inverse MDCT and a sine window.
- `SnappyCodec` and `ZstandardCodec` payloads are self-describing and validate
  frame/content sizes where present.
- `BpeCodec` and `TunstallCodec` read compact headers from the payload and
  expand directly to the output stream.

Legacy per-codec `byte[] encode(...)` and `byte[] decode(...)` methods were
removed. Tests that need byte-array convenience use the streaming test helper
`src/test/java/org/dcp/test/entities/codes/CodecTestSupport.java` or
call `BitStreamCodec` directly. The helper also provides lossless roundtrip,
maximum-absolute-error, and truncated-prefix decodability assertions.

### Composable foundations and integrity

- `BitStreamTransform<H>` defines invertible `forward`/`inverse` bit-stream
  stages. Stages are domain-neutral, stateless/thread-safe and take their
  framing through the immutable hint.
- `ChainedBitStreamCodec<H>` applies transform stages in order before a
  terminal codec and reverses them after decoding. With stages it materializes
  each stage boundary through one internal piping helper (O(stage output)
  memory); zero stages delegate directly.
- `ProgressiveHint` is an immutable logical-unit count with optional
  `maxBitsToRead` and `maxQualityLayer` limits (`-1`/unbounded constants,
  `has*` predicates, `allowsQualityLayer`, `bitLimitReached`, `remainingBits`).
- `SeekableChunkCodec` wraps any `BitStreamCodec<Long>` in a self-describing
  container with header, chunk offset table and independent chunks. `encodeTo`
  buffers the hinted input; `decodeFrom` streams chunks with bounded chunk
  memory; `encode`/`decode` accept an optional `ExecutorService` and
  `decodeChunk` provides random access. Invalid magic, version, header,
  offset tables, truncated payloads and hint mismatches are rejected.
- `Crc` is an immutable configurable CRC (widths 1–32, optional reflection and
  top-bit polynomial normalization) with `crc32()` and `ft8()` presets;
  `Sha256` provides array and streaming digest helpers and constant-time
  comparison. Neither introduces external dependencies.
- New primitives are strictly additive: existing codec constructors, wire
  formats and `BitStreamCodec` methods remain unchanged. Stateless instances
  pass all lengths/cutoffs/digests through immutable hints.
- `TansCodec` is a table-driven ANS codec with `FAST`/`CONTIGUOUS` symbol
  placement; encoding buffers the hinted input and precomputes inverse ranges,
  while decoding uses precomputed symbol/bit/base tables. It implements
  `BufferingBitStreamCodec<Long>`.
- `TransformGraphCodec` writes a self-describing single-path transform DAG
  header (node IDs + edge indices) before delegating to a chained codec; the
  decoder resolves nodes from its immutable registry and rejects malformed or
  disconnected graphs.
- `WaveletTree` now exposes additive range-count and quantile methods, and
  `CompressedQuerySupport` provides range count, quantile, equality count/filter
  helpers for wavelet trees, rank/select vectors and roaring bitmaps.
- Phase 1 is in progress: progressive DWT bit-plane/zero-tree coding,
  branchless multi-stream refill, bits-back multiset coding and straight-line
  grammar synthesis remain to be added.
- Phase 2 shared-dictionary transport (`DcbCodec`, `DczCodec`) writes the RFC
  9842 36-byte `dcb` (magic `FF 44 43 42`) and 40-byte `dcz` (skippable-frame
  magic `5E 2A 4D 18 20 00 00 00`) headers with the 32-byte dictionary SHA-256,
  wraps the existing Brotli/Zstandard codecs over a dictionary-prefixed
  stream, and verifies digest/prefix/content length before emitting output.
  `SharedDictionaryHint` carries a defensive dictionary copy and `Long` content
  length; `DictionaryTransportSupport` provides header formatting,
  `Use-As-Dictionary`/`Available-Dictionary` matching helpers and a rolling-hash
  dictionary coverage ratio. This is dictionary-prefix wrapping over the
  existing educational codecs, not a full Shared Brotli/raw-dictionary format
  implementation; WASM/NDJSON columnar, BCJ transforms and JVM class/AST demos
  remain for the rest of Phase 2.
- Phase 3 has started: `GroupWiseQuantizer` covers per-group INT4/INT3/NF4
  grids with exact sparse outlier escape lanes and immutable quantized results;
  `JohnsonLindenstraussSketch` (in `lossy/` with the other dimensionality
  samplers) provides seeded sparse-sign sketching for float/double vectors;
  `OrthogonalBlockFloatCodec` provides strict per-sample error bounds via
  orthonormal DCT quantization; `TokenArithmeticCodec` performs arithmetic token
  coding with immutable `Hint` objects and caller-supplied per-position
  distributions; `KvCacheDeltaCodec` adds sequence-axis delta coding with
  per-channel int4 quantization and exact outlier escape values;
  `MatryoshkaVectorQuantizer` emits ordered prefixes limited by
  `ProgressiveHint` quality layers; `TopKSparseDeltaCodec` exposes top-k sparse
  updates and dense feedback residuals; `SymplecticIntegrator` provides
  symplectic Euler trajectories with energy/momentum diagnostics;
  `EventCameraQuadtree` groups `(x, y, timestamp, polarity)` events into
  quadtree leaves and stores per-block first timestamp plus deltas. Remaining
  Phase 3 items are tensor-train/MPS packing (`TensorTrainPacking` core
  serialization/contraction) and the quantized SIREN example
  (`examples/.../learned/SirenCoordinateExample.java`).
- Phase 4 has started with `Morton3D`, `SmallestThreeQuaternion`,
  `OctahedralNormal` and streaming `SmallestThreeQuaternionTransform` /
  `OctahedralNormalTransform` stages in `graphics/`; `GaussianSplatLod` adds
  Morton-sorted cluster parent proxies with exact child position residuals,
  `QuaternionSpline` provides slerp and `KeyframeDecimator` provides
  error-bounded linear keyframe selection/reconstruction in `specialized/`;
  `MotionMatchingIndex` provides immutable nearest-neighbour pose queries,
  `BlendshapeMask` validates/enforces mutual-exclusion masks,
  `SphericalHarmonicProbe` evaluates order-2 lightmap probes and
  `XorRollbackDelta` applies XOR rollback state deltas. Phase 4 completion adds
  `SplatAttributeAtlas` (2D attribute planes + CDF 5/3 wavelet),
  `MeshletClusterPage` (localized page indices and positions),
  `TextureBlockTranscoder` (RGB565 endpoints + 2-bit selectors and BC7/ASTC/ETC2
  format tags),   `VirtualTextureMipDelta` and `PoseSpaceDeformation` (weighted
  4x4 matrices + point transforms).
- Phase 5 is complete: `LatentTemporalConditioner` (1/8 frame-rate integer
  latents + blended refresh blocks) and `FilmGrainSideChannel` in `video/`;
  `FactorizedRvq` (with `SKIP` stages for exact/small residuals),
  `SemanticAudioRvq` (semantic token followed by progressive multi-scale RVQ
  tokens and bitstream framing) and `SinusoidalVocoder` (DFT peak analysis,
  synthesis and quantized parameter framing) in `audio/`; `AprsBase91`,
  `Ft8CrcFrame` (77-bit payload + 14-bit CRC 0x6757), `Ft8Ldpc` (standard
  FT8/FT4 LDPC(174,91) parity generation and parity-check verification) and
  `XorFountainCodec` (systematic LT-style XOR fountain symbols with
  Gaussian-elimination decoding) in `radio/`.

### Symbol model

`Symbol` is an abstract derivable symbol type:

- `indexValue()` is a per-symbol metadata index, not the uniqueness key.
- `key()` is the unique value key used by symbolic compression; subclasses
  override it when needed.
- Generic `Trie<T>` matches arbitrary token sequences (`insert`, `contains`,
  `startsWith`, `codeFor`, `longestPrefixLength`); `StringTrie` adapts it to
  strings and binary SerDe.
- Unique instances are obtained from `SymbolMultiton<K, S extends Symbol>`,
  which maintains a bijection key -> symbol and symbol -> key (`keyOf`).
- `SymbolIterator<K, S>` lazily interns keys through a multiton, so an
  `Iterable<DNASymbol>` can be compressed without allocating one symbol object
  per base.
- `SymbolSequenceCodec<T extends Symbol>` builds a canonical Huffman code over
  the distinct symbol keys and writes/reads sequences directly through
  `BitOutputStream`/`BitInputStream`.

The DNA example gives A, C, G and T the same `indexValue = 0` while keeping
them distinct through multiton keys, and reverse-maps canonical symbols back to
their base characters.

## Repository layout

| Path | Purpose |
|---|---|
| `src/main/java/org/dcp/` | Library source |
| `src/test/java/org/dcp/` | Unit, integration, error coverage and performance tests |
| `examples/src/main/java/org/dcp/examples/` | Example main classes |
| `examples/src/test/java/org/dcp/examples/` | Example tests |
| `examples/src/test/resources/public/` | Public dataset fixtures and attribution |
| `code/License.tmpl` | License header template |
| `IMPLEMENTATIONS.md` | Primitive/codec implementation status table |
| `README.md` | User-facing overview and consumption instructions |
| `DEVELOP.md` | This document |
| `.github/workflows/ci.yml` | CI test matrix and lint checks |
| `.github/workflows/release.yml` | Tag-driven jar release and GitHub Packages publish |

## Build and test

Requirements:

- JDK 8+ and the Gradle wrapper 8.14.1. The library targets Java 8 bytecode:
  `options.release = 8` on JDK 9+, with `sourceCompatibility` and
  `targetCompatibility` 1.8 on JDK 8.
- Gradle 8.14.1 runs directly on JDK 8-24. JDK 25 and newer are supported
  through Gradle Java toolchains while Gradle itself runs on JDK 17; select the
  target with `-PjavaToolchainVersion=<major>` and
  `-Porg.gradle.java.installations.paths=<jdk-path>`.
- No other system tools; examples use JDK classes (`javax.imageio`,
  `java.util.zip`).

Commands:

```sh
./gradlew test                 # all library and example tests
./gradlew clean build          # compile, test, library/tools/examples jars, sources, Javadoc
./gradlew lint                 # license header check + spotless check
./gradlew format               # apply license headers + google-java-format
./gradlew examplesClasses      # compile examples only
./gradlew javadocTools         # Javadoc for tools
./gradlew javadocExamples      # Javadoc for examples
./gradlew buildDocsSite        # all Javadoc plus the GitHub Pages site
./gradlew runExample -Pexample=org.dcp.examples.dna.DnaCompressionExample
./gradlew publishToMavenLocal  # install org.dcp:dcp-java, dcp-java-tools and dcp-java-examples in ~/.m2
```

Windows uses `gradlew.bat` with the same task names. `build.gradle` encodes
UTF-8 for compilation and tests and configures the Gradle daemon with
`-Dfile.encoding=UTF-8` in `gradle.properties`.

### Formatting and license checks

- Spotless applies `google-java-format` 1.17.0 when Gradle runs on JDK 11-24.
  Spotless is skipped on JDK 8 and JDK 25+ (where the formatter or plugin is
  incompatible with the compiler API); the `lint` job on JDK 17 still enforces
  formatting in CI.
- `license` checks that every Java source under `src/`, `examples/src/` and
  `tools/src/` starts with the license marker within its first 512 characters.
- `licenseFormat` adds the header from `code/License.tmpl` only when missing.
- `lint` runs both checks without rewriting files.

## Examples

See `examples/README.md` for the full inventory. Summary:

- **DNA:** `SymbolSequenceCodec`, `SymbolMultiton`, `SymbolIterator` over a real
  500-base TP53 TP53 RefSeq fragment (`NM_000546.6:1-500`); 157-byte output,
  exact reconstruction.
- **PNG:** `PngDecoder` parses real PNG signature/chunks, verifies CRC32, uses core `PredictiveFilter` for unfiltering,
  inflates IDAT with `java.util.zip.Inflater`, validates IHDR and unfilters
  None/Sub/Up/Average/Paeth scanlines for 8-bit grayscale, RGB and RGBA.
- **JPEG:** `JpegEncoder` writes a baseline grayscale JPEG using core `DiscreteCosineTransform.forward2D` and `ScalarQuantizer` (APP0, DQT, SOF0,
  DHT, SOS, entropy data, EOI) with standard luminance tables, DCT,
  quantization and byte stuffing; tests decode the output with ImageIO.
- **JPEG 2000:** `Jpeg2000Encoder` uses core CDF 9/7 lifting `DiscreteWaveletTransform`, `ScalarQuantizer`, `ZigZagUtil` and `RangeCodec` for a simplified wavelet image codec.
- **LVQ:** `LvqImageExample` adapts the MLL project's LVQ codebook update rule
  for grayscale blocks and writes codebook and packed index payloads through
  `BitOutputStream`.
- **MP3-style audio:** `Mp3AudioExample` processes 576-sample granules with core `WaveGenerator`, `DiscreteCosineTransform` and `ScalarQuantizer`,
  per-frame adaptive quantization and `RangeCodec` payloads. Tests cover a
  synthetic multi-tone signal and a real Google Speech Commands WAV clip.
- **VVC-style intra frame:** `VvcFrameCodec` uses core `Quadtree`, `IntraPredictor`, `DiscreteCosineTransform`, `ScalarQuantizer`, `RangeCodec` and `LoopFilter` for a simplified VVC-style intra frame pipeline.
- **Utah teapot mesh:** `TeapotMeshCompressionExample` loads a real public teapot OBJ, Morton-sorts vertices and compresses quantized coordinate columns with `FrameOfReference`.
- **MP4-style B/P frames:** `Mp4BpFrameExample` encodes I/P/B GOPs in coding
  order, uses `MotionPredictor` for translations, chooses the closer of past
  and future references for B frames, and compresses residuals with
  `RangeCodec` (I frames use `LzCodec`). Tests cover synthetic panning and
  crops from a public JPEG image.

### Public fixtures

`examples/src/test/resources/public/` contains:

- `pngsuite/basn2c08.png` from libpng's PNGSuite (non-interlaced 8-bit RGB).
- `libjpeg-turbo/testorig.jpg` from libjpeg-turbo test images.
- `speech-commands/bed.wav` from Google Speech Commands v2.
- `videolan/90rotation.mp4` (real MP4/H.264 sample) and `videolan/bbb_360p.vvc` (real VVC/H.266 sample) from the PhotoPrism sample media library.
- `openjpeg/gray.j2k` from OpenJPEG-generated JPEG 2000 fixtures.
- Attribution and source URLs are in `examples/src/test/resources/public/README.md`.

Example tests are part of the normal `test` task via the custom `examples`
source set; `test` has `examplesClasses` output and `examples/src/test/resources`
on its classpath.

## Testing strategy

- Test classes and files are named after the component or functional area they
  cover (for example `FactorizedRvqTest`, `Ft8LdpcTest`), not after delivery
  phases; tests for domain primitives live beside that domain under
  `org/dcp/test/entities/<domain>/`.
- `src/test/java/org/dcp/test/entities/codes/` — codec roundtrips, known vectors,
  compression-ratio sanity checks, malformed-input rejection.
- `src/test/java/org/dcp/test/entities/primitives/` — integer code families,
  boundary and branch coverage.
- `src/test/java/org/dcp/test/io/` — stream semantics, byte fast paths, metrics.
- `src/test/java/org/dcp/test/entities/LargeDataPerformanceTest.java` —
  large-scale in-memory and file compression roundtrips with timing limits,
  covering every byte codec (including buffering/table codecs), columnar
  encoders, Base-128 varints, chained transforms and seekable chunks.
- `examples/src/test/` — real-world use-case tests with public datasets.

Coverage is generated by JaCoCo (`jacocoTestReport` runs after `test`) and
uploaded by CI. New codecs should include roundtrip, empty, single-symbol,
all-byte-value, malformed-input and stream-decode tests where applicable.
New classes also cover hint boundaries, truncated/corrupted input, and
lossy/error-bound or integrity-mismatch checks where relevant.

Tight checks to add alongside the happy path:

- Known-answer vectors from published protocol definitions; for example the
  published FT8 payload `000000204def1a8a1988` fixes CRC `0xB2E` and LDPC parity
  bytes `A8 24 6F 0F 03 A5 BE 9A 42 94 C0`. Keep a second fixed-pattern vector
  for parity independent of the CRC vector.
- Exact numeric assertions where the construction is exact (splat position
  residual reconstruction has max absolute error `0.0`); hand-computed tiny
  cases for contraction/transform math (for example a three-core tensor-train
  chain); recovery under seeded erasures, duplicate-symbol rank checks and
  inconsistent-symbol rejection for fountain decoders.
- Hint semantics: quality-layer truncation, prefix reconstruction, prefix
  stream reading, hint validation, and intentional contract changes (prefix
  frames may carry fewer scales than the available codebooks).

When a test reveals a better design, change the primitive, add the tight test,
update the affected contract test, and note the rule in this guide. Good
patterns to reuse once established include `Mix64Util`, `ExampleMetrics`,
`TestAssertions` and `Base128Varint` rather than local copies.

Definition of done for primitive work: implementation and Javadoc/constants
are updated, focused tests cover success and failure boundaries, the full gate
`./gradlew format lint clean test build buildDocsSite` passes, examples and
status docs are refreshed, and the accepted convention is recorded here.

## CI / CD

### Continuous integration

`.github/workflows/ci.yml` runs on pushes to `main`/`develop`, pull
requests and manual dispatch:

- **test** matrix: `ubuntu-latest`, `windows-latest`, `macos-latest` with
  Temurin JDK 17 and Gradle; runs `clean test`; on Linux also builds the
  library, tools and examples jars (`assemble`), uploads `build/libs/*.jar` as
  an artifact, runs every example main via `runExample` and uploads the JaCoCo
  report.
- **java-compat** matrix: `ubuntu-latest` with Temurin JDK 8, 17, 21, 25 and
  27; each runs `clean test build` with Gradle on JDK 17 while selecting the
  matrix JDK through a Java toolchain (JDK 8 omits the `--release` flag and uses
  source/target 1.8). This guards Java 8 compatibility and prevents regressions
  on current feature releases without triggering Gradle's old-JVM daemon
  deprecation warning. JaCoCo is 0.8.16.
- **lint**: Ubuntu on JDK 17, runs `lint` (license + Spotless).
- **Pages** (`.github/workflows/pages.yml`): builds Javadoc for main, tools and
  examples, assembles README/DEVELOP/IMPLEMENTATIONS/examples/public-fixtures
  pages via the Java tool `tools/src/main/java/org/dcp/tools/DocsSiteBuilder.java`,
  builds the site with Jekyll and deploys to GitHub Pages on version tag pushes
  (`v*.*.*`) and manual dispatch.

### Release

`.github/workflows/release.yml` runs on `v*.*.*` tags and manual dispatch:

1. Resolves the release version from the tag (`v1.2.3` -> `1.2.3`); manual
   dispatch produces `0.0.0-dev-<short-sha>`.
2. Runs `clean test build -PreleaseVersion=<version>`.
3. On tags, publishes `org.dcp:dcp-java`, `org.dcp:dcp-java-tools` and
   `org.dcp:dcp-java-examples` to GitHub Packages at
   `https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java` using
   `GITHUB_TOKEN` (`packages: write`), skipping publication when all three
   versions already exist.
4. Stages the `dcp-java-<version>*.jar`, `dcp-java-tools-<version>*.jar` and
   `dcp-java-examples-<version>*.jar` artifacts plus `checksums.txt`, uploads
   them as a workflow artifact, and creates a GitHub Release with those assets
   and generated release notes.

Consumers can use GitHub Packages coordinates for Gradle/Maven/Ivy, or download
the release jar directly; see `README.md` for scaffold snippets.

## Publishing and consuming

Coordinates:

```text
groupId:    org.dcp
artifactId: dcp-java (library), dcp-java-tools (documentation tooling), dcp-java-examples (examples)
version:    <tag without leading v, or 3.0.0 default>
```

Artifacts:

- `dcp-java-<version>.jar`
- `dcp-java-<version>-sources.jar`
- `dcp-java-<version>-javadoc.jar`
- `dcp-java-tools-<version>.jar`
- `dcp-java-tools-<version>-sources.jar`
- `dcp-java-tools-<version>-javadoc.jar`
- `dcp-java-examples-<version>.jar`
- `dcp-java-examples-<version>-sources.jar`
- `dcp-java-examples-<version>-javadoc.jar`
- matching `.pom` files when published to a Maven repository

Local check:

```sh
./gradlew publishToMavenLocal
# then add ~/.m2 to repositories and depend on org.dcp:dcp-java:3.0.0
```

Remote checks:

- Gradle, Maven, Ivy, sbt, Leiningen, Clojure CLI and Groovy Grape snippets are in `README.md` under "Use from another project".
- GitHub Packages requires a token with `read:packages` for consumers.
- Direct release jars require no authentication.
- Verified: Apache Maven 3.9.9 resolves and compiles a consumer against
  the published `org.dcp:dcp-java` release from GitHub Packages at
  `https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java`.

## Documentation maintenance

Documentation is part of every change, not a follow-up:

- Update `README.md` when public APIs, consumption snippets, build commands,
  examples, or feature lists change.
- Update `DEVELOP.md` when architecture, source layout, codec contracts, symbol
  APIs, examples, tests, CI/CD, or release behavior change.
- Update `IMPLEMENTATIONS.md` when a primitive, codec, signal/math helper, or
  data structure is added or replaced.
- Update `examples/README.md` and
  `examples/src/test/resources/public/README.md` when examples, run commands,
  or public fixtures change.
- Keep Javadoc coverage current for every source set: main library, examples
  and tools. Every public package keeps a `package-info.java` so generated
  package summaries are readable. `buildDocsSite` publishes all three Javadoc
  trees alongside the Markdown pages.
- Keep prose paths and artifact coordinates checked against `build.gradle`,
  `settings.gradle`, and `.github/workflows/*.yml`; fix documentation in the
  same commit as the code change.

### Versioning and release process

- Use semantic versioning: breaking public API changes (for example the
  `BitStreamCodec<Long>` hint migration) require a major version bump;
  backward-compatible features bump minor; fixes and documentation bump patch.
- The Gradle default `version` in `build.gradle` and all README/DEVELOP
  consumption snippets must use the same current version. Update every
  occurrence in one change and search for stale versions before tagging.
- Automatic update flow: commit and push to `develop` first, wait for CI
  (test matrix, Java compatibility matrix and lint) to succeed, fast-forward
  `main` to the validated commit, push `main`, then tag `vX.Y.Z` on `main` and
  push the tag. The tag triggers the Release and Pages workflows.
- The `github-pages` environment must allow tag deployments matching
  `v*.*.*` (in addition to `main`), otherwise the Pages build succeeds but
  deployment is rejected by the environment protection rule.

## Release checklist

1. Update version strings in `build.gradle`, `README.md` and `DEVELOP.md`;
   update `IMPLEMENTATIONS.md`, examples and release docs for accuracy; run
   `./gradlew format` if needed.
2. Run `./gradlew lint clean test build buildDocsSite`.
3. Optionally run `./gradlew publishToMavenLocal` and verify a tiny consumer
   resolves `org.dcp:dcp-java:<version>`, `org.dcp:dcp-java-tools:<version>`
   and `org.dcp:dcp-java-examples:<version>`.
4. Commit on `develop` with a clean message and push `develop`.
5. Wait for CI on `develop` (including the JDK 8/17/21/25/27 compatibility
   matrix) to succeed.
6. Fast-forward `main` to the validated `develop` commit and push `main`.
7. Tag `vX.Y.Z` on that commit and push the tag.
8. Watch the Pages and Release workflows; verify the GitHub Release assets
   (`dcp-java-*`, `dcp-java-tools-*` and `dcp-java-examples-*`),
   `checksums.txt`, Javadoc pages and all three GitHub Packages versions.
9. Verify the README consumption snippets, Javadoc version title and artifact
   coordinates match the published release; search for stale version strings.

## Scope and known limitations

- `ZstandardCodec` implements the valid raw/RLE block subset of Zstandard
  frames; compressed block decoding is intentionally rejected.
- Example JPEG encoding is baseline 8-bit grayscale only; PNG decoding supports
  non-interlaced 8-bit color types 0/2/6; MP3/MP4 examples are simplified
  DCP-powered pipelines rather than full standards-compliant bitstream encoders.
- The library targets Java 8 bytecode. CI tests JDK 8, 17, 21, 25 and 27
  through Gradle toolchains on a JDK 17 runner; direct Gradle execution on
  JDK 8 remains supported but emits Gradle's JVM 16-or-older deprecation notice.
- `UnsignedInteger` long-backed constructors cover widths 0-63; use `BigUnsignedInteger` for 64-bit or wider values.
- `UnaryInteger` rejects values or decoded streams above `UnaryInteger.MAXIMUM_REASONABLE_VALUE` (1,048,576) to avoid pathological unary expansion; Rice/Golomb inherit that bound on quotients.
- `FastFourierTransform` supports power-of-two lengths and precomputes twiddle tables per transform to avoid multiplicative drift; `ModifiedDiscreteCosineTransform.forwardFast`/`inverseFast` use an FFT path for power-of-two windows and fall back to the direct path otherwise; `DiscreteWaveletTransform` also offers reversible integer Haar and 5/3 lifting.
- `LzwCodec` uses 12-bit codes and resets on CLEAR both on encode and decode; `VarUnsignedInteger` tests cover odd chunk sizes, exact chunk multiples, padding and missing-sentinel errors.
- `SymbolSequenceCodec` buffers only the alphabet/frequency table and streams
  canonical Huffman codes; it iterates the supplied `Iterable` twice.

## Credits

DCP-Java builds on the original Data Compression Primitives project and the
following tools, specifications and public data:

- **Gradle**, **Spotless**, **google-java-format**, **JUnit 4** and **JaCoCo**.
- **Java standard library**: `java.nio.channels`, `java.util.zip`,
  `javax.imageio`.
- **libpng PNGSuite** (`basn2c08.png`), **libjpeg-turbo** test images
  (`testorig.jpg`), **Google Speech Commands v2** (`bed.wav`) and **NCBI RefSeq**
  TP53 (`NM_000546.6`) for example fixtures/tests.
- **MLL** LVQ implementation by the same author as the reference for the LVQ
  example.
- **PNG**, **JPEG**, **Zstandard**, **Snappy**, **Brotli**, **MP3**, **MP4**
  and compression algorithm specifications for format details and examples.

DCP-Java is licensed under the Apache License 2.0.
