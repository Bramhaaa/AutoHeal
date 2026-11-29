package com.autoheal.demo.eval;

public class RetryBackoffCalculator {

  public long computeDelayMs(int attempt, long baseDelayMs, long maxDelayMs) {
    if (attempt < 0 || baseDelayMs < 0 || maxDelayMs < 0) {
      throw new IllegalArgumentException("Arguments must be non-negative");
    }
    if (attempt >= 30) {
      return maxDelayMs;
    }
    long multiplier = 1L << attempt;
    long delay = baseDelayMs * multiplier;
    return Math.min(delay, maxDelayMs);
  }
}
