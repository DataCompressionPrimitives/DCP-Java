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

BitStreamCodec<Integer> codec = new HuffmanCodec();
byte[] input = "compression primitives".getBytes(java.nio.charset.StandardCharsets.UTF_8);

ByteArrayBitOutputStream encoded = new ByteArrayBitOutputStream();
codec.encodeTo(encoded, new ByteArrayBitInputStream(input), input.length);
encoded.flushBits();
byte[] compressed = encoded.toByteArray();

ByteArrayBitOutputStream decoded = new ByteArrayBitOutputStream();
codec.decodeFrom(new ByteArrayBitInputStream(compressed), decoded, input.length);
decoded.flushBits();
byte[] restored = decoded.toByteArray();
```

The `Integer` hint is the number of bytes to encode and, for `decodeFrom`, the
number of decoded bytes to produce. Other codec families can define their own
hint type.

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
| Signal math and time series | `FastFourierTransform`, `DiscreteCosineTransform`, `DiscreteWaveletTransform` (Haar/5-3/9-7 lifting), `ModifiedDiscreteCosineTransform`, `TimeSeriesCodec` (delta-of-delta, Gorilla XOR doubles) |
| Signal math and filters | `FastFourierTransform`, `DiscreteCosineTransform` (1D/2D), `DiscreteWaveletTransform` (float/int Haar/5-3/9-7), `ModifiedDiscreteCosineTransform` (direct + FFT fast path), `HadamardTransform`, scalar/vector quantization, `PredictiveFilter`, `PerceptualWeights`, `WaveGenerator` |
| Video primitives | `Quadtree`, `IntraPredictor`, `MotionPredictor`, `LoopFilter` |
| Deduplication primitives | `RollingHash`, `ContentDefinedChunker` |
| Columnar/analytical primitives | `FrameOfReference` (FOR + bit-packing), `ByteStreamSplit` (32/64-bit BSS), `AlpCodec` (lossless float/double), `FsstCodec` (static substring dictionary) |
| Succinct structures | `RankSelectBitVector`, `WaveletTree` |
| Learned compression | `LatentHyperprior`, `LatentEntropyModel`, `LaplaceLatentEntropyModel`, `LatentResidualCodec` |
| Symbol codecs | Morse, Varicode, Smaz, VariableName, DNA-style `SymbolSequenceCodec`, generic `Trie<T>` and string `StringTrie` |
| Lossy primitives | Banding, clustering, vector/scalar quantizers, PCA-style sampling, LVQ example, Bloom filter, HyperLogLog |
| Examples | DNA symbols, PNG decoding, baseline JPEG encoding, LVQ images, MP3-style audio, MP4-style I/P/B frames |

See the [implementation status table](IMPLEMENTATIONS.md) for the full list.

## Use from another project

Published artifacts use group `org.dcp`: the library artifact `dcp-java` and
the documentation tool artifact `dcp-java-tools` share the release version
(`1.3.0` for the current release). Releases are published to GitHub Packages
and attached to GitHub Releases as `dcp-java-<version>.jar` and
`dcp-java-tools-<version>.jar`, plus sources and Javadoc jars for both.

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
    implementation("org.dcp:dcp-java:1.3.0")
}
```

Kotlin DSL:

```kotlin
repositories {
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
    implementation("org.dcp:dcp-java:1.3.0")
}
```

### Maven

Verified with Maven 3.9.9 against GitHub Packages (`org.dcp:dcp-java:1.3.0`). Add the GitHub Packages repository to `pom.xml`:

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
    <version>1.3.0</version>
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
  <dependency org="org.dcp" name="dcp-java" rev="1.3.0"/>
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
libraryDependencies += "org.dcp" % "dcp-java" % "1.3.0"
```

### Clojure (Leiningen / deps.edn)

Leiningen `project.clj`:

```clojure
:repositories [["github" {:url "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"
                          :username :env/GITHUB_ACTOR
                          :password :env/GITHUB_TOKEN}]]
:dependencies [[org.dcp/dcp-java "1.3.0"]]
```

Clojure CLI `deps.edn` (uses `~/.m2/settings.xml` GitHub credentials):

```clojure
{:mvn/repos {"github" {:url "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"}}
 :deps {org.dcp/dcp-java {:mvn/version "1.3.0"}}}
```

### Groovy Grape

```groovy
@Grapes([
  @GrabResolver(name = "github",
      root = "https://maven.pkg.github.com/DataCompressionPrimitives/DCP-Java"),
  @Grab("org.dcp:dcp-java:1.3.0")
])
```

### Direct jar

Download `dcp-java-<version>.jar` from the
[GitHub Releases page](https://github.com/DataCompressionPrimitives/DCP-Java/releases)
and put it on the classpath:

```sh
javac -cp dcp-java-1.3.0.jar MyApp.java
java -cp .:dcp-java-1.3.0.jar MyApp
```

On Windows use `;` instead of `:` in the classpath.

### Local publishing

Build and install into the local Maven repository without any remote account:

```sh
./gradlew publishToMavenLocal
```

Then consume `org.dcp:dcp-java:1.3.0` from `~/.m2/repository` as usual.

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
- `encodeTo` never requires the input to be buffered by the caller. Some
  codecs that need a frequency table internally buffer the hinted input, while
  decode paths stream output.
- Byte codecs use an `Integer` hint: input byte count for encoding and decoded
  byte count for decoding. Self-describing formats such as Zstandard frames can
  ignore or validate the decode hint.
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
codec.writeTo(out, new SymbolIterator<>(DNASymbol.alphabet(), dnaKeys));
```

The DNA example compresses a real 500-base TP53 transcript fragment
(`NM_000546.6:1-500`) from 500 bases to 157 bytes and reconstructs it exactly.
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
| Codec showcase | `org.dcp.examples.CodecShowcaseExample` | Compares canonical/adaptive Huffman, LZ/LZW, Brotli, Snappy, Zstandard, ANS/interleaved ANS, range, Tunstall, PPM, ACB, CTW, BPE |

Run one from Gradle:

```sh
./gradlew runExample -Pexample=org.dcp.examples.image.JpegEncodingExample
```

Public dataset fixtures used by the tests live in
`examples/src/test/resources/public/`; see the
[public fixtures README](examples/src/test/resources/public/README.md) for
sources and attribution.

## Build and test

Requirements: JDK 8+ and the Gradle wrapper. The library is compiled for Java
8 bytecode. JDK 25 and newer are tested through Gradle Java toolchains while
Gradle itself runs on JDK 17.

```sh
./gradlew test                 # unit, codec, error, performance, example tests
./gradlew clean build          # library and tools jars, sources, Javadoc, checks
./gradlew lint                 # license headers and spotless formatting
./gradlew format               # auto-format and add license headers
./gradlew buildDocsSite        # Javadoc for all source sets and the Pages site
./gradlew publishToMavenLocal  # install org.dcp:dcp-java and dcp-java-tools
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
