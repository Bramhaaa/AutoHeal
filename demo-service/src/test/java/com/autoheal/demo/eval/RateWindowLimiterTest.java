package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RateWindowLimiterTest {

  @Test
  void allowsExactlyMaxRequestsAndRejectsNext() {
    RateWindowLimiter limiter = new RateWindowLimiter(3);

    assertThat(limiter.tryAcquire()).isTrue();
    assertThat(limiter.tryAcquire()).isTrue();
    assertThat(limiter.tryAcquire()).isTrue();
    assertThat(limiter.tryAcquire()).isFalse();
  }
}
