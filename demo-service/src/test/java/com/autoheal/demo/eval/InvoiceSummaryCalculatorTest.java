package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class InvoiceSummaryCalculatorTest {

  private final InvoiceSummaryCalculator calculator = new InvoiceSummaryCalculator();

  @Test
  void defaultsTaxRateToZeroWhenRegionUnknown() {
    assertThat(calculator.computeTotalCents(10_000, "UNKNOWN", Map.of("CA", 8)))
        .isEqualTo(10_000);
  }

  @Test
  void appliesConfiguredRegionalTaxRate() {
    assertThat(calculator.computeTotalCents(10_000, "CA", Map.of("CA", 8))).isEqualTo(10_800);
  }
}
