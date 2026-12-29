# Implementation

This document will provide a list of various primitives and links to their implementations. In many cases, you will find that the implementation does not exist. Please feel free to contribute to the project by submitting a pull request with your implementation.

### Bit I/O Library

| Feature                      | Implemented | Filename                                              | Example (if not implemented) |
|----------------------------:|:-----------:|------------------------------------------------------------|:-----------------------------|
| BitInputStream (read bits)   | ✅          | [BitInputStream](src/main/java/org/dcp/io/BitInputStream.java)               | X |
| BitOutputStream (write bits) | ✅          | [BitOutputStream](src/main/java/org/dcp/io/BitOutputStream.java)              | X |

### Bits

| Feature                  | Implemented | Filename                                                    | Example (if not implemented) |
|------------------------:|:-----------:|------------------------------------------------------------------|:-----------------------------|
| Bit                      | ✅          | [Bit](src/main/java/org/dcp/entities/bit/Bit.java)                      | X |
| BitBuffer                | ✅          | [BitBuffer](src/main/java/org/dcp/entities/bit/BitBuffer.java)                | X |
| BitStreamSerializable    | ✅          | [BitStreamSerializable](src/main/java/org/dcp/entities/bit/BitStreamSerializable.java)    | X |

### Primitives & Variable Length Code Primitives

| Primitive            | Implemented | Filename                                                        | Example (if not implemented) |
|--------------------:|:-----------:|---------------------------------------------------------------------|:-----------------------------|
| Integer              | ✅          | [Integer](src/main/java/org/dcp/entities/primitives/Integer.java)               | X |
| Unsigned Integer     | ✅          | [UnsignedInteger](src/main/java/org/dcp/entities/primitives/UnsignedInteger.java)       | X |
| Decimal              | ✅          | [Decimal](src/main/java/org/dcp/entities/primitives/Decimal.java)               | X |
| VarUnsignedInteger   | ✅          | [VarUnsignedInteger](src/main/java/org/dcp/entities/primitives/VarUnsignedInteger.java)    | X |
| UnaryInteger         | ✅          | [UnaryInteger](src/main/java/org/dcp/entities/primitives/UnaryInteger.java)          | X |
| Elias Coded Integer (Gamma, Delta, Omega) | ✅ | [EliasGammaInteger](src/main/java/org/dcp/entities/primitives/EliasGammaInteger.java), [EliasDeltaInteger](src/main/java/org/dcp/entities/primitives/EliasDeltaInteger.java), [EliasOmegaInteger](src/main/java/org/dcp/entities/primitives/EliasOmegaInteger.java) | X |
| Even Rodeh Coded Integer | ✅ | [EvenRodehInteger](src/main/java/org/dcp/entities/primitives/EvenRodehInteger.java) | X |
| Taboo Coded Integer | ✅ | [TabooInteger](src/main/java/org/dcp/entities/primitives/TabooInteger.java) | X |
| Levenstein Coded Integer | ✅ | [LevensteinInteger](src/main/java/org/dcp/entities/primitives/LevensteinInteger.java) | X |
| Comma Coded Integer | ✅ | [CommaInteger](src/main/java/org/dcp/entities/primitives/CommaInteger.java) | X |
| Escape Coded Integer | ✅ | [EscapeInteger](src/main/java/org/dcp/entities/primitives/EscapeInteger.java) | X |
| Golomb Coded Integer | ✅ | [GolombInteger](src/main/java/org/dcp/entities/primitives/GolombInteger.java) | X |
| Gamma Golomb Coded Integer | ✅ | [GammaGolombInteger](src/main/java/org/dcp/entities/primitives/GammaGolombInteger.java) | X |
| Exponential Golomb Coded Integer | ✅ | [ExponentialGolombInteger](src/main/java/org/dcp/entities/primitives/ExponentialGolombInteger.java) | X |
| Rice Coded Integer | ✅ | [RiceInteger](src/main/java/org/dcp/entities/primitives/RiceInteger.java) | X |
| Adaptive Rice Coded Integer | ✅ | [AdaptiveRiceInteger](src/main/java/org/dcp/entities/primitives/AdaptiveRiceInteger.java) | X |
| Fibonacci Coded Integer | ✅ | [FibonacciInteger](src/main/java/org/dcp/entities/primitives/FibonacciInteger.java) | X |
| Boldi Vigna Zeta Coded Integer | ✅ | [BoldiVignaInteger](src/main/java/org/dcp/entities/primitives/BoldiVignaInteger.java) | X |

### Large Integer Primitives

| Primitive            | Implemented | Filename | Example (if not implemented) |
|--------------------:|:-----------:|--------------|:-----------------------------|
| Big Unsigned Integer | ✅ | [BigUnsignedInteger](src/main/java/org/dcp/entities/primitives/BigUnsignedInteger.java) | X |
| Big Integer          | ✅ | [BigInteger](src/main/java/org/dcp/entities/primitives/BigInteger.java) | X |
| Big Decimal          | ✅ | [BigDecimal](src/main/java/org/dcp/entities/primitives/BigDecimal.java) | X |

### Array Primitives

| Primitive      | Implemented | Filename | Example (if not implemented) |
|-------------:|:-----------:|--------------|:-----------------------------|
| Array         | ✅ | [Array](src/main/java/org/dcp/entities/array/Array.java) | X |
| Indexed Array | ✅ | [IndexedArray](src/main/java/org/dcp/entities/array/IndexedArray.java) | X |
| Sparse Array  | ✅ | [SparseArray](src/main/java/org/dcp/entities/array/SparseArray.java) | X |

### Symbol Primitives

| Primitive              | Implemented | Filename                                           | Example (if not implemented) |
|----------------------:|:-----------:|--------------------------------------------------------|:-----------------------------|
| Smaz Coded String      | ✅ | [SmazCodec](src/main/java/org/dcp/entities/codes/SmazCodec.java) | X |
| Varicode String        | ✅ | [VaricodeCodec](src/main/java/org/dcp/entities/codes/VaricodeCodec.java) | X |
| Morse Coded String     | ✅ | [MorseCodec](src/main/java/org/dcp/entities/codes/MorseCodec.java) | X |
| Variable Name Coded String | ✅ | [VariableNameCodec](src/main/java/org/dcp/entities/codes/VariableNameCodec.java) | X |
| Symbol Table           | ✅ | [SymbolTable](src/main/java/org/dcp/entities/symbol/SymbolTable.java) | X |
| Generic Trie           | ✅ | [Trie](src/main/java/org/dcp/entities/symbol/Trie.java), [StringTrie](src/main/java/org/dcp/entities/symbol/StringTrie.java) | X |

### Object Primitives

| Primitive    | Implemented | Filename | Example (if not implemented) |
|------------:|:-----------:|--------------|:-----------------------------|
| Map SerDe    | ✅ | [MapSerDe](src/main/java/org/dcp/entities/object/MapSerDe.java) | X |
| Object SerDe | ✅ | [ObjectSerDe](src/main/java/org/dcp/entities/object/ObjectSerDe.java) | X |

### Statistical and Adaptive Encoding

| Feature                          | Implemented |      Filename | Example (if not implemented) |
|-----------------------------------|:-----------:|--------------|:-----------------------------|
| Shannon Fano Coding and SerDe     | ✅ | [ShannonFanoCodec](src/main/java/org/dcp/entities/codes/ShannonFanoCodec.java) | X |
| Tunstall Coding and SerDe         | ✅ | [TunstallCodec](src/main/java/org/dcp/entities/codes/TunstallCodec.java) | X |
| Huffman Tree Coding and SerDe     | ✅ | [HuffmanCodec](src/main/java/org/dcp/entities/codes/HuffmanCodec.java) | X |
| Arithmetic Encoding and SerDe     | ✅ | [ArithmeticCodec](src/main/java/org/dcp/entities/codes/ArithmeticCodec.java) | X |
| ANS Encoding and SerDe            | ✅ | [AnsCodec](src/main/java/org/dcp/entities/codes/AnsCodec.java) | X |
| Start-Stop Encoding and SerDe     | ✅ | [StartStopInteger](src/main/java/org/dcp/entities/primitives/StartStopInteger.java) | X |
| Delta Encoding and SerDe          | ✅ | [DeltaCodec](src/main/java/org/dcp/entities/codes/DeltaCodec.java) | X |
| Range Encoding and SerDe          | ✅ | [RangeCodec](src/main/java/org/dcp/entities/codes/RangeCodec.java) | X |
| Roaring Bitmaps and SerDe         | ✅ | [RoaringBitmap](src/main/java/org/dcp/entities/codes/RoaringBitmap.java) | X |

### Contextual Encoding

| Feature                          | Implemented |      Filename | Example (if not implemented) |
|-----------------------------------|:-----------:|--------------|:-----------------------------|
| CABAC and SerDe                  | ✅ | [CabacCodec](src/main/java/org/dcp/entities/codes/CabacCodec.java) | X |
| BWT and SerDe (Regular, SuffixTree)| ✅ | [BurrowsWheelerCodec](src/main/java/org/dcp/entities/codes/BurrowsWheelerCodec.java) (Regular) | X |
| ACB and SerDe                    | ✅ | [AcbCodec](src/main/java/org/dcp/entities/codes/AcbCodec.java) | X |
| DMC and SerDe                    | ✅ | [DmcCodec](src/main/java/org/dcp/entities/codes/DmcCodec.java) | X |
| CTW and SerDe                    | ✅ | [CtwCodec](src/main/java/org/dcp/entities/codes/CtwCodec.java) | X |
| PPM and SerDe                    | ✅ | [PpmCodec](src/main/java/org/dcp/entities/codes/PpmCodec.java) | X |
| RLE and SerDe                    | ✅ | [RunLengthCodec](src/main/java/org/dcp/entities/codes/RunLengthCodec.java) | X |
| MTF and SerDe                    | ✅ | [MoveToFrontCodec](src/main/java/org/dcp/entities/codes/MoveToFrontCodec.java) | X |

### Dictionary Encoding

| Feature                        | Implemented | Filename | Example (if not implemented) |
|----------------------------:|:-----------:|--------------|:-----------------------------|
| Byte Pair Encoding and SerDe   | ✅ | [BpeCodec](src/main/java/org/dcp/entities/codes/BpeCodec.java) | X |
| N-Gram Coding and SerDe        | ✅ | [NgramCodec](src/main/java/org/dcp/entities/codes/NgramCodec.java) | X |
| LZW Encoding and SerDe        | ✅ | [LzwCodec](src/main/java/org/dcp/entities/codes/LzwCodec.java) | X |
| LZ Encoding and SerDe          | ✅ | [LzCodec](src/main/java/org/dcp/entities/codes/LzCodec.java) | X |
| Discrete Wavelet Transform (Haar/5-3/9-7) | ✅ | [DiscreteWaveletTransform](src/main/java/org/dcp/entities/signal/DiscreteWaveletTransform.java) | X |
| Modified DCT (MDCT) | ✅ | [ModifiedDiscreteCosineTransform](src/main/java/org/dcp/entities/signal/ModifiedDiscreteCosineTransform.java) | X |
| Time-Series Codec (Delta-of-Delta / XOR Doubles) | ✅ | [TimeSeriesCodec](src/main/java/org/dcp/entities/specialized/TimeSeriesCodec.java) | X |
| Rank/Select and Wavelet Tree | ✅ | [RankSelectBitVector](src/main/java/org/dcp/entities/succinct/RankSelectBitVector.java), [WaveletTree](src/main/java/org/dcp/entities/succinct/WaveletTree.java) | X |
| Learned Latent Compression Interface | ✅ | [LatentResidualCodec](src/main/java/org/dcp/entities/entropy/LatentResidualCodec.java), [LatentHyperprior](src/main/java/org/dcp/entities/entropy/LatentHyperprior.java), [LaplaceLatentEntropyModel](src/main/java/org/dcp/entities/entropy/LaplaceLatentEntropyModel.java) | X |
| LZ77 Match Finder (hash chains) | ✅ | [Lz77MatchFinder](src/main/java/org/dcp/entities/codes/Lz77MatchFinder.java) | X |
| ZStandard and SerDe            | ✅ | [ZstandardCodec](src/main/java/org/dcp/entities/codes/ZstandardCodec.java) | X |
| Snappy Encoding and SerDe      | ✅ | [SnappyCodec](src/main/java/org/dcp/entities/codes/SnappyCodec.java) | X |
| Brotli and SerDe               | ✅ | [BrotliCodec](src/main/java/org/dcp/entities/codes/BrotliCodec.java) | X |

### Iterators

| Feature              | Implemented | Filename | Example (if not implemented) |
|--------------------:|:-----------:|--------------|:-----------------------------|
| ZigZag Iterator      | ✅ | [ZigZagIterator](src/main/java/org/dcp/entities/iterator/ZigZagIterator.java) | X |
| Slurm Iterator       | ✅ | [SlurmIterator](src/main/java/org/dcp/entities/iterator/SlurmIterator.java) | X |
| Interleaving Iterator| ✅ | [InterleavingIterator](src/main/java/org/dcp/entities/iterator/InterleavingIterator.java) | X |

### Lossy Encoding

| Feature                              | Implemented | Filename | Example (if not implemented) |
|------------------------------------:|:-----------:|--------------|:-----------------------------|
| Dimensional Sampler and SerDe         | ✅ | [DimensionalSampler](src/main/java/org/dcp/entities/lossy/DimensionalSampler.java) | X |
| Eigenvalue Sampler and SerDe          | ✅ | [EigenvalueSampler](src/main/java/org/dcp/entities/lossy/EigenvalueSampler.java) | X |
| HyperLogLog Sampler and SerDe         | ✅ | [HyperLogLog](src/main/java/org/dcp/entities/lossy/HyperLogLog.java) | X |
| Dynamic Range Transformer and SerDe   | ✅ | [DynamicRangeTransformer](src/main/java/org/dcp/entities/lossy/DynamicRangeTransformer.java) | X |
| Differencial Transformer and SerDe    | ✅ | [DifferentialTransformer](src/main/java/org/dcp/entities/lossy/DifferentialTransformer.java) | X |
| Exponential Range Transformer and SerDe| ✅ | [ExponentialRangeTransformer](src/main/java/org/dcp/entities/lossy/ExponentialRangeTransformer.java) | X |
| Clustering Transformer and SerDe      | ✅ | [ClusteringTransformer](src/main/java/org/dcp/entities/lossy/ClusteringTransformer.java) | X |
| Banding Transformer and SerDe         | ✅ | [BandingTransformer](src/main/java/org/dcp/entities/lossy/BandingTransformer.java) | X |
| Scalar Quantizer and SerDe            | ✅ | [ScalarQuantizer](src/main/java/org/dcp/entities/lossy/ScalarQuantizer.java) | X |
| Vector Quantizer and SerDe            | ✅ | [VectorQuantizer](src/main/java/org/dcp/entities/lossy/VectorQuantizer.java) | X |
| Fractal Transformer and SerDe         | ✅ | [FractalTransformer](src/main/java/org/dcp/entities/lossy/FractalTransformer.java) | X |
| Periodic Wave Transformers and SerDe  | ✅ | [PeriodicWaveTransformer](src/main/java/org/dcp/entities/lossy/PeriodicWaveTransformer.java) | X |
| Polynomial Equation Quantizer and SerDe| ✅ | [PolynomialEquationQuantizer](src/main/java/org/dcp/entities/lossy/PolynomialEquationQuantizer.java) | X |
| Bloom Filter Quantizer and SerDe      | ✅ | [BloomFilterQuantizer](src/main/java/org/dcp/entities/lossy/BloomFilterQuantizer.java) | X |
| Regression / Learning Transformer and SerDe | ✅ | [RegressionTransformer](src/main/java/org/dcp/entities/lossy/RegressionTransformer.java) | X |

### Specialized Data Encoding

| Feature                                   | Implemented | Filename | Example (if not implemented) |
|----------------------------------------:|:-----------:|--------------|:-----------------------------|
| Color Format Convertor                     | ✅ | [ColorFormatConvertor](src/main/java/org/dcp/entities/specialized/ColorFormatConvertor.java) | X |
| Wave Generator                            | ✅ | [WaveGenerator](src/main/java/org/dcp/entities/specialized/WaveGenerator.java) | X |
| Motion Predictor                          | ✅ | [MotionPredictor](src/main/java/org/dcp/entities/specialized/MotionPredictor.java) | X |
| Background Value Finder                    | ✅ | [BackgroundValueFinder](src/main/java/org/dcp/entities/specialized/BackgroundValueFinder.java) | X |
| Shape Binner                              | ✅ | [ShapeBinner](src/main/java/org/dcp/entities/specialized/ShapeBinner.java) | X |
| Stream Delta Encoder                      | ✅ | [StreamDeltaEncoder](src/main/java/org/dcp/entities/codes/StreamDeltaEncoder.java) | X |
| FFT / DCT Signal Math                     | ✅ | [FastFourierTransform](src/main/java/org/dcp/entities/signal/FastFourierTransform.java), [DiscreteCosineTransform](src/main/java/org/dcp/entities/signal/DiscreteCosineTransform.java) | X |
| Predictive Filtering (None/Sub/Up/Average/Paeth) | ✅ | [PredictiveFilter](src/main/java/org/dcp/entities/specialized/PredictiveFilter.java) | X |
| Canonical Huffman Encoding and SerDe | ✅ | [CanonicalHuffmanCodec](src/main/java/org/dcp/entities/codes/CanonicalHuffmanCodec.java), [CanonicalHuffman](src/main/java/org/dcp/entities/codes/CanonicalHuffman.java) | X |
| Walsh-Hadamard Transform | ✅ | [HadamardTransform](src/main/java/org/dcp/entities/signal/HadamardTransform.java) | X |
| Rolling Hash and Content-Defined Chunking | ✅ | [RollingHash](src/main/java/org/dcp/entities/specialized/RollingHash.java), [ContentDefinedChunker](src/main/java/org/dcp/entities/specialized/ContentDefinedChunker.java) | X |
| Perceptual Weights and Masking Hooks | ✅ | [PerceptualWeights](src/main/java/org/dcp/entities/specialized/PerceptualWeights.java) | X |
| Adaptive Huffman Encoding and SerDe | ✅ | [AdaptiveHuffmanCodec](src/main/java/org/dcp/entities/codes/AdaptiveHuffmanCodec.java) | X |
| Interleaved rANS Encoding and SerDe | ✅ | [InterleavedAnsCodec](src/main/java/org/dcp/entities/codes/InterleavedAnsCodec.java) | X |
| Integer Lifting Wavelet Variants | ✅ | [DiscreteWaveletTransform](src/main/java/org/dcp/entities/signal/DiscreteWaveletTransform.java) | X |
| Quadtree Partitioning | ✅ | [Quadtree](src/main/java/org/dcp/entities/specialized/Quadtree.java) | X |
| Intra Prediction | ✅ | [IntraPredictor](src/main/java/org/dcp/entities/specialized/IntraPredictor.java) | X |
| Deblocking Loop Filter | ✅ | [LoopFilter](src/main/java/org/dcp/entities/specialized/LoopFilter.java) | X |
