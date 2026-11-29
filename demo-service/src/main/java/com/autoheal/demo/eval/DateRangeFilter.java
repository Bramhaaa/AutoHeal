package com.autoheal.demo.eval;

import java.time.LocalDate;
import java.util.List;

public class DateRangeFilter {

  public record CalendarEvent(String name, LocalDate date) {}

  public List<CalendarEvent> filterInclusive(
      List<CalendarEvent> events, LocalDate startDate, LocalDate endDate) {
    return events.stream()
        .filter(e -> !e.date().isBefore(startDate) && !e.date().isAfter(endDate))
        .toList();
  }
}
