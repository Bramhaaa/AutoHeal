package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AuditTimestampCodecTest {

  private final AuditTimestampCodec codec = new AuditTimestampCodec();

  @Test
  void formatsCalendarYearCorrectlyAcrossYearBoundary() {
    // 2024-12-30 is in ISO week-year 2025, catching the classic YYYY vs yyyy DateTimeFormatter bug
    Instant dec30 = Instant.parse("2024-12-30T15:30:00Z");
    assertThat(codec.formatUtcDate(dec30)).isEqualTo("2024-12-30");
  }
}
