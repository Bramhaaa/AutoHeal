package com.autoheal.demo.eval;

import java.util.Map;

public class InvoiceSummaryCalculator {

  public int computeTotalCents(int subtotalCents, String regionCode, Map<String, Integer> taxRatesPercent) {
    Integer rate = taxRatesPercent == null ? null : taxRatesPercent.get(regionCode);
    int effectiveRate = rate == null ? 0 : rate;
    return subtotalCents + (subtotalCents * effectiveRate) / 100;
  }
}
