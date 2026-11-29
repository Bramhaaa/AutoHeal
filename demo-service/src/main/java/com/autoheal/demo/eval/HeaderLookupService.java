package com.autoheal.demo.eval;

import java.util.Map;
import java.util.Optional;

public class HeaderLookupService {

  public Optional<String> findHeaderTrimmed(Map<String, String> headers, String targetName) {
    if (headers == null || targetName == null) {
      return Optional.empty();
    }
    for (Map.Entry<String, String> entry : headers.entrySet()) {
      if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(targetName)) {
        String value = entry.getValue();
        return value == null ? Optional.empty() : Optional.of(value.trim());
      }
    }
    return Optional.empty();
  }
}
