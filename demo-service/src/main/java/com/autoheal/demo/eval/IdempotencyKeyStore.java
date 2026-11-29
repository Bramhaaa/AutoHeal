package com.autoheal.demo.eval;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class IdempotencyKeyStore {

  private final Set<String> seenKeys = ConcurrentHashMap.newKeySet();

  public boolean claimOnce(String key) {
    return seenKeys.add(key);
  }
}
