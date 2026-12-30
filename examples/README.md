# DCP-Java examples

Runnable examples with both `main` entry points and JUnit tests live here.
The `examples` source set is compiled with the library and the example tests
run as part of the normal `./gradlew test` task.

## Inventory

| Example | Main | Test | Notes |
|---|---|---|---|
| DNA | `org.dcp.examples.dna.DnaCompressionExample` | `org.dcp.examples.dna.DnaCompressionTest` | Real TP53 fragment `NM_000546.6:1-500`; unique DNA symbols via `SymbolMultiton`/`SymbolIterator` |
| PNG decode | `org.dcp.examples.image.PngDecodingExample` | `org.dcp.examples.image.PngDecodingTest` | Supports non-interlaced 8-bit grayscale, RGB and RGBA PNG; validates CRC and all filters |
| JPEG encode | `org.dcp.examples.image.JpegEncodingExample` | `org.dcp.examples.image.JpegEncodingTest` | Baseline grayscale JPEG with DCT, quantization, standard Huffman tables and bit stuffing |
| JPEG 2000 encode | `org.dcp.examples.image.Jpeg2000Example` | `org.dcp.examples.image.Jpeg2000EncodingTest` | Simplified JPEG 2000-style grayscale codec using core 9/7 lifting DWT, ScalarQuantizer and range coding |
| LVQ image | `org.dcp.examples.image.LvqImageExample` | `org.dcp.examples.image.LvqImageTest` | MLL-style adaptive LVQ codebook and index stream |
| MP3 audio | `org.dcp.examples.audio.Mp3AudioExample` | `org.dcp.examples.audio.Mp3AudioTest` | Simplified MP3-style 576-sample granules: core WaveGenerator, DCT, ScalarQuantizer + adaptive range coding |
| MP4 video | `org.dcp.examples.video.Mp4BpFrameExample` | `org.dcp.examples.video.Mp4BpFrameTest` | I/B/P GOP with `MotionPredictor`, LZ/range residuals, display vs coding order |
| VVC video | `org.dcp.examples.video.VvcFrameExample` | `org.dcp.examples.video.VvcFrameEncodingTest` | Simplified VVC-style intra frame with quadtree, intra prediction, DCT quantization, range coding and deblocking |
| Next-gen video | `org.dcp.examples.video.NextGenVideoExample` | `org.dcp.examples.video.NextGenVideoExampleTest` | Combines MP4 B/P GOPs and VVC intra frames with 1/8-rate temporal latent conditioning, blended refresh and film-grain side channel |
| Audio/radio | `org.dcp.examples.radio.NextGenRadioAudioExample` | `org.dcp.examples.radio.NextGenRadioAudioExampleTest` | Factorized + semantic-first multi-scale RVQ with progressive-hint quality layers and prefix reads, sinusoidal vocoder frames, APRS Base-91, FT8 CRC + LDPC(174,91) and systematic LT fountain coding |
| Codec showcase | `org.dcp.examples.CodecShowcaseExample` | `org.dcp.examples.CodecCoverageTest`, `RealFormatFixturesTest` | Runs core and extended byte codecs on synthetic and public dataset payloads plus actual MP4/VVC/JPEG 2000 files |
| Teapot mesh | `org.dcp.examples.graphics.TeapotMeshCompressionExample` | `org.dcp.examples.graphics.TeapotMeshCompressionExampleTest` | Real Utah teapot OBJ vertex load, Morton ordering and frame-of-reference compression |
| Teapot splat LOD | `org.dcp.examples.graphics.TeapotSplatLodExample` | `org.dcp.examples.graphics.TeapotSplatLodExampleTest` | Real teapot vertices as Gaussian splats: Morton clusters, residual reconstruction and wavelet attribute atlas |
| Teapot graph | `org.dcp.examples.graphics.TeapotGraphCompressionExample` | `org.dcp.examples.graphics.TeapotGraphCompressionExampleTest` | Composable graph compression on real teapot faces: Morton vertex order, CSR adjacency, delta varints and range coding |
| Splat fountain LOD | `org.dcp.examples.graphics.TeapotSplatFountainExample` | `org.dcp.examples.graphics.TeapotSplatFountainExampleTest` | Teapot splat cluster parents and residuals as progressive fountain symbols; coarse parents then exact full recovery |
| Shared-dictionary telemetry | `org.dcp.examples.radio.SharedDictionaryTelemetryExample` | `org.dcp.examples.radio.SharedDictionaryTelemetryExampleTest` | One telemetry baseline dictionary plus sparse residual frames sent through RFC 9842 dcz/dcb framing |
| Event-camera Morton | `org.dcp.examples.graphics.EventCameraMortonExample` | `org.dcp.examples.graphics.EventCameraMortonExampleTest` | Sparse synthetic event stream, 3D Morton ordering, quadtree timestamp deltas and prefix coherence |
| Tensor-train coordinate | `org.dcp.examples.learned.TensorTrainCoordinateExample` | `org.dcp.examples.learned.TensorTrainCoordinateExampleTest` | Analytic 2D coordinate function stored as quantized TT cores, packed and queried by contraction |

## Run

```sh
./gradlew examplesClasses
./gradlew runExample -Pexample=org.dcp.examples.dna.DnaCompressionExample
./gradlew runExample -Pexample=org.dcp.examples.image.PngDecodingExample
./gradlew runExample -Pexample=org.dcp.examples.image.JpegEncodingExample
./gradlew runExample -Pexample=org.dcp.examples.image.Jpeg2000Example
./gradlew runExample -Pexample=org.dcp.examples.image.LvqImageExample
./gradlew runExample -Pexample=org.dcp.examples.audio.Mp3AudioExample
./gradlew runExample -Pexample=org.dcp.examples.video.Mp4BpFrameExample
./gradlew runExample -Pexample=org.dcp.examples.video.VvcFrameExample
./gradlew runExample -Pexample=org.dcp.examples.video.NextGenVideoExample
./gradlew runExample -Pexample=org.dcp.examples.radio.NextGenRadioAudioExample
./gradlew runExample -Pexample=org.dcp.examples.CodecShowcaseExample
./gradlew runExample -Pexample=org.dcp.examples.graphics.TeapotSplatLodExample
./gradlew runExample -Pexample=org.dcp.examples.graphics.TeapotGraphCompressionExample
./gradlew runExample -Pexample=org.dcp.examples.graphics.TeapotSplatFountainExample
./gradlew runExample -Pexample=org.dcp.examples.radio.SharedDictionaryTelemetryExample
./gradlew runExample -Pexample=org.dcp.examples.graphics.EventCameraMortonExample
./gradlew runExample -Pexample=org.dcp.examples.learned.TensorTrainCoordinateExample
```

On Windows use `gradlew.bat`.

## Public datasets

The tests include small fixtures under `src/test/resources/public/`:

- PNGSuite `basn2c08.png` from the libpng project.
- libjpeg-turbo `testorig.jpg`.
- Google Speech Commands v2 `bed.wav`.
- Actual MP4/H.264 (`90rotation.mp4`) and VVC/H.266 (`bbb_360p.vvc`) samples from the PhotoPrism sample media library.
- Actual OpenJPEG-generated JPEG 2000 codestream (`gray.j2k`).
- NCBI RefSeq TP53 transcript fragment `NM_000546.6:1-500` embedded in the DNA example.

See the [public fixtures README](src/test/resources/public/README.md) for URLs and attribution.

## Scope

These examples are realistic, testable demonstrations of DCP usage rather than
full replacements for production MP3/MP4/JPEG/PNG SDKs:

- JPEG encoding is baseline 8-bit grayscale and validated by decoding with
  `javax.imageio.ImageIO`; JPEG 2000 is a simplified wavelet-based example
  codec, not a full ISO 15444 codestream encoder.
- PNG decoding covers the common non-interlaced 8-bit color types 0, 2 and 6;
  DEFLATE uses `java.util.zip.Inflater`.
- MP3 encoding is a simplified MP3-style spectral frame pipeline using DCP
  `RangeCodec`, not a compliant MPEG Layer III bitstream encoder.
- VVC is a simplified intra-frame demonstration using DCP transform/quantization/intra prediction primitives, not an H.266/VVC bitstream implementation.
- MP4 B/P frames demonstrate GOP ordering, motion prediction and residual
  codecs, not an ISO BMFF/H.264/HEVC container encoder.
- Actual MP4/VVC/JPEG 2000 fixture tests validate real container/codestream signatures and roundtrip the real file bytes through DCP codecs; the format examples themselves remain simplified DCP pipelines.
- LVQ follows the adaptive codebook approach from the MLL project using DCP bit
  stream primitives.
