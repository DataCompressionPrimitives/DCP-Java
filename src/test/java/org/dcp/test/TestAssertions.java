/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test;

import static org.junit.Assert.fail;

/** Shared JUnit assertion helpers for exception-contract tests. */
public final class TestAssertions {

  private TestAssertions() {}

  public static void expectIllegal(final Runnable action) {
    try {
      action.run();
    } catch (final IllegalArgumentException expected) {
      return;
    }
    fail("Expected IllegalArgumentException.");
  }

  public static void expectIllegalOrBounds(final Runnable action) {
    try {
      action.run();
    } catch (final IllegalArgumentException expected) {
      return;
    } catch (final IndexOutOfBoundsException expected) {
      return;
    }
    fail("Expected IllegalArgumentException or IndexOutOfBoundsException.");
  }

  public static void expectIllegalState(final Runnable action) {
    try {
      action.run();
    } catch (final IllegalStateException expected) {
      return;
    }
    fail("Expected IllegalStateException.");
  }
}
