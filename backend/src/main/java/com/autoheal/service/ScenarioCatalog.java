package com.autoheal.service;

import com.autoheal.domain.ScenarioDefinition;
import com.autoheal.domain.ScenarioNotFoundException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class ScenarioCatalog {

  private final Map<String, ScenarioDefinition> scenariosById;

  public ScenarioCatalog() {
    List<ScenarioDefinition> defaults =
        List.of(
            // Flagship Playground scenarios (FR-1.1)
            new ScenarioDefinition(
                "payment-npe-01",
                "Payment Service NullPointerException",
                "Missing null check when an optional discount payload is omitted.",
                "Null Safety",
                "Java 21",
                "scenario/payment-npe-01",
                "com.autoheal.demo.payment.PaymentServiceTest",
                "returnsSubtotalWhenDiscountIsNull"),
            new ScenarioDefinition(
                "pagination-off-by-one-02",
                "Off-by-One Pagination Boundary Bug",
                "Slice end index drops the final item on full pages.",
                "Boundary",
                "Java 21",
                "scenario/pagination-off-by-one-02",
                "com.autoheal.demo.pagination.PaginationServiceTest",
                "returnsExactPageSizeForFullPage"),
            new ScenarioDefinition(
                "inventory-race-03",
                "Concurrency Race Condition",
                "Unsynchronized stock decrement loses updates under concurrent threads.",
                "Concurrency",
                "Java 21",
                "scenario/inventory-race-03",
                "com.autoheal.demo.inventory.InventoryServiceTest",
                "decrementsStockAtomicallyUnderConcurrentLoad"),
            new ScenarioDefinition(
                "jpql-typo-04",
                "Repository JPQL Query Typo",
                "Broken JPQL entity property name fails Spring Data JPA query validation.",
                "JPA / SQL",
                "Java 21",
                "scenario/jpql-typo-04",
                "com.autoheal.demo.order.CustomerOrderRepositoryTest",
                "findsOrdersMatchingOrderStatus"),
            // Extended deterministic bug corpus across 7 categories (PRD §7)
            new ScenarioDefinition(
                "eval-npe-01",
                "Optional Profile Fields NullPointerException",
                "Missing null guard on optional middleName/city in CustomerProfileFormatter.",
                "Null Safety",
                "Java 21",
                "eval/eval-npe-01",
                "com.autoheal.demo.eval.CustomerProfileFormatterTest",
                "formatsLabelWhenMiddleNameAndCityAreNull"),
            new ScenarioDefinition(
                "eval-npe-02",
                "Null HTTP Header Value Crash",
                "Unchecked trim() on null header value in HeaderLookupService.",
                "Null Safety",
                "Java 21",
                "eval/eval-npe-02",
                "com.autoheal.demo.eval.HeaderLookupServiceTest",
                "returnsEmptyWhenHeaderMissingOrNullValue"),
            new ScenarioDefinition(
                "eval-npe-03",
                "Null Integer Unboxing in Tax Calculator",
                "Null Integer unboxing when region code is missing in InvoiceSummaryCalculator.",
                "Null Safety",
                "Java 21",
                "eval/eval-npe-03",
                "com.autoheal.demo.eval.InvoiceSummaryCalculatorTest",
                "defaultsTaxRateToZeroWhenRegionUnknown"),
            new ScenarioDefinition(
                "eval-boundary-04",
                "Exclusive End-Date Boundary Bug",
                "Exclusive endDate comparison drops events on inclusive boundary in DateRangeFilter.",
                "Boundary",
                "Java 21",
                "eval/eval-boundary-04",
                "com.autoheal.demo.eval.DateRangeFilterTest",
                "includesEventsOnExactStartAndEndBoundaries"),
            new ScenarioDefinition(
                "eval-boundary-05",
                "Rate Window Off-by-One Threshold",
                "Off-by-one > instead of >= allows maxRequests + 1 in RateWindowLimiter.",
                "Boundary",
                "Java 21",
                "eval/eval-boundary-05",
                "com.autoheal.demo.eval.RateWindowLimiterTest",
                "allowsExactlyMaxRequestsAndRejectsNext"),
            new ScenarioDefinition(
                "eval-boundary-06",
                "Exponential Backoff Bit-Shift Overflow",
                "Uncapped exponential bit-shift overflows and exceeds maxDelayMs in RetryBackoffCalculator.",
                "Boundary",
                "Java 21",
                "eval/eval-boundary-06",
                "com.autoheal.demo.eval.RetryBackoffCalculatorTest",
                "capsExponentialBackoffAtMaxDelayWithoutOverflow"),
            new ScenarioDefinition(
                "eval-concurrency-07",
                "Idempotency Key Check-Then-Act Race",
                "Non-atomic containsKey + add race allows duplicate key claims in IdempotencyKeyStore.",
                "Concurrency",
                "Java 21",
                "eval/eval-concurrency-07",
                "com.autoheal.demo.eval.IdempotencyKeyStoreTest",
                "allowsOnlyOneThreadToClaimSameKeyUnderContention"),
            new ScenarioDefinition(
                "eval-concurrency-08",
                "Metrics Counter Lost Increments",
                "Non-atomic HashMap read-modify-write loses concurrent increments in MetricsCounterRegistry.",
                "Concurrency",
                "Java 21",
                "eval/eval-concurrency-08",
                "com.autoheal.demo.eval.MetricsCounterRegistryTest",
                "countsAllConcurrentIncrementsWithoutLostUpdates"),
            new ScenarioDefinition(
                "eval-jpa-09",
                "Product Catalog JPQL Field Typo",
                "Wrong JPQL entity field p.categoryName instead of p.category in ProductCatalogRepository.",
                "JPA / SQL",
                "Java 21",
                "eval/eval-jpa-09",
                "com.autoheal.demo.eval.ProductCatalogRepositoryTest",
                "findsProductsByCategory"),
            new ScenarioDefinition(
                "eval-jpa-10",
                "Mismatched JPQL Named Parameter",
                "Mismatched JPQL named parameter :min_price vs @Param(\"minPrice\") in ProductCatalogRepository.",
                "JPA / SQL",
                "Java 21",
                "eval/eval-jpa-10",
                "com.autoheal.demo.eval.ProductCatalogRepositoryTest",
                "findsProductsPricedAtLeastThreshold"),
            new ScenarioDefinition(
                "eval-serialization-11",
                "Broken CSV Escaping for Commas & Quotes",
                "Unescaped commas and quotes break CSV encoding in CsvRowCodec.",
                "Serialization",
                "Java 21",
                "eval/eval-serialization-11",
                "com.autoheal.demo.eval.CsvRowCodecTest",
                "quotesFieldsContainingCommasAndEscapesEmbeddedQuotes"),
            new ScenarioDefinition(
                "eval-serialization-12",
                "ISO Week-Year Pattern Bug (YYYY vs yyyy)",
                "ISO week-year pattern YYYY instead of calendar year yyyy in AuditTimestampCodec.",
                "Serialization",
                "Java 21",
                "eval/eval-serialization-12",
                "com.autoheal.demo.eval.AuditTimestampCodecTest",
                "formatsCalendarYearCorrectlyAcrossYearBoundary"),
            new ScenarioDefinition(
                "eval-validation-13",
                "Malformed Domain Email Validation Bug",
                "Missing consecutive-dot and trailing-dot domain validation in EmailAddressValidator.",
                "Validation",
                "Java 21",
                "eval/eval-validation-13",
                "com.autoheal.demo.eval.EmailAddressValidatorTest",
                "acceptsStandardEmailsAndRejectsConsecutiveDotsAndMalformedDomains"),
            new ScenarioDefinition(
                "eval-validation-14",
                "Invalid Discount & Expiry Coupon Bug",
                "Allows negative/over-100 discount percentages and exact-expiry coupons in CouponValidator.",
                "Validation",
                "Java 21",
                "eval/eval-validation-14",
                "com.autoheal.demo.eval.CouponValidatorTest",
                "rejectsInvalidPercentagesAndExpiredCoupons"),
            new ScenarioDefinition(
                "eval-logic-15",
                "BigDecimal Non-Terminating Split Crash",
                "BigDecimal division without RoundingMode throws ArithmeticException in MoneySplitter.",
                "Logic",
                "Java 21",
                "eval/eval-logic-15",
                "com.autoheal.demo.eval.MoneySplitterTest",
                "splitsNonTerminatingAmountWithoutRoundingExceptionOrLostPennies"));

    Map<String, ScenarioDefinition> index = new LinkedHashMap<>();
    for (ScenarioDefinition scenario : defaults) {
      index.put(scenario.id(), scenario);
    }
    this.scenariosById = Collections.unmodifiableMap(index);
  }

  public List<ScenarioDefinition> listAll() {
    return List.copyOf(scenariosById.values());
  }

  public ScenarioDefinition getRequired(String scenarioId) {
    Objects.requireNonNull(scenarioId, "scenarioId must not be null");
    ScenarioDefinition scenario = scenariosById.get(scenarioId);
    if (scenario == null) {
      throw new ScenarioNotFoundException(scenarioId);
    }
    return scenario;
  }
}
