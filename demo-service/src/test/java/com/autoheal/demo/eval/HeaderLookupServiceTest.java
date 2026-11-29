package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HeaderLookupServiceTest {

  private final HeaderLookupService service = new HeaderLookupService();

  @Test
  void returnsEmptyWhenHeaderMissingOrNullValue() {
    Map<String, String> headers = new HashMap<>();
    headers.put("X-Request-Id", null);

    assertThat(service.findHeaderTrimmed(headers, "X-Request-Id")).isEmpty();
    assertThat(service.findHeaderTrimmed(headers, "Authorization")).isEmpty();
  }

  @Test
  void findsHeaderCaseInsensitivelyAndTrimsWhitespace() {
    Map<String, String> headers = Map.of("x-api-key", "  secret-123  ");
    assertThat(service.findHeaderTrimmed(headers, "X-API-KEY")).contains("secret-123");
  }
}
