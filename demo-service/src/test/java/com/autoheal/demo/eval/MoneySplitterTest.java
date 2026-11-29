package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MoneySplitterTest {

  private final MoneySplitter splitter = new MoneySplitter();

  @Test
  void splitsNonTerminatingAmountWithoutRoundingExceptionOrLostPennies() {
    List<BigDecimal> shares = splitter.splitEvenly(new BigDecimal("100.00"), 3);

    assertThat(shares)
        .containsExactly(
            new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
    BigDecimal sum = shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(sum).isEqualByComparingTo("100.00");
  }
}
