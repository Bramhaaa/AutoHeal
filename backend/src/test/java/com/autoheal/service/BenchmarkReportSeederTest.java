package com.autoheal.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.autoheal.domain.BenchmarkSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class BenchmarkReportSeederTest {

  private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

  @Test
  void loadsBundledBenchmarkReportAndCallsSeedIfEmpty() {
    BenchmarkReportService service = mock(BenchmarkReportService.class);
    when(service.seedIfEmpty(eq("gemini-2.5-flash"), any(), any(BenchmarkSummary.class)))
        .thenReturn(true);

    BenchmarkReportSeeder seeder = new BenchmarkReportSeeder(service, objectMapper);
    seeder.run(new DefaultApplicationArguments());

    verify(service).seedIfEmpty(eq("gemini-2.5-flash"), any(), any(BenchmarkSummary.class));
  }
}
