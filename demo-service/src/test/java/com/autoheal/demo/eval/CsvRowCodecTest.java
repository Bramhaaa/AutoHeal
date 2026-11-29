package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvRowCodecTest {

  private final CsvRowCodec codec = new CsvRowCodec();

  @Test
  void quotesFieldsContainingCommasAndEscapesEmbeddedQuotes() {
    String row = codec.encodeRow(List.of("INV-1", "Acme, Inc.", "Said \"hello\""));
    assertThat(row).isEqualTo("INV-1,\"Acme, Inc.\",\"Said \"\"hello\"\"\"");
  }
}
