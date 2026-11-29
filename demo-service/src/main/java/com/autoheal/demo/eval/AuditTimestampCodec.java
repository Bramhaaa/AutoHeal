package com.autoheal.demo.eval;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class AuditTimestampCodec {

  private static final DateTimeFormatter UTC_DATE_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

  public String formatUtcDate(Instant timestamp) {
    return UTC_DATE_FORMATTER.format(timestamp);
  }
}
