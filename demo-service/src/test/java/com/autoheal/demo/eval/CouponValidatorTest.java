package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.autoheal.demo.eval.CouponValidator.Coupon;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CouponValidatorTest {

  private final CouponValidator validator = new CouponValidator();
  private final Instant now = Instant.parse("2026-11-29T12:00:00Z");

  @Test
  void rejectsInvalidPercentagesAndExpiredCoupons() {
    assertThat(validator.isApplicable(new Coupon("SAVE20", 20, now.plusSeconds(60)), now))
        .isTrue();
    assertThat(validator.isApplicable(new Coupon("NEG", -10, now.plusSeconds(60)), now)).isFalse();
    assertThat(validator.isApplicable(new Coupon("OVER", 120, now.plusSeconds(60)), now)).isFalse();
    assertThat(validator.isApplicable(new Coupon("EXPIRED", 15, now), now)).isFalse();
  }
}
