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
| Array         | ❌          | X            | [Example](https://github.com/danaj/BitStream/blob/master/lib/Data/BitStream/BLVec.pm) |
| Indexed Array | ❌          | X            | X                            |
| Sparse Array  | ❌          | X            | X                            |

### Symbol Primitives

| Primitive              | Implemented | Filename                                           | Example (if not implemented) |
|----------------------:|:-----------:|--------------------------------------------------------|:-----------------------------|
| Smaz Coded String      | ❌          | X                                                      | [Example](https://github.com/antirez/smaz) |
| Varicode String        | ❌          | X                                                      | [Example](https://github.com/argilo/gr-ham/blob/master/python/varicode_rx.py) |
| Morse Coded String     | ❌          | X                                                      | [Example](https://github.com/SeunMatt/morsecodetranslator/blob/master/src/main/java/com/smatt/morse/MorseCodeTranslator.java) |
| Variable Name Coded String | ❌      | X                                                      | X                            |
| Symbol Table           | ❌          | X                                                      | X                            |
| Trie                   | ❌          | X                                                      | X                            |

### Object Primitives

| Primitive    | Implemented | Filename | Example (if not implemented) |
|------------:|:-----------:|--------------|:-----------------------------|
| Map SerDe    | ❌          | X            | X                            |
| Object SerDe | ❌          | X            | X                            |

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
| Byte Pair Encoding and SerDe   | ❌          | X            | [Example](https://github.com/soaxelbrooke/python-bpe) |
| N-Gram Coding and SerDe        | ❌          | X            | [Example](https://github.com/yassineameur/one_hot_encoder) |
| LZ Encoding and SerDe          | ❌          | X            | [Example](https://github.com/gusrsilva/Lempel-Ziv-Welch-Compression/blob/master/src/ZivLempel.java) |
| ZStandard and SerDe            | ❌          | X            | [Example](https://github.com/noop-dev/Zstandard/blob/master/java/src/main/java/rtmath/zstd/ZstdDecompressor.java) |
| Snappy Encoding and SerDe      | ❌          | X            | [Example](https://github.com/dain/snappy/blob/master/src/main/java/org/iq80/snappy/SnappyCompressor.java) |
| Brotli and SerDe               | ❌          | X            | [Example](https://github.com/dominikhlbg/BrotliHaxe/blob/master/python/brotli.py) |

### Iterators

| Feature              | Implemented | Filename | Example (if not implemented) |
|--------------------:|:-----------:|--------------|:-----------------------------|
| ZigZag Iterator      | ❌          | X            | X                            |
| Slurm Iterator       | ❌          | X            | X                            |
| Interleaving Iterator| ❌          | X            | X                            |

### Lossy Encoding

| Feature                              | Implemented | Filename | Example (if not implemented) |
|------------------------------------:|:-----------:|--------------|:-----------------------------|
| Dimensional Sampler and SerDe         | ❌          | X            | X                            |
| Eigenvalue Sampler and SerDe          | ❌          | X            | X                            |
| HyperLogLog Sampler and SerDe         | ❌          | X            | X                            |
| Dynamic Range Transformer and SerDe   | ❌          | X            | X                            |
| Differencial Transformer and SerDe    | ❌          | X            | X                            |
| Exponential Range Transformer and SerDe| ❌         | X            | X                            |
| Clustering Transformer and SerDe      | ❌          | X            | X                            |
| Banding Transformer and SerDe         | ❌          | X            | X                            |
| Scalar Quantizer and SerDe            | ❌          | X            | X                            |
| Vector Quantizer and SerDe            | ❌          | X            | X                            |
| Fractal Transformer and SerDe         | ❌          | X            | X                            |
| Periodic Wave Transformers and SerDe  | ❌          | X            | X                            |
| Polynomial Equation Quantizer and SerDe| ❌        | X            | X                            |
| Bloom Filter Quantizer and SerDe      | ❌          | X            | X                            |
| Regression / Learning Transformer and SerDe | ❌   | X            | X                            |

### Specialized Data Encoding

| Feature                                   | Implemented | Filename | Example (if not implemented) |
|----------------------------------------:|:-----------:|--------------|:-----------------------------|
| Color Format Convertor                     | ❌          | X            | X                            |
| Wave Generator                            | ❌          | X            | X                            |
| Motion Predictor                          | ❌          | X            | X                            |
| Background Value Finder                    | ❌          | X            | X                            |
| Shape Binner                              | ❌          | X            | X                            |
| Stream Delta Encoder                      | ❌          | X            | [Example](https://github.com/eerimoq/detools) |

