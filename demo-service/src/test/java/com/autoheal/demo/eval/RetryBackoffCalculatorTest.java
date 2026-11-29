package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RetryBackoffCalculatorTest {

  private final RetryBackoffCalculator calculator = new RetryBackoffCalculator();

  @Test
  void capsExponentialBackoffAtMaxDelayWithoutOverflow() {
    assertThat(calculator.computeDelayMs(0, 100L, 5_000L)).isEqualTo(100L);
    assertThat(calculator.computeDelayMs(3, 100L, 5_000L)).isEqualTo(800L);
    assertThat(calculator.computeDelayMs(10, 100L, 5_000L)).isEqualTo(5_000L);
    assertThat(calculator.computeDelayMs(60, 100L, 5_000L)).isEqualTo(5_000L);
  }
}
