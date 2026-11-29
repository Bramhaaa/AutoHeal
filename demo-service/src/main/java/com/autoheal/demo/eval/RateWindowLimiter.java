package com.autoheal.demo.eval;

public class RateWindowLimiter {

  private final int maxRequests;
  private int currentCount;

  public RateWindowLimiter(int maxRequests) {
    if (maxRequests <= 0) {
      throw new IllegalArgumentException("maxRequests must be positive");
    }
    this.maxRequests = maxRequests;
  }

  public boolean tryAcquire() {
    if (currentCount >= maxRequests) {
      return false;
    }
    currentCount++;
    return true;
  }
}
