package com.autoheal.service;

import com.autoheal.domain.BenchmarkSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Seeds the published evaluation benchmark report on startup if {@code benchmark_reports} is empty
 * (FR-1.5), ensuring the Benchmarks view is populated immediately on fresh deployments.
 */
@Component
@ConditionalOnProperty(
    name = "autoheal.benchmarks.seed-enabled",
    havingValue = "true",
    matchIfMissing = true)
public class BenchmarkReportSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(BenchmarkReportSeeder.class);
  private static final String DEFAULT_REPORT_RESOURCE = "benchmarks/default-benchmark-report.json";
  private static final String DEFAULT_MODEL = "gemini-2.5-flash";

  private final BenchmarkReportService benchmarkReportService;
  private final ObjectMapper objectMapper;

  public BenchmarkReportSeeder(
      BenchmarkReportService benchmarkReportService, ObjectMapper objectMapper) {
    this.benchmarkReportService =
        Objects.requireNonNull(benchmarkReportService, "benchmarkReportService must not be null");
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
  }

  @Override
  public void run(ApplicationArguments args) {
    ClassPathResource resource = new ClassPathResource(DEFAULT_REPORT_RESOURCE);
    if (!resource.exists()) {
      log.warn(
          "Default benchmark report resource {} not found; skipping seed", DEFAULT_REPORT_RESOURCE);
      return;
    }
    try (InputStream in = resource.getInputStream()) {
      BenchmarkSummary summary = objectMapper.readValue(in, BenchmarkSummary.class);
      boolean seeded =
          benchmarkReportService.seedIfEmpty(
              DEFAULT_MODEL,
              Map.of(
                  "ragEnabled",
                  true,
                  "maxAttempts",
                  AgenticHealingService.MAX_ATTEMPTS,
                  "seededFromResource",
                  DEFAULT_REPORT_RESOURCE),
              summary);
      if (seeded) {
        log.info(
            "Seeded default benchmark report '{}' ({} bugs)",
            summary.reportId(),
            summary.totalBugs());
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to load default benchmark report resource", e);
    }
  }
}
