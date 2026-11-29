package com.autoheal.demo.eval;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class MetricsCounterRegistry {

  private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();

  public void increment(String metricName) {
    counters.computeIfAbsent(metricName, k -> new AtomicLong(0)).incrementAndGet();
  }

  public long getCount(String metricName) {
    AtomicLong counter = counters.get(metricName);
    return counter == null ? 0L : counter.get();
  }
}
