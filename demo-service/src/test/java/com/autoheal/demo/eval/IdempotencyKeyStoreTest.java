package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class IdempotencyKeyStoreTest {

  @Test
  void allowsOnlyOneThreadToClaimSameKeyUnderContention() throws Exception {
    IdempotencyKeyStore store = new IdempotencyKeyStore();
    int threads = 8;
    int rounds = 200;
    try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
      for (int r = 0; r < rounds; r++) {
        String key = "order-key-" + r;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger(0);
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
                    if (store.claimOnce(key)) {
                      winners.incrementAndGet();
                    }
                  }));
        }
        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
          f.get();
        }
        assertThat(winners.get()).as("round %d key %s", r, key).isEqualTo(1);
      }
    }
  }
}
