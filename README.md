# Data Compression Primitives (DCP) for Java

[![CI](https://github.com/DataCompressionPrimitives/DCP-Java/actions/workflows/ci.yml/badge.svg)](https://github.com/DataCompressionPrimitives/DCP-Java/actions/workflows/ci.yml)
[![Release](https://github.com/DataCompressionPrimitives/DCP-Java/actions/workflows/release.yml/badge.svg)](https://github.com/DataCompressionPrimitives/DCP-Java/actions/workflows/release.yml)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE.md)

**DCP-Java** is the Java implementation of the Data Compression Primitives
project. It provides streaming bit primitives, variable-length integer codes,
symbol and array containers, and a large family of compression codecs behind a
small, consistent bit-stream API.

The library is designed to be readable, reusable, and extensible: every codec
works on caller-provided `BitInputStream` and `BitOutputStream` instances, so
it can sit inside a file pipeline, a network stream, a container format, or an
in-memory buffer without forcing a particular byte-array representation.

[Developing](DEVELOP.md) ·
[Implementations](IMPLEMENTATIONS.md) ·
[Examples](examples/) ·
[License](LICENSE.md)

## Quick start

```java
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

BitStreamCodec<Long> codec = new HuffmanCodec();
byte[] input = "compression primitives".getBytes(java.nio.charset.StandardCharsets.UTF_8);

byte[] compressed;
try (ByteArrayBitOutputStream encoded = new ByteArrayBitOutputStream()) {
    codec.encodeTo(encoded, new ByteArrayBitInputStream(input), (long) input.length);
    compressed = encoded.toByteArray();
}

byte[] restored;
try (ByteArrayBitOutputStream decoded = new ByteArrayBitOutputStream()) {
    codec.decodeFrom(new ByteArrayBitInputStream(compressed), decoded, (long) input.length);
    restored = decoded.toByteArray();
}
```

`BitOutputStream` extends `Closeable`; `close()` calls `flushBits()`, so
try-with-resources flushes trailing bits automatically. The `Long` hint is the
number of bytes to encode and, for `decodeFrom`, the number of decoded bytes to
produce. Other codec families can define their own hint type.

For streaming I/O use `ChannelBitInputStream` / `ChannelBitOutputStream` around
`java.nio.channels.ReadableByteChannel` / `WritableByteChannel`. Both provide
buffered byte fast paths, emit no extra framing, and expose
`BitStreamMetrics` for counting bits and bytes.

## What is included

| Area | Examples |
|---|---|
| Bit I/O | Bit, BitBuffer, BitInputStream, BitOutputStream, metrics, byte fast paths |
| Variable-length integers | Elias, Golomb, Rice, Exponential Golomb, Fibonacci, Even-Rodeh, Levenshtein, Comma, Taboo, Escape, StartStop, Varint, Base-128 protobuf varint (unsigned/ZigZag), big integers |
| Arrays and containers | Array, IndexedArray, SparseArray, MapSerDe, ObjectSerDe, RoaringBitmap |
| Prefix and statistical codecs | Huffman, canonical Huffman, adaptive Huffman, Shannon-Fano, Tunstall, Arithmetic, Range, interleaved ANS, ACB, CABAC, DMC, CTW, PPM, N-gram |
| Dictionary and transform codecs | RLE, MTF, BPE, LZ77 (`LzCodec`), trie-backed LZW (`LzwCodec`), hash-chain `Lz77MatchFinder`, Snappy, Zstandard subset, Brotli, BWT, Delta |
| Signal math, transforms and filtering | `FastFourierTransform`, `DiscreteCosineTransform` (1D/2D), `DiscreteWaveletTransform` (float/int Haar/5-3/9-7 lifting), `ModifiedDiscreteCosineTransform` (direct + FFT fast path), `HadamardTransform`, `TimeSeriesCodec` (delta-of-delta, Gorilla XOR doubles), scalar/vector quantization, `PredictiveFilter`, `PerceptualWeights`, `WaveGenerator` |
| Video primitives | `Quadtree`, `IntraPredictor`, `MotionPredictor`, `LoopFilter` |
| Deduplication primitives | `RollingHash`, `ContentDefinedChunker` |
| Columnar/analytical primitives | `FrameOfReference` (FOR + bit-packing), `ByteStreamSplit` (32/64-bit BSS), `AlpCodec` (lossless float/double), `FsstCodec` (static substring dictionary) |
| Succinct structures | `RankSelectBitVector`, `WaveletTree` |
| Learned compression | `LatentHyperprior`, `LatentEntropyModel`, `LaplaceLatentEntropyModel`, `LatentResidualCodec` |
| Compose, progressive & integrity | `BitStreamTransform`, `ChainedBitStreamCodec`, `TransformGraphCodec`, `ProgressiveHint`, `SeekableChunkCodec`, configurable `Crc` (CRC-32 and FT8 0x6757), `Sha256`, `TansCodec`, `CompressedQuerySupport` |
| Shared-dictionary transport | RFC 9842 `DcbCodec`/`DczCodec` framing, `SharedDictionaryHint`, `DictionaryTransportSupport` (`Use-As-Dictionary`, `Available-Dictionary`, rolling-hash coverage) |
| Video, audio & radio primitives | `LatentTemporalConditioner`, `FilmGrainSideChannel`, `FactorizedRvq`, `AprsBase91`, `Ft8CrcFrame` |
| Tensor & dimensionality primitives | `GroupWiseQuantizer` (INT4/INT3/NF4 + outlier escape lanes), `OrthogonalBlockFloatCodec`, `JohnsonLindenstraussSketch`, `TokenArithmeticCodec`, `KvCacheDeltaCodec`, `MatryoshkaVectorQuantizer`, `TopKSparseDeltaCodec`, `SymplecticIntegrator`, `EventCameraQuadtree` |
| 3D graphics primitives | `Morton3D`, `SmallestThreeQuaternion`/`SmallestThreeQuaternionTransform`, `OctahedralNormal`/`OctahedralNormalTransform`, `GaussianSplatLod`, `SplatAttributeAtlas`, `MeshletClusterPage`, `TextureBlockTranscoder`, `VirtualTextureMipDelta`, `PoseSpaceDeformation`, `QuaternionSpline`, `BlendshapeMask`, `MotionMatchingIndex`, `SphericalHarmonicProbe`, `XorRollbackDelta` |
| Symbol codecs | Morse, Varicode, Smaz, VariableName, DNA-style `SymbolSequenceCodec`, generic `Trie<T>` and string `StringTrie` |
| Lossy primitives | Banding, clustering, vector/scalar quantizers, PCA-style sampling, LVQ example, Bloom filter, HyperLogLog |
| Examples | DNA symbols, PNG decoding, baseline JPEG encoding, JPEG 2000 wavelet imaging, LVQ images, MP3-style audio, MP4-style I/P/B frames, VVC-style intra frame, next-gen video latents/grain, audio/radio RVQ/APRS/FT8, codec showcase, real Utah teapot mesh, splat LOD/fountain, composable graph compression, shared-dictionary telemetry, event-camera Morton and tensor-train coordinate examples |

See the [implementation status table](IMPLEMENTATIONS.md) for the full list.

## Use from another project

Published artifacts use group `org.dcp`: the library artifact `dcp-java`, the
documentation tool artifact `dcp-java-tools`, and the example artifact
`dcp-java-examples` share the release version (`2.0.0` for the current
release). Releases are published to GitHub Packages and attached to GitHub
Releases as `dcp-java-<version>.jar`, `dcp-java-tools-<version>.jar` and
`dcp-java-examples-<version>.jar`, plus sources and Javadoc jars for all three.

### Gradle

```groovy
repositories {
    mavenCentral()
    maven {
        url = uri("https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java")
        credentials {
            username = project.findProperty("gpr.user") ?: System.getenv("GITHUB_ACTOR")
            password = project.findProperty("gpr.key") ?: System.getenv("GITHUB_TOKEN")
        }
    }
}

dependencies {
    implementation("org.dcp:dcp-java:2.0.0")
}
```

Kotlin DSL:

```kotlin
repositories {
    mavenCentral()
    maven {
        url = uri("https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java")
        credentials {
            username = providers.gradleProperty("gpr.user").orNull
                ?: System.getenv("GITHUB_ACTOR")
            password = providers.gradleProperty("gpr.key").orNull
                ?: System.getenv("GITHUB_TOKEN")
        }
    }
}

dependencies {
    implementation("org.dcp:dcp-java:2.0.0")
}
```

### Maven

Verified with Maven 3.9.9 against GitHub Packages. Add the GitHub Packages repository to `pom.xml`:

```xml
<repositories>
  <repository>
    <id>github</id>
    <url>https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java</url>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>org.dcp</groupId>
    <artifactId>dcp-java</artifactId>
    <version>2.0.0</version>
  </dependency>
</dependencies>
```

Add credentials in `~/.m2/settings.xml` (use a GitHub token with
`read:packages`):

```xml
<servers>
  <server>
    <id>github</id>
    <username>YOUR_GITHUB_USERNAME</username>
    <password>YOUR_GITHUB_TOKEN</password>
  </server>
</servers>
```

### Ivy

`ivysettings.xml`:

```xml
<ivysettings>
  <settings defaultResolver="github"/>
  <credentials host="maven.pkg.github.com"
               realm="GitHub Package Registry"
               username="${github.actor}"
               passwd="${github.token}"/>
  <resolvers>
    <ibiblio name="github" m2compatible="true"
             root="https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"/>
  </resolvers>
</ivysettings>
```

`ivy.xml`:

```xml
<dependencies>
  <dependency org="org.dcp" name="dcp-java" rev="2.0.0"/>
</dependencies>
```

### Scala (sbt)

```scala
resolvers += "GitHub Packages" at "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"
credentials += Credentials(
  "GitHub Package Registry",
  "maven.pkg.github.com",
  sys.env("GITHUB_ACTOR"),
  sys.env("GITHUB_TOKEN")
)
libraryDependencies += "org.dcp" % "dcp-java" % "2.0.0"
```

### Clojure (Leiningen / deps.edn)

Leiningen `project.clj`:

```clojure
:repositories [["github" {:url "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"
                          :username :env/GITHUB_ACTOR
                          :password :env/GITHUB_TOKEN}]]
:dependencies [[org.dcp/dcp-java "2.0.0"]]
```

Clojure CLI `deps.edn` (uses `~/.m2/settings.xml` GitHub credentials):

```clojure
{:mvn/repos {"github" {:url "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"}}
 :deps {org.dcp/dcp-java {:mvn/version "2.0.0"}}}
```

### Groovy Grape

```groovy
@Grapes([
  @GrabResolver(name = "github",
      root = "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"),
  @Grab("org.dcp:dcp-java:2.0.0")
])
```

### Direct jar

Download `dcp-java-<version>.jar` from the
[GitHub Releases page](https://github.com/DataCompressionPrimitives/DCP-Java/releases)
and put it on the classpath:

```sh
javac -cp dcp-java-2.0.0.jar MyApp.java
java -cp .:dcp-java-2.0.0.jar MyApp
```

On Windows use `;` instead of `:` in the classpath.

### Local publishing

Build and install into the local Maven repository without any remote account:

```sh
./gradlew publishToMavenLocal
```

Then consume `org.dcp:dcp-java:2.0.0` from `~/.m2/repository` as usual.

## Streaming model

Codecs implement:

```java
public interface BitStreamCodec<H> {
  void encodeTo(BitOutputStream bitOutputStream, BitInputStream bitInputStream, H hint);
  void decodeFrom(BitInputStream bitInputStream, BitOutputStream bitOutputStream, H hint);
}
```

Important properties:

- Output is written directly to the supplied `BitOutputStream`; input is read
  directly from the supplied `BitInputStream`.
- `encodeTo` never requires the input to be buffered by the caller, but some
  codecs internally buffer the hinted input during encoding. These implement
  the marker interface `BufferingBitStreamCodec`: `HuffmanCodec`,
  `CanonicalHuffmanCodec`, `ShannonFanoCodec`, `TunstallCodec`, `AnsCodec`,
  `InterleavedAnsCodec`, `BpeCodec`, `BurrowsWheelerCodec`, `FsstCodec`,
  `LzCodec`, `LzwCodec`, `BrotliCodec`, `SnappyCodec`, `SmazCodec` and
  `VariableNameCodec`. Callers can check the marker to plan memory for `hint`
  bytes plus codec tables; decode paths stream output.
- Byte codecs use a `Long` hint: input byte count for encoding and decoded byte
  count for decoding. Fixed-hint codecs honor that exact count. Self-describing
  formats such as Zstandard frames carry their own sizes and may validate or
  ignore the decode hint; they never silently truncate a fixed-hint stream.
  Array-backed codecs may reject hints above `Integer.MAX_VALUE` with a clear
  error; streaming paths use `long` counters.
- The legacy `byte[] encode(...)` / `byte[] decode(...)` codec APIs were
  removed; tests use the shared streaming test helper in
  `src/test/java/org/dcp/test/entities/codes/CodecTestSupport.java`, or the
  main library streams directly.

## Symbols and DNA example

`Symbol` is a derivable unique symbol type. `SymbolMultiton` gives a bidirectional
key-to-symbol and symbol-to-key registry, and `SymbolIterator` lazily interns
keys into canonical symbol instances. `SymbolSequenceCodec` compresses an
`Iterable<Symbol>` directly, without converting symbols to bytes.

```java
SymbolSequenceCodec<DNASymbol> codec =
    new SymbolSequenceCodec<>(DNASymbol::fromKey);
ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
try (out) {
    codec.writeTo(out, new SymbolIterator<>(DNASymbol.alphabet(), dnaKeys));
}
List<DNASymbol> restored =
    codec.readFrom(new ByteArrayBitInputStream(out.toByteArray()));
```

`SymbolSequenceCodec` uses `writeTo` / `readFrom` for the symbol-sequence
contract rather than the byte-oriented `encodeTo` / `decodeFrom` pair.

The DNA example compresses a real 500-base TP53 transcript fragment
(`NM_000546.6:1-500`) from 500 bases to 157 bytes and reconstructs it exactly.
Of those bytes, 125 are the 2-bit-per-base payload; the other 32 are the
self-describing header (4-byte symbol count, 4-byte alphabet size and four
6-byte alphabet entries), so this is a lossless packing example rather than an
entropy-coded gain.
The `DNASymbol` test fixture deliberately gives A, C, G and T the same
`indexValue` (0) to prove uniqueness comes from the multiton key, not the index.

## Examples

The repository includes runnable `main` classes and JUnit tests under
`examples/`:

| Example | Main class | What it demonstrates |
|---|---|---|
| DNA | `org.dcp.examples.dna.DnaCompressionExample` | Real TP53 sequence, unique DNA symbols, multiton reverse mapping |
| PNG | `org.dcp.examples.image.PngDecodingExample` | Real PNG chunks, CRC validation, inflate, all five PNG filters |
| JPEG | `org.dcp.examples.image.JpegEncodingExample` | Valid baseline grayscale JPEG readable by Java ImageIO |
| JPEG 2000 | `org.dcp.examples.image.Jpeg2000Example` | Simplified wavelet JPEG 2000-style codec using core 9/7 DWT, quantization and range coding |
| LVQ | `org.dcp.examples.image.LvqImageExample` | MLL-style adaptive LVQ codebook for grayscale images |
| MP3 | `org.dcp.examples.audio.Mp3AudioExample` | 576-sample granules, DCT quantization, adaptive range coding |
| MP4 | `org.dcp.examples.video.Mp4BpFrameExample` | I/B/P GOP with motion prediction and LZ/range residuals |
| VVC | `org.dcp.examples.video.VvcFrameExample` | Simplified VVC-style intra frame with quadtree, intra modes, DCT/quantization, range coding and deblocking |
| Next-gen video | `org.dcp.examples.video.NextGenVideoExample` | Combines MP4 B/P GOPs and VVC intra frames with 1/8-rate temporal latents, blended refresh and film-grain side channel |
| Audio/radio | `org.dcp.examples.radio.NextGenRadioAudioExample` | Factorized + semantic-first multi-scale RVQ with progressive-hint layers and prefix reads, sinusoidal vocoder, APRS Base-91, FT8 CRC + LDPC(174,91), systematic LT fountain coding |
| Codec showcase | `org.dcp.examples.CodecShowcaseExample` | Compares canonical/adaptive Huffman, LZ/LZW, Brotli, Snappy, Zstandard, ANS/interleaved ANS, range, Tunstall, PPM, ACB, CTW, BPE |
| Teapot splat LOD | `org.dcp.examples.graphics.TeapotSplatLodExample` | Real teapot vertices as Gaussian splats with Morton clusters, child residuals and wavelet attribute atlas |
| Teapot graph | `org.dcp.examples.graphics.TeapotGraphCompressionExample` | Composable graph compression: teapot CSR adjacency + Morton vertex order + varint deltas + range coding |
| Splat fountain LOD | `org.dcp.examples.graphics.TeapotSplatFountainExample` | Teapot splat cluster parent proxies and position residuals as progressive fountain symbols, exact full recovery |
| Shared-dictionary telemetry | `org.dcp.examples.radio.SharedDictionaryTelemetryExample` | One shared baseline dictionary and sparse residual frames through RFC 9842 dcz/dcb framing |
| Event-camera Morton | `org.dcp.examples.graphics.EventCameraMortonExample` | Sparse event stream, Morton ordering prefix coherence, quadtree timestamp deltas and varint sizing |
| Tensor-train coordinate | `org.dcp.examples.learned.TensorTrainCoordinateExample` | INT4 group-wise quantized TT cores, packing and point queries by contraction |

Run one from Gradle:

```sh
./gradlew runExample -Pexample=org.dcp.examples.image.JpegEncodingExample
```

Public dataset fixtures used by the tests live in
`examples/src/test/resources/public/`; see the
[public fixtures README](examples/src/test/resources/public/README.md) for
sources and attribution.

## Build and test

Requirements: the Gradle wrapper runs directly on JDK 8-24. The library always
targets Java 8 bytecode, including when compiled with a newer JDK. CI tests JDK
8, 17, 21, 25 and 27 by running Gradle on JDK 17 and selecting the target JDK
via a Java toolchain (which also avoids Gradle's old-JVM deprecation notice).

```sh
./gradlew test                 # unit, codec, error, performance, example tests
./gradlew clean build          # library, tools and examples jars, sources, Javadoc, checks
./gradlew lint                 # license headers and spotless formatting
./gradlew format               # auto-format and add license headers
./gradlew buildDocsSite        # Javadoc for all source sets and the Pages site
./gradlew publishToMavenLocal  # install org.dcp:dcp-java, dcp-java-tools and dcp-java-examples
```

On Windows use `gradlew.bat`. To build with JDK 25 or newer, run Gradle with
JDK 17-24 and select the target JDK through a toolchain:

```sh
JAVA_HOME=/path/to/jdk-17 ./gradlew clean test build \
  -PjavaToolchainVersion=25 \
  -Porg.gradle.java.installations.paths=/path/to/jdk-25
```

## Documentation

| Document | Contents |
|---|---|
| [Developing DCP-Java](DEVELOP.md) | Architecture, repository layout, streaming model, symbols, examples, tests, CI/CD, release process, credits |
| [Online documentation and Javadoc](https://datacompressionprimitives.github.io/DCP-Java/) | Rendered README, developer guide, implementation status, examples, tools and API Javadoc on GitHub Pages |
| [Implementation status](IMPLEMENTATIONS.md) | Status of implemented primitives and codecs |
| [Examples guide](examples/README.md) | Example inventory, run commands and public dataset notes |
| [Tools Javadoc](https://datacompressionprimitives.github.io/DCP-Java/tools-api/) | Javadoc for documentation and build tooling |
| [Examples Javadoc](https://datacompressionprimitives.github.io/DCP-Java/examples-api/) | Javadoc for runnable examples |

## Contributing

Issues and pull requests are welcome. Please run `./gradlew lint test` before
submitting a change, add tests for new primitives or codecs, and keep new
codecs streaming through `BitInputStream`/`BitOutputStream`.

## License

Apache License 2.0. See the [license text](LICENSE.md).

Copyright (c) 2026 Karthik Kumar Viswanathan.
