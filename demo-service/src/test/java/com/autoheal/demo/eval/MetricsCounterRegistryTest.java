package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class MetricsCounterRegistryTest {

  @Test
  void countsAllConcurrentIncrementsWithoutLostUpdates() throws Exception {
    MetricsCounterRegistry registry = new MetricsCounterRegistry();
    int threads = 8;
    int incrementsPerThread = 5_000;
    CountDownLatch ready = new CountDownLatch(threads);
    CountDownLatch start = new CountDownLatch(1);

    try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
      List<Future<?>> futures = new ArrayList<>();
      for (int t = 0; t < threads; t++) {
        futures.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  try {
                    start.await();
                  } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                  }
                  for (int i = 0; i < incrementsPerThread; i++) {
                    registry.increment("http.requests");
                  }
                }));
      }
      ready.await();
      start.countDown();
      for (Future<?> f : futures) {
        f.get();
      }
    }

    assertThat(registry.getCount("http.requests")).isEqualTo((long) threads * incrementsPerThread);
  }
}
