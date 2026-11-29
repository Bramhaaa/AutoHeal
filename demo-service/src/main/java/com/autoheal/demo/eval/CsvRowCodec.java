package com.autoheal.demo.eval;

import java.util.List;
import java.util.stream.Collectors;

public class CsvRowCodec {

  public String encodeRow(List<String> fields) {
    return fields.stream().map(this::escapeField).collect(Collectors.joining(","));
  }

  private String escapeField(String raw) {
    if (raw == null) {
      return "";
    }
    boolean needsQuotes = raw.contains(",") || raw.contains("\"") || raw.contains("\n");
    if (!needsQuotes) {
      return raw;
    }
    return "\"" + raw.replace("\"", "\"\"") + "\"";
  }
}
