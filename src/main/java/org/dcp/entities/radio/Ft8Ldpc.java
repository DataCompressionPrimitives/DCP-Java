/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.radio;

/**
 * FT8/FT4 LDPC(174,91) systematic encoder and parity-check verifier.
 *
 * <p>The 91-bit message (77-bit payload plus 14-bit CRC) is followed by 83 parity bits generated
 * from the standard FT8/FT4 generator matrix. The sparse parity-check matrix (83 rows, 6 or 7 bits
 * per row) verifies every codeword by requiring each row XOR to zero. Tables follow the WSJT-X
 * FT8/FT4 LDPC definitions.
 */
public final class Ft8Ldpc {

  public static final int MESSAGE_BITS = 91;
  public static final int PARITY_BITS = 83;
  public static final int CODEWORD_BITS = MESSAGE_BITS + PARITY_BITS;

  private static final int[][] ROW_BITS = {
    {3, 30, 58, 90, 91, 95, 152},
    {4, 31, 59, 92, 114, 145},
    {5, 23, 60, 93, 121, 150},
    {6, 32, 61, 94, 95, 142},
    {7, 24, 62, 82, 92, 95, 147},
    {5, 31, 63, 96, 125, 137},
    {4, 33, 64, 77, 97, 106, 153},
    {8, 34, 65, 98, 138, 145},
    {9, 35, 66, 99, 106, 125},
    {10, 36, 66, 86, 100, 138, 157},
    {11, 37, 67, 101, 104, 154},
    {12, 38, 68, 102, 148, 161},
    {7, 39, 69, 81, 103, 113, 144},
    {13, 40, 70, 87, 101, 122, 155},
    {14, 41, 58, 105, 122, 158},
    {0, 32, 71, 105, 106, 156},
    {15, 42, 72, 107, 140, 159},
    {16, 36, 73, 80, 108, 130, 153},
    {10, 43, 74, 109, 120, 165},
    {44, 54, 63, 110, 129, 160, 172},
    {7, 45, 70, 111, 118, 165},
    {17, 35, 75, 88, 112, 113, 142},
    {18, 37, 76, 103, 115, 162},
    {19, 46, 69, 91, 137, 164},
    {1, 47, 73, 112, 127, 159},
    {20, 44, 77, 82, 116, 120, 150},
    {21, 46, 57, 117, 126, 163},
    {15, 38, 61, 111, 133, 157},
    {22, 42, 78, 119, 130, 144},
    {18, 34, 58, 72, 109, 124, 160},
    {19, 35, 62, 93, 135, 160},
    {13, 30, 78, 97, 131, 163},
    {2, 43, 79, 123, 126, 168},
    {18, 45, 80, 116, 134, 166},
    {6, 48, 57, 89, 99, 104, 167},
    {11, 49, 60, 117, 118, 143},
    {12, 50, 63, 113, 117, 156},
    {23, 51, 75, 128, 147, 148},
    {24, 52, 68, 89, 100, 129, 155},
    {19, 45, 64, 79, 119, 139, 169},
    {20, 53, 76, 99, 139, 170},
    {34, 81, 132, 141, 170, 173},
    {13, 29, 82, 112, 124, 169},
    {3, 28, 67, 119, 133, 172},
    {0, 3, 51, 56, 85, 135, 151},
    {25, 50, 55, 90, 121, 136, 167},
    {51, 83, 109, 114, 144, 167},
    {6, 49, 80, 98, 131, 172},
    {22, 54, 66, 94, 171, 173},
    {25, 40, 76, 108, 140, 147},
    {1, 26, 40, 60, 61, 114, 132},
    {26, 39, 55, 123, 124, 125},
    {17, 48, 54, 123, 140, 166},
    {5, 32, 84, 107, 115, 155},
    {27, 47, 69, 84, 104, 128, 157},
    {8, 53, 62, 130, 146, 154},
    {21, 52, 67, 108, 120, 173},
    {2, 12, 47, 77, 94, 122},
    {30, 68, 132, 149, 154, 168},
    {11, 42, 65, 88, 96, 134, 158},
    {4, 38, 74, 101, 135, 166},
    {1, 53, 85, 100, 134, 163},
    {14, 55, 86, 107, 118, 170},
    {9, 43, 81, 90, 110, 143, 148},
    {22, 33, 70, 93, 126, 152},
    {10, 48, 87, 91, 141, 156},
    {28, 33, 86, 96, 146, 161},
    {29, 49, 59, 85, 136, 141, 161},
    {9, 52, 65, 83, 111, 127, 164},
    {21, 56, 84, 92, 139, 158},
    {27, 31, 71, 102, 131, 165},
    {27, 28, 83, 87, 116, 142, 149},
    {0, 25, 44, 79, 127, 146},
    {16, 26, 88, 102, 115, 152},
    {50, 56, 97, 162, 164, 171},
    {20, 36, 72, 137, 151, 168},
    {15, 46, 75, 129, 136, 153},
    {2, 23, 29, 71, 103, 138},
    {8, 39, 89, 105, 133, 150},
    {14, 57, 59, 73, 110, 149, 162},
    {17, 41, 78, 143, 145, 151},
    {24, 37, 64, 98, 121, 159},
    {16, 41, 74, 128, 169, 171},
  };

  private static final long[][] GENERATOR = {
    {0x0000000004194E70L, 0x8DF98F57A84F93FEL},
    {0x0000000003B0E132L, 0x712E12C99AA49899L},
    {0x0000000006E132C8L, 0x17D93BE320850DEEL},
    {0x0000000000D9FA0BL, 0xC2C6696E99F63FB1L},
    {0x00000000004FED27L, 0xF7020CAFE81A3C1DL},
    {0x00000000003BE666L, 0x08DC439F6AE1EA45L},
    {0x00000000014DB157L, 0xF1E501B7A7F0D4EDL},
    {0x000000000302A7D7L, 0xAF9AECB69D86461FL},
    {0x0000000007103CC7L, 0x218877693C425748L},
    {0x0000000003BAE4E0L, 0x47407136ED72B18CL},
    {0x000000000585C088L, 0x14615FCCB909A43EL},
    {0x0000000000C50649L, 0x18FE3056FAE2F519L},
    {0x0000000003B238F4L, 0x18150390F00D895CL},
    {0x0000000007FDE65CL, 0x06541A0FD7DA3D97L},
    {0x0000000003353950L, 0xAC7C992D15FB38B8L},
    {0x00000000062121B4L, 0x4FF42D8E289B1D0CL},
    {0x00000000006FFB9CL, 0xA0A68D0D9A58E138L},
    {0x0000000000ADA441L, 0x831B645CCC4A4B97L},
    {0x00000000014D44E0L, 0x69EF40EB32A44D87L},
    {0x0000000002789379L, 0xBFD28E5F30DEB5CAL},
    {0x0000000004CE2391L, 0xCE86CBE9E42704A0L},
    {0x0000000000C8CDBAL, 0x88CBB2B10DDA78F4L},
    {0x00000000004ED896L, 0xB98FD7705C36FB5CL},
    {0x0000000002447E19L, 0xEFA1FDEF752757DAL},
    {0x000000000413A11FL, 0x7205B3AFBAB75AFFL},
    {0x00000000055F0CBEL, 0x24265BA3AB8A254DL},
    {0x00000000015A8072L, 0x5E0762D3695EDEE8L},
    {0x000000000623A552L, 0x9EB810C3B0B349B0L},
    {0x000000000475D0D0L, 0x9ED99C85EB38C676L},
    {0x0000000003A9C223L, 0x39D13BC166210097L},
    {0x000000000037FC1DL, 0x0A2E1B81AD2E0934L},
    {0x0000000001D9BA0BL, 0xC2C6616E99F61FB1L},
    {0x0000000004D252D1L, 0x4770BE54E1924216L},
    {0x0000000005E14FA3L, 0x2984E4BBF44B0852L},
    {0x0000000001331D73L, 0x6EFC5AE715D94A44L},
    {0x000000000237918FL, 0x7F22B81A60C0A20CL},
    {0x0000000001FD9674L, 0x2D5F4D86397037DFL},
    {0x0000000006F43A40L, 0xF94160A9CB8D0517L},
    {0x0000000007E6BE67L, 0x91E34FD4CDDD0A09L},
    {0x00000000078130A2L, 0x3F4A48654723A676L},
    {0x000000000220808AL, 0xC0C0CB7CAE6EB809L},
    {0x0000000000447E18L, 0xEFA5FDEF152757DAL},
    {0x0000000005C7F78DL, 0xB183B94FD8503C60L},
    {0x0000000002D7F53DL, 0x6665BBDDE4ECCD48L},
    {0x00000000024D380BL, 0x56329FB2F66E483BL},
    {0x0000000000CA2684L, 0x2DF273ED46B663E8L},
    {0x000000000128FB15L, 0x6E2019787738A001L},
    {0x0000000002B238FCL, 0x38150390F005895CL},
    {0x00000000015C7249L, 0x1F96EA8F16A9BFD0L},
    {0x00000000035AA852L, 0x05337A3AAEF4AE13L},
    {0x00000000050C5694L, 0x6A713FF49527B642L},
    {0x000000000086172CL, 0x31C465C151EC03ACL},
    {0x000000000779A520L, 0xC0BF701099ED9758L},
    {0x0000000003F4E062L, 0xA192D4E0AC1B7000L},
    {0x0000000001B49F2BL, 0x968FEF266F83CF43L},
    {0x0000000005FD9676L, 0x2D5F0D8639703FDFL},
    {0x0000000003F70C11L, 0x862C1E6662BEA584L},
    {0x0000000005033659L, 0x7F6D7E4FA9332093L},
    {0x0000000005D91B92L, 0xD5E23E62FA662669L},
    {0x0000000006F6CEDDL, 0x1DF72062CDAB04DAL},
    {0x0000000006CD380BL, 0x56329F36F66E481BL},
    {0x0000000004D6A357L, 0x6AFB83F94055AFE2L},
    {0x00000000072C90E3L, 0xBC112C398B6BE9E1L},
    {0x000000000278A6D4L, 0x121545C36E5399A9L},
    {0x00000000045C5A83L, 0xD6A33EA220EFBB87L},
    {0x00000000011418E4L, 0xE788B4A33D6825B4L},
    {0x000000000109DC1CL, 0x7F1572A61C7738C0L},
    {0x0000000002EC935BL, 0x6EB8F8428C0D2709L},
    {0x0000000003355BCEL, 0xA594F73734A84F2BL},
    {0x0000000004AC0A43L, 0x416BA451C6EB45D5L},
    {0x0000000005C67010L, 0x67834E195391D58AL},
    {0x0000000007A198EBL, 0x6A30B03F4ABA93A3L},
    {0x00000000036D11DDL, 0x2125CACB099E7CE4L},
    {0x000000000531B5E5L, 0xE3D9862FDF5733FFL},
    {0x0000000002E586C3L, 0x503EFB2A54844D10L},
    {0x000000000788F883L, 0x4243C07E4F66EC05L},
    {0x0000000000FDDA9BL, 0x27DC6964EB986ADDL},
    {0x0000000007E5C35EL, 0x3852864E8152E81AL},
    {0x000000000529A219L, 0x814F560AF99171A6L},
    {0x00000000064C4ECEL, 0x3E1E9DC62AEBA898L},
    {0x0000000003DD9C59L, 0x780C36A3321D74B1L},
    {0x000000000132275DL, 0x6F5A25CA33E8FA16L},
    {0x0000000003046642L, 0xBACA5FDDAAEB4B00L},
  };

  private Ft8Ldpc() {}

  public static boolean[] parityBits(final boolean[] messageBits) {
    validateMessage(messageBits);
    long high = 0L;
    long low = 0L;
    for (int bit = 0; bit < MESSAGE_BITS; bit++) {
      if (!messageBits[bit]) continue;
      final int position = MESSAGE_BITS - 1 - bit;
      if (position >= Long.SIZE) {
        high |= 1L << (position - Long.SIZE);
      } else {
        low |= 1L << position;
      }
    }
    final boolean[] parity = new boolean[PARITY_BITS];
    for (int row = 0; row < PARITY_BITS; row++) {
      final int ones =
          Long.bitCount(high & GENERATOR[row][0]) ^ Long.bitCount(low & GENERATOR[row][1]);
      parity[row] = (ones & 1) != 0;
    }
    return parity;
  }

  public static boolean[] encode(final boolean[] messageBits) {
    final boolean[] parity = parityBits(messageBits);
    final boolean[] codeword = new boolean[CODEWORD_BITS];
    System.arraycopy(messageBits, 0, codeword, 0, MESSAGE_BITS);
    System.arraycopy(parity, 0, codeword, MESSAGE_BITS, PARITY_BITS);
    return codeword;
  }

  public static boolean verify(final boolean[] codewordBits) {
    if (codewordBits == null || codewordBits.length != CODEWORD_BITS) {
      throw new IllegalArgumentException("FT8 codeword must contain 174 bits.");
    }
    for (final int[] row : ROW_BITS) {
      boolean parity = false;
      for (final int bit : row) {
        parity ^= codewordBits[bit];
      }
      if (parity) return false;
    }
    return true;
  }

  private static void validateMessage(final boolean[] messageBits) {
    if (messageBits == null || messageBits.length != MESSAGE_BITS) {
      throw new IllegalArgumentException("FT8 LDPC message must contain 91 bits.");
    }
  }
}
