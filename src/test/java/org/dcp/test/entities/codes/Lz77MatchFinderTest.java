/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.codes.Lz77MatchFinder;
import org.junit.Test;

public class Lz77MatchFinderTest {

  @Test
  public void testFindsLongestPreviousMatchAndRespectsWindow() {
    final byte[] input = "abcabcabcabc".getBytes(StandardCharsets.US_ASCII);
    final Lz77MatchFinder finder = new Lz77MatchFinder(input, 64, 3, 32);
    assertFalse(finder.findLongestMatch(0).found());
    for (int position = 0; position < input.length; position++) {
      if (position + 3 < input.length) finder.insert(position);
    }
    final Lz77MatchFinder.Match match = finder.findLongestMatch(3);
    assertTrue(match.found());
    assertEquals(3, match.distance);
    assertEquals(9, match.length);
    final Lz77MatchFinder smallWindow = new Lz77MatchFinder(input, 2, 3, 32);
    for (int position = 0; position < input.length; position++) {
      if (position + 3 < input.length) smallWindow.insert(position);
    }
    assertFalse(smallWindow.findLongestMatch(3).found());
  }
}
