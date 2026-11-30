package com.autoheal.domain;

import java.util.List;

/**
 * Optional callback hook notified in real time as {@code AgenticHealingService} explores the
 * workspace, proposes patches, runs policy checks, and executes sandbox verification.
 */
public interface HealingProgressListener {

  HealingProgressListener NOOP = new HealingProgressListener() {};

  default void onAttemptStarted(int attemptNo, int maxAttempts) {}

  default void onToolCall(
      int attemptNo, int stepNo, String toolName, String summary, long latencyMs) {}

  default void onPatchProposed(int attemptNo, String rootCauseSummary, List<String> touchedFiles) {}

  default void onPatchRejected(int attemptNo, String reason, String detail) {}

  default void onSandboxVerifyStarted(int attemptNo) {}

  default void onAttemptCompleted(AttemptRecord attempt) {}
}
