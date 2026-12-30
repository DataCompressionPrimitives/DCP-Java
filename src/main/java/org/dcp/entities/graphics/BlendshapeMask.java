/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** Mutual-exclusion validation and enforcement for blendshape bitmasks. */
public final class BlendshapeMask {

  private static final int MASK_BITS = 32;
  private static final int MAXIMUM_BLENDSHAPE_COUNT = MASK_BITS - 1;

  private BlendshapeMask() {}

  public static boolean isValid(final int mask, final int[][] exclusiveGroups) {
    validate(mask, exclusiveGroups);
    for (final int[] group : exclusiveGroups) {
      int active = 0;
      for (final int index : group) {
        if ((mask & (1 << index)) != 0) active++;
      }
      if (active > 1) return false;
    }
    return true;
  }

  /** Clears conflicting higher-index blendshapes within each mutual-exclusion group. */
  public static int enforce(final int mask, final int[][] exclusiveGroups) {
    validate(mask, exclusiveGroups);
    int result = mask;
    for (final int[] group : exclusiveGroups) {
      int selected = -1;
      for (final int index : group) {
        if ((result & (1 << index)) != 0) {
          if (selected == -1) {
            selected = index;
          } else {
            result &= ~(1 << index);
          }
        }
      }
    }
    return result;
  }

  public static int combine(
      final int firstMask, final int secondMask, final int[][] exclusiveGroups) {
    if (firstMask < 0 || secondMask < 0) {
      throw new IllegalArgumentException("Masks must be non-negative.");
    }
    return enforce(firstMask | secondMask, exclusiveGroups);
  }

  private static void validate(final int mask, final int[][] exclusiveGroups) {
    if (mask < 0) throw new IllegalArgumentException("Mask must be non-negative.");
    if (exclusiveGroups == null) {
      throw new IllegalArgumentException("Exclusive groups must not be null.");
    }
    for (final int[] group : exclusiveGroups) {
      if (group == null || group.length == 0) {
        throw new IllegalArgumentException("Exclusive group must be non-empty.");
      }
      boolean[] seen = null;
      for (final int index : group) {
        if (index < 0 || index >= MAXIMUM_BLENDSHAPE_COUNT) {
          throw new IllegalArgumentException("Blendshape index out of range: " + index);
        }
        if (seen == null) seen = new boolean[MASK_BITS];
        if (seen[index]) {
          throw new IllegalArgumentException("Duplicate index in exclusive group: " + index);
        }
        seen[index] = true;
      }
    }
  }
}
