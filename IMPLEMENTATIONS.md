# Implementation

This document will provide a list of various primitives and links to their implementations. In many cases, you will find that the implementation does not exist. Please feel free to contribute to the project by submitting a pull request with your implementation.

### Bit I/O Library

| Feature | Implemented | Filename |
| ----------------------------: | :-----------: | ------------------------------------------------------------ |
| BitInputStream (read bits) | ✅ | [BitInputStream](src/main/java/org/dcp/io/BitInputStream.java) |
| BitOutputStream (write bits) | ✅ | [BitOutputStream](src/main/java/org/dcp/io/BitOutputStream.java) |

### Bits

| Feature | Implemented | Filename |
| ------------------------: | :-----------: | ------------------------------------------------------------------ |
| Bit | ✅ | [Bit](src/main/java/org/dcp/entities/bit/Bit.java) |
| BitBuffer | ✅ | [BitBuffer](src/main/java/org/dcp/entities/bit/BitBuffer.java) |
| BitStreamSerializable | ✅ | [BitStreamSerializable](src/main/java/org/dcp/entities/bit/BitStreamSerializable.java) |

### Primitives & Variable Length Code Primitives

| Primitive | Implemented | Filename |
| --------------------: | :-----------: | --------------------------------------------------------------------- |
| Integer | ✅ | [Integer](src/main/java/org/dcp/entities/primitives/Integer.java) |
| Unsigned Integer | ✅ | [UnsignedInteger](src/main/java/org/dcp/entities/primitives/UnsignedInteger.java) |
| Decimal | ✅ | [Decimal](src/main/java/org/dcp/entities/primitives/Decimal.java) |
| VarUnsignedInteger | ✅ | [VarUnsignedInteger](src/main/java/org/dcp/entities/primitives/VarUnsignedInteger.java) |
| UnaryInteger | ✅ | [UnaryInteger](src/main/java/org/dcp/entities/primitives/UnaryInteger.java) |
| Elias Coded Integer (Gamma, Delta, Omega) | ✅ | [EliasGammaInteger](src/main/java/org/dcp/entities/primitives/EliasGammaInteger.java), [EliasDeltaInteger](src/main/java/org/dcp/entities/primitives/EliasDeltaInteger.java), [EliasOmegaInteger](src/main/java/org/dcp/entities/primitives/EliasOmegaInteger.java) |
| Even Rodeh Coded Integer | ✅ | [EvenRodehInteger](src/main/java/org/dcp/entities/primitives/EvenRodehInteger.java) |
| Taboo Coded Integer | ✅ | [TabooInteger](src/main/java/org/dcp/entities/primitives/TabooInteger.java) |
| Levenstein Coded Integer | ✅ | [LevensteinInteger](src/main/java/org/dcp/entities/primitives/LevensteinInteger.java) |
| Comma Coded Integer | ✅ | [CommaInteger](src/main/java/org/dcp/entities/primitives/CommaInteger.java) |
| Escape Coded Integer | ✅ | [EscapeInteger](src/main/java/org/dcp/entities/primitives/EscapeInteger.java) |
| Golomb Coded Integer | ✅ | [GolombInteger](src/main/java/org/dcp/entities/primitives/GolombInteger.java) |
| Gamma Golomb Coded Integer | ✅ | [GammaGolombInteger](src/main/java/org/dcp/entities/primitives/GammaGolombInteger.java) |
| Exponential Golomb Coded Integer | ✅ | [ExponentialGolombInteger](src/main/java/org/dcp/entities/primitives/ExponentialGolombInteger.java) |
| Rice Coded Integer | ✅ | [RiceInteger](src/main/java/org/dcp/entities/primitives/RiceInteger.java) |
| Adaptive Rice Coded Integer | ✅ | [AdaptiveRiceInteger](src/main/java/org/dcp/entities/primitives/AdaptiveRiceInteger.java) |
| Fibonacci Coded Integer | ✅ | [FibonacciInteger](src/main/java/org/dcp/entities/primitives/FibonacciInteger.java) |
| Boldi Vigna Zeta Coded Integer | ✅ | [BoldiVignaInteger](src/main/java/org/dcp/entities/primitives/BoldiVignaInteger.java) |

### Large Integer Primitives

| Primitive | Implemented | Filename |
| --------------------: | :-----------: | -------------- |
| Big Unsigned Integer | ✅ | [BigUnsignedInteger](src/main/java/org/dcp/entities/primitives/BigUnsignedInteger.java) |
| Big Integer | ✅ | [BigInteger](src/main/java/org/dcp/entities/primitives/BigInteger.java) |
| Big Decimal | ✅ | [BigDecimal](src/main/java/org/dcp/entities/primitives/BigDecimal.java) |

### Array Primitives

| Primitive | Implemented | Filename |
| -------------: | :-----------: | -------------- |
| Array | ✅ | [Array](src/main/java/org/dcp/entities/array/Array.java) |
| Indexed Array | ✅ | [IndexedArray](src/main/java/org/dcp/entities/array/IndexedArray.java) |
| Sparse Array | ✅ | [SparseArray](src/main/java/org/dcp/entities/array/SparseArray.java) |

### Symbol Primitives

| Primitive | Implemented | Filename |
| ----------------------: | :-----------: | -------------------------------------------------------- |
| Smaz Coded String | ✅ | [SmazCodec](src/main/java/org/dcp/entities/codes/SmazCodec.java) |
| Varicode String | ✅ | [VaricodeCodec](src/main/java/org/dcp/entities/codes/VaricodeCodec.java) |
| Morse Coded String | ✅ | [MorseCodec](src/main/java/org/dcp/entities/codes/MorseCodec.java) |
| Variable Name Coded String | ✅ | [VariableNameCodec](src/main/java/org/dcp/entities/codes/VariableNameCodec.java) |
| Symbol Table | ✅ | [SymbolTable](src/main/java/org/dcp/entities/symbol/SymbolTable.java) |
| Generic Trie | ✅ | [Trie](src/main/java/org/dcp/entities/symbol/Trie.java), [StringTrie](src/main/java/org/dcp/entities/symbol/StringTrie.java) |

### Object Primitives

| Primitive | Implemented | Filename |
| ------------: | :-----------: | -------------- |
| Map SerDe | ✅ | [MapSerDe](src/main/java/org/dcp/entities/object/MapSerDe.java) |
| Object SerDe | ✅ | [ObjectSerDe](src/main/java/org/dcp/entities/object/ObjectSerDe.java) |

### Statistical and Adaptive Encoding

| Feature | Implemented | Filename |
| ----------------------------------- | :-----------: | -------------- |
| Shannon Fano Coding and SerDe | ✅ | [ShannonFanoCodec](src/main/java/org/dcp/entities/codes/ShannonFanoCodec.java) |
| Tunstall Coding and SerDe | ✅ | [TunstallCodec](src/main/java/org/dcp/entities/codes/TunstallCodec.java) |
| Huffman Tree Coding and SerDe | ✅ | [HuffmanCodec](src/main/java/org/dcp/entities/codes/HuffmanCodec.java) |
| Arithmetic Encoding and SerDe | ✅ | [ArithmeticCodec](src/main/java/org/dcp/entities/codes/ArithmeticCodec.java) |
| ANS Encoding and SerDe | ✅ | [AnsCodec](src/main/java/org/dcp/entities/codes/AnsCodec.java) |
| Start-Stop Encoding and SerDe | ✅ | [StartStopInteger](src/main/java/org/dcp/entities/primitives/StartStopInteger.java) |
| Delta Encoding and SerDe | ✅ | [DeltaCodec](src/main/java/org/dcp/entities/codes/DeltaCodec.java) |
| Range Encoding and SerDe | ✅ | [RangeCodec](src/main/java/org/dcp/entities/codes/RangeCodec.java) |
| Roaring Bitmaps and SerDe | ✅ | [RoaringBitmap](src/main/java/org/dcp/entities/codes/RoaringBitmap.java) |

### Contextual Encoding

| Feature | Implemented | Filename |
| ----------------------------------- | :-----------: | -------------- |
| CABAC and SerDe | ✅ | [CabacCodec](src/main/java/org/dcp/entities/codes/CabacCodec.java) |
| BWT and SerDe (Regular, SuffixTree) | ✅ | [BurrowsWheelerCodec](src/main/java/org/dcp/entities/codes/BurrowsWheelerCodec.java) (Regular) |
| ACB and SerDe | ✅ | [AcbCodec](src/main/java/org/dcp/entities/codes/AcbCodec.java) |
| DMC and SerDe | ✅ | [DmcCodec](src/main/java/org/dcp/entities/codes/DmcCodec.java) |
| CTW and SerDe | ✅ | [CtwCodec](src/main/java/org/dcp/entities/codes/CtwCodec.java) |
| PPM and SerDe | ✅ | [PpmCodec](src/main/java/org/dcp/entities/codes/PpmCodec.java) |
| RLE and SerDe | ✅ | [RunLengthCodec](src/main/java/org/dcp/entities/codes/RunLengthCodec.java) |
| MTF and SerDe | ✅ | [MoveToFrontCodec](src/main/java/org/dcp/entities/codes/MoveToFrontCodec.java) |

### Dictionary Encoding

| Feature | Implemented | Filename |
| ----------------------------: | :-----------: | -------------- |
| Byte Pair Encoding and SerDe | ✅ | [BpeCodec](src/main/java/org/dcp/entities/codes/BpeCodec.java) |
| N-Gram Coding and SerDe | ✅ | [NgramCodec](src/main/java/org/dcp/entities/codes/NgramCodec.java) |
| LZW Encoding and SerDe | ✅ | [LzwCodec](src/main/java/org/dcp/entities/codes/LzwCodec.java) |
| LZ Encoding and SerDe | ✅ | [LzCodec](src/main/java/org/dcp/entities/codes/LzCodec.java) |
| Discrete Wavelet Transform (Haar/5-3/9-7) | ✅ | [DiscreteWaveletTransform](src/main/java/org/dcp/entities/signal/DiscreteWaveletTransform.java) |
| Modified DCT (MDCT) | ✅ | [ModifiedDiscreteCosineTransform](src/main/java/org/dcp/entities/signal/ModifiedDiscreteCosineTransform.java) |
| Time-Series Codec (Delta-of-Delta / XOR Doubles) | ✅ | [TimeSeriesCodec](src/main/java/org/dcp/entities/specialized/TimeSeriesCodec.java) |
| Rank/Select and Wavelet Tree | ✅ | [RankSelectBitVector](src/main/java/org/dcp/entities/succinct/RankSelectBitVector.java), [WaveletTree](src/main/java/org/dcp/entities/succinct/WaveletTree.java) |
| Learned Latent Compression Interface | ✅ | [LatentResidualCodec](src/main/java/org/dcp/entities/entropy/LatentResidualCodec.java), [LatentHyperprior](src/main/java/org/dcp/entities/entropy/LatentHyperprior.java), [LaplaceLatentEntropyModel](src/main/java/org/dcp/entities/entropy/LaplaceLatentEntropyModel.java) |
| LZ77 Match Finder (hash chains) | ✅ | [Lz77MatchFinder](src/main/java/org/dcp/entities/codes/Lz77MatchFinder.java) |
| ZStandard and SerDe | ✅ | [ZstandardCodec](src/main/java/org/dcp/entities/codes/ZstandardCodec.java) |
| Snappy Encoding and SerDe | ✅ | [SnappyCodec](src/main/java/org/dcp/entities/codes/SnappyCodec.java) |
| Brotli and SerDe | ✅ | [BrotliCodec](src/main/java/org/dcp/entities/codes/BrotliCodec.java) |

### Iterators

| Feature | Implemented | Filename |
| --------------------: | :-----------: | -------------- |
| ZigZag Iterator | ✅ | [ZigZagIterator](src/main/java/org/dcp/entities/iterator/ZigZagIterator.java) |
| Slurm Iterator | ✅ | [SlurmIterator](src/main/java/org/dcp/entities/iterator/SlurmIterator.java) |
| Interleaving Iterator | ✅ | [InterleavingIterator](src/main/java/org/dcp/entities/iterator/InterleavingIterator.java) |

### Lossy Encoding

| Feature | Implemented | Filename |
| ------------------------------------: | :-----------: | -------------- |
| Dimensional Sampler and SerDe | ✅ | [DimensionalSampler](src/main/java/org/dcp/entities/lossy/DimensionalSampler.java) |
| Eigenvalue Sampler and SerDe | ✅ | [EigenvalueSampler](src/main/java/org/dcp/entities/lossy/EigenvalueSampler.java) |
| HyperLogLog Sampler and SerDe | ✅ | [HyperLogLog](src/main/java/org/dcp/entities/lossy/HyperLogLog.java) |
| Dynamic Range Transformer and SerDe | ✅ | [DynamicRangeTransformer](src/main/java/org/dcp/entities/lossy/DynamicRangeTransformer.java) |
| Differencial Transformer and SerDe | ✅ | [DifferentialTransformer](src/main/java/org/dcp/entities/lossy/DifferentialTransformer.java) |
| Exponential Range Transformer and SerDe | ✅ | [ExponentialRangeTransformer](src/main/java/org/dcp/entities/lossy/ExponentialRangeTransformer.java) |
| Clustering Transformer and SerDe | ✅ | [ClusteringTransformer](src/main/java/org/dcp/entities/lossy/ClusteringTransformer.java) |
| Banding Transformer and SerDe | ✅ | [BandingTransformer](src/main/java/org/dcp/entities/lossy/BandingTransformer.java) |
| Scalar Quantizer and SerDe | ✅ | [ScalarQuantizer](src/main/java/org/dcp/entities/lossy/ScalarQuantizer.java) |
| Vector Quantizer and SerDe | ✅ | [VectorQuantizer](src/main/java/org/dcp/entities/lossy/VectorQuantizer.java) |
| Fractal Transformer and SerDe | ✅ | [FractalTransformer](src/main/java/org/dcp/entities/lossy/FractalTransformer.java) |
| Periodic Wave Transformers and SerDe | ✅ | [PeriodicWaveTransformer](src/main/java/org/dcp/entities/lossy/PeriodicWaveTransformer.java) |
| Polynomial Equation Quantizer and SerDe | ✅ | [PolynomialEquationQuantizer](src/main/java/org/dcp/entities/lossy/PolynomialEquationQuantizer.java) |
| Bloom Filter Quantizer and SerDe | ✅ | [BloomFilterQuantizer](src/main/java/org/dcp/entities/lossy/BloomFilterQuantizer.java) |
| Regression / Learning Transformer and SerDe | ✅ | [RegressionTransformer](src/main/java/org/dcp/entities/lossy/RegressionTransformer.java) |

### Specialized Data Encoding

| Feature | Implemented | Filename |
| ----------------------------------------: | :-----------: | -------------- |
| Color Format Convertor | ✅ | [ColorFormatConvertor](src/main/java/org/dcp/entities/specialized/ColorFormatConvertor.java) |
| Wave Generator | ✅ | [WaveGenerator](src/main/java/org/dcp/entities/specialized/WaveGenerator.java) |
| Motion Predictor | ✅ | [MotionPredictor](src/main/java/org/dcp/entities/specialized/MotionPredictor.java) |
| Background Value Finder | ✅ | [BackgroundValueFinder](src/main/java/org/dcp/entities/specialized/BackgroundValueFinder.java) |
| Shape Binner | ✅ | [ShapeBinner](src/main/java/org/dcp/entities/specialized/ShapeBinner.java) |
| Stream Delta Encoder | ✅ | [StreamDeltaEncoder](src/main/java/org/dcp/entities/codes/StreamDeltaEncoder.java) |
| FFT / DCT Signal Math | ✅ | [FastFourierTransform](src/main/java/org/dcp/entities/signal/FastFourierTransform.java), [DiscreteCosineTransform](src/main/java/org/dcp/entities/signal/DiscreteCosineTransform.java) |
| Predictive Filtering (None/Sub/Up/Average/Paeth) | ✅ | [PredictiveFilter](src/main/java/org/dcp/entities/specialized/PredictiveFilter.java) |
| Canonical Huffman Encoding and SerDe | ✅ | [CanonicalHuffmanCodec](src/main/java/org/dcp/entities/codes/CanonicalHuffmanCodec.java), [CanonicalHuffman](src/main/java/org/dcp/entities/codes/CanonicalHuffman.java) |
| Walsh-Hadamard Transform | ✅ | [HadamardTransform](src/main/java/org/dcp/entities/signal/HadamardTransform.java) |
| Rolling Hash and Content-Defined Chunking | ✅ | [RollingHash](src/main/java/org/dcp/entities/specialized/RollingHash.java), [ContentDefinedChunker](src/main/java/org/dcp/entities/specialized/ContentDefinedChunker.java) |
| Perceptual Weights and Masking Hooks | ✅ | [PerceptualWeights](src/main/java/org/dcp/entities/specialized/PerceptualWeights.java) |
| Adaptive Huffman Encoding and SerDe | ✅ | [AdaptiveHuffmanCodec](src/main/java/org/dcp/entities/codes/AdaptiveHuffmanCodec.java) |
| Interleaved rANS Encoding and SerDe | ✅ | [InterleavedAnsCodec](src/main/java/org/dcp/entities/codes/InterleavedAnsCodec.java) |
| Integer Lifting Wavelet Variants | ✅ | [DiscreteWaveletTransform](src/main/java/org/dcp/entities/signal/DiscreteWaveletTransform.java) |
| Quadtree Partitioning | ✅ | [Quadtree](src/main/java/org/dcp/entities/specialized/Quadtree.java) |
| Intra Prediction | ✅ | [IntraPredictor](src/main/java/org/dcp/entities/specialized/IntraPredictor.java) |
| Deblocking Loop Filter | ✅ | [LoopFilter](src/main/java/org/dcp/entities/specialized/LoopFilter.java) |
| Frame-of-Reference + Bit Packing | ✅ | [FrameOfReference](src/main/java/org/dcp/entities/codes/FrameOfReference.java) |
| Byte Stream Split (32/64-bit) | ✅ | [ByteStreamSplit](src/main/java/org/dcp/entities/codes/ByteStreamSplit.java) |
| FSST Static Symbol Table | ✅ | [FsstCodec](src/main/java/org/dcp/entities/codes/FsstCodec.java) |
| ALP Lossless Float Compression | ✅ | [AlpCodec](src/main/java/org/dcp/entities/codes/AlpCodec.java) |
| Base-128 Varint | ✅ | [Base128Varint](src/main/java/org/dcp/entities/primitives/Base128Varint.java) |

### Composable Foundations, Containers and Integrity

| Feature | Implemented | Filename |
| -------------------------------: | :-----------: | ----------------------------------------------------------------- |
| Invertible Bit-Stream Transform | ✅ | [BitStreamTransform](src/main/java/org/dcp/entities/transform/BitStreamTransform.java) |
| Transform + Codec Composition | ✅ | [ChainedBitStreamCodec](src/main/java/org/dcp/entities/transform/ChainedBitStreamCodec.java) |
| Progressive Decoder Hint | ✅ | [ProgressiveHint](src/main/java/org/dcp/entities/bit/ProgressiveHint.java) |
| Seekable Independent Chunks | ✅ | [SeekableChunkCodec](src/main/java/org/dcp/entities/bit/SeekableChunkCodec.java) |
| Configurable CRC (including FT8 0x6757) | ✅ | [Crc](src/main/java/org/dcp/entities/integrity/Crc.java) |
| SHA-256 Digest Helpers | ✅ | [Sha256](src/main/java/org/dcp/entities/integrity/Sha256.java) |
| Buffering Codec Marker | ✅ | [BufferingBitStreamCodec](src/main/java/org/dcp/entities/bit/BufferingBitStreamCodec.java) |
| Tabled ANS (tANS) Codec | ✅ | [TansCodec](src/main/java/org/dcp/entities/codes/TansCodec.java) |
| Transform Graph DAG Framing | ✅ | [TransformGraphCodec](src/main/java/org/dcp/entities/transform/TransformGraphCodec.java) |
| Compressed-Domain Query Helpers | ✅ | [CompressedQuerySupport](src/main/java/org/dcp/entities/succinct/CompressedQuerySupport.java) |
| RFC 9842 dcb Shared Dictionary Framing | ✅ | [DcbCodec](src/main/java/org/dcp/entities/codes/DcbCodec.java), [SharedDictionaryHint](src/main/java/org/dcp/entities/codes/SharedDictionaryHint.java) |
| RFC 9842 dcz Shared Dictionary Framing | ✅ | [DczCodec](src/main/java/org/dcp/entities/codes/DczCodec.java) |
| Use-As-Dictionary / Available-Dictionary Helpers | ✅ | [DictionaryTransportSupport](src/main/java/org/dcp/entities/codes/DictionaryTransportSupport.java) |
| Group-Wise INT4/INT3/NF4 Quantization + Outliers | ✅ | [GroupWiseQuantizer](src/main/java/org/dcp/entities/lossy/GroupWiseQuantizer.java) |
| Token Arithmetic Coding (caller distributions) | ✅ | [TokenArithmeticCodec](src/main/java/org/dcp/entities/codes/TokenArithmeticCodec.java) |
| Error-Bounded Orthogonal Block Float Compression | ✅ | [OrthogonalBlockFloatCodec](src/main/java/org/dcp/entities/lossy/OrthogonalBlockFloatCodec.java) |
| Seeded Sparse-Sign JL Sketching | ✅ | [JohnsonLindenstraussSketch](src/main/java/org/dcp/entities/lossy/JohnsonLindenstraussSketch.java) |
| KV-Cache Delta Coding + Channel Outliers | ✅ | [KvCacheDeltaCodec](src/main/java/org/dcp/entities/lossy/KvCacheDeltaCodec.java) |
| Matryoshka Ordered-Prefix Vector Quantization | ✅ | [MatryoshkaVectorQuantizer](src/main/java/org/dcp/entities/lossy/MatryoshkaVectorQuantizer.java) |
| Top-K Sparse Delta + Error Feedback | ✅ | [TopKSparseDeltaCodec](src/main/java/org/dcp/entities/lossy/TopKSparseDeltaCodec.java) |
| Symplectic Particle Integrator | ✅ | [SymplecticIntegrator](src/main/java/org/dcp/entities/specialized/SymplecticIntegrator.java) |
| Event-Camera Quadtree + Timestamp Deltas | ✅ | [EventCameraQuadtree](src/main/java/org/dcp/entities/specialized/EventCameraQuadtree.java) |
| Tensor-Train / MPS Core Packing | ✅ | [TensorTrainPacking](src/main/java/org/dcp/entities/lossy/TensorTrainPacking.java) |
| SIREN Coordinate Demo | ✅ | [SirenCoordinateExample](examples/src/main/java/org/dcp/examples/learned/SirenCoordinateExample.java) |
| Gaussian Splat Morton LOD + Residuals | ✅ | [GaussianSplatLod](src/main/java/org/dcp/entities/graphics/GaussianSplatLod.java) |
| Quaternion Slerp Spline | ✅ | [QuaternionSpline](src/main/java/org/dcp/entities/graphics/QuaternionSpline.java) |
| Error-Bounded Keyframe Decimation | ✅ | [KeyframeDecimator](src/main/java/org/dcp/entities/specialized/KeyframeDecimator.java) |
| Blendshape Mutual-Exclusion Bitmasks | ✅ | [BlendshapeMask](src/main/java/org/dcp/entities/graphics/BlendshapeMask.java) |
| Motion-Matching Feature Index | ✅ | [MotionMatchingIndex](src/main/java/org/dcp/entities/graphics/MotionMatchingIndex.java) |
| Spherical-Harmonic Lightmap Probe | ✅ | [SphericalHarmonicProbe](src/main/java/org/dcp/entities/graphics/SphericalHarmonicProbe.java) |
| XOR Rollback State Deltas | ✅ | [XorRollbackDelta](src/main/java/org/dcp/entities/specialized/XorRollbackDelta.java) |
| 3D Morton Ordering | ✅ | [Morton3D](src/main/java/org/dcp/entities/graphics/Morton3D.java) |
| Smallest-Three Quaternion Packing + Stage | ✅ | [SmallestThreeQuaternion](src/main/java/org/dcp/entities/graphics/SmallestThreeQuaternion.java), [SmallestThreeQuaternionTransform](src/main/java/org/dcp/entities/graphics/SmallestThreeQuaternionTransform.java) |
| Octahedral Unit-Normal Packing + Stage | ✅ | [OctahedralNormal](src/main/java/org/dcp/entities/graphics/OctahedralNormal.java), [OctahedralNormalTransform](src/main/java/org/dcp/entities/graphics/OctahedralNormalTransform.java) |
| Real-World 3D Mesh Example (Utah Teapot) | ✅ | [TeapotMeshCompressionExample](examples/src/main/java/org/dcp/examples/graphics/TeapotMeshCompressionExample.java) |
| Splat Attribute Atlas + Wavelet | ✅ | [SplatAttributeAtlas](src/main/java/org/dcp/entities/graphics/SplatAttributeAtlas.java) |
| Meshlet Cluster Page (Local Indices) | ✅ | [MeshletClusterPage](src/main/java/org/dcp/entities/graphics/MeshletClusterPage.java) |
| Texture Endpoint/Selector Transcoding | ✅ | [TextureBlockTranscoder](src/main/java/org/dcp/entities/graphics/TextureBlockTranscoder.java) |
| Virtual Texture Mip Deltas | ✅ | [VirtualTextureMipDelta](src/main/java/org/dcp/entities/graphics/VirtualTextureMipDelta.java) |
| Pose-Space Deformation Matrices | ✅ | [PoseSpaceDeformation](src/main/java/org/dcp/entities/graphics/PoseSpaceDeformation.java) |
| 1/8-Rate Latent Temporal Conditioning | ✅ | [LatentTemporalConditioner](src/main/java/org/dcp/entities/video/LatentTemporalConditioner.java) |
| Film-Grain Side Channel | ✅ | [FilmGrainSideChannel](src/main/java/org/dcp/entities/video/FilmGrainSideChannel.java) |
| L2-Normalized Factorized RVQ | ✅ | [FactorizedRvq](src/main/java/org/dcp/entities/audio/FactorizedRvq.java) |
| APRS Base-91 | ✅ | [AprsBase91](src/main/java/org/dcp/entities/radio/AprsBase91.java) |
| FT8 77-bit Payload + CRC-14 Framing | ✅ | [Ft8CrcFrame](src/main/java/org/dcp/entities/radio/Ft8CrcFrame.java) |
| Next-Gen Video Example | Yes | [NextGenVideoExample](examples/src/main/java/org/dcp/examples/video/NextGenVideoExample.java) |
| Teapot Splat LOD Example | Yes | [TeapotSplatLodExample](examples/src/main/java/org/dcp/examples/graphics/TeapotSplatLodExample.java) |
| Audio/Radio Example | Yes | [NextGenRadioAudioExample](examples/src/main/java/org/dcp/examples/radio/NextGenRadioAudioExample.java) |
| FT8/FT4 LDPC(174,91) Parity + Verification | Yes | [Ft8Ldpc](src/main/java/org/dcp/entities/radio/Ft8Ldpc.java) |
| Sinusoidal Vocoder Frame Coding | Yes | [SinusoidalVocoder](src/main/java/org/dcp/entities/audio/SinusoidalVocoder.java) |
| Semantic-First Multi-Scale Audio RVQ + ProgressiveHint | Yes | [SemanticAudioRvq](src/main/java/org/dcp/entities/audio/SemanticAudioRvq.java) |
| LT/Raptor XOR Fountain Coding + StreamCodec Hint | Yes | [XorFountainCodec](src/main/java/org/dcp/entities/radio/XorFountainCodec.java) |
| Teapot Graph Compression Example | Yes | [TeapotGraphCompressionExample](examples/src/main/java/org/dcp/examples/graphics/TeapotGraphCompressionExample.java) |
| Splat Fountain LOD Example | Yes | [TeapotSplatFountainExample](examples/src/main/java/org/dcp/examples/graphics/TeapotSplatFountainExample.java) |
| Shared-Dictionary Telemetry Example | Yes | [SharedDictionaryTelemetryExample](examples/src/main/java/org/dcp/examples/radio/SharedDictionaryTelemetryExample.java) |
| Event-Camera Morton Example | Yes | [EventCameraMortonExample](examples/src/main/java/org/dcp/examples/graphics/EventCameraMortonExample.java) |
| Tensor-Train Coordinate Example | Yes | [TensorTrainCoordinateExample](examples/src/main/java/org/dcp/examples/learned/TensorTrainCoordinateExample.java) |
