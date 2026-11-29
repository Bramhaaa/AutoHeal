package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.autoheal.demo.eval.DateRangeFilter.CalendarEvent;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DateRangeFilterTest {

  private final DateRangeFilter filter = new DateRangeFilter();

  @Test
  void includesEventsOnExactStartAndEndBoundaries() {
    LocalDate start = LocalDate.of(2026, 11, 1);
    LocalDate end = LocalDate.of(2026, 11, 10);
    List<CalendarEvent> events =
        List.of(
            new CalendarEvent("before", LocalDate.of(2026, 10, 31)),
            new CalendarEvent("start", start),
            new CalendarEvent("middle", LocalDate.of(2026, 11, 5)),
            new CalendarEvent("end", end),
            new CalendarEvent("after", LocalDate.of(2026, 11, 11)));

    assertThat(filter.filterInclusive(events, start, end))
        .extracting(CalendarEvent::name)
        .containsExactly("start", "middle", "end");
  }
}
