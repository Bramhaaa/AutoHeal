package com.autoheal.demo.eval;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class MoneySplitter {

  public List<BigDecimal> splitEvenly(BigDecimal totalAmount, int ways) {
    if (ways <= 0) {
      throw new IllegalArgumentException("ways must be positive");
    }
    BigDecimal baseShare = totalAmount.divide(BigDecimal.valueOf(ways), 2, RoundingMode.DOWN);
    BigDecimal distributed = baseShare.multiply(BigDecimal.valueOf(ways));
    BigDecimal remainder = totalAmount.subtract(distributed);
    int remainderCents = remainder.movePointRight(2).intValueExact();

    List<BigDecimal> shares = new ArrayList<>(ways);
    BigDecimal oneCent = new BigDecimal("0.01");
    for (int i = 0; i < ways; i++) {
      shares.add(i < remainderCents ? baseShare.add(oneCent) : baseShare);
    }
    return shares;
  }
}
