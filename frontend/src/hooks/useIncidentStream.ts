"use client";

import { useEffect, useRef, useState } from "react";
import { API_ROUTES } from "@/lib/routes";
import {
  ALL_SSE_EVENT_TYPES,
  type IncidentEventType,
  type IncidentStage,
  type SseEventEnvelope,
} from "@/lib/types";

export type StreamConnectionState =
  | "idle"
  | "connecting"
  | "streaming"
  | "reconnecting"
  | "completed"
  | "failed";

export interface TerminalEntry {
  eventId: number;
  timestamp: string;
  stage: IncidentStage;
  type: IncidentEventType;
  phase: string | null;
  message: string;
  tone: "default" | "error" | "success" | "meta";
}

export interface ActivityItem {
  eventId: number;
  timestamp: string;
  elapsedSec: number;
  stage: IncidentStage;
  kind: "stage" | "tool" | "patch" | "policy" | "verify" | "done" | "error";
  title: string;
  detail: string;
  badges: string[];
  tone: "info" | "success" | "warning" | "error";
}

export interface LiveNarration {
  headline: string;
  explanation: string;
}

export interface IncidentStreamState {
  connectionState: StreamConnectionState;
  currentStage: IncidentStage | null;
  queuePosition: number | null;
  currentAttempt: number;
  reductionPercent: number | null;
  isReplay: boolean;
  startedAtMs: number | null;
  narration: LiveNarration;
  activityItems: ActivityItem[];
  terminalEntries: TerminalEntry[];
  failureMessage: string | null;
}

const IDLE_NARRATION: LiveNarration = {
  headline: "Ready to triage an incident",
  explanation:
    "Pick any Java 21 bug scenario on the left and click Simulate crash to watch AutoHeal clone the branch, reproduce the failing test in an offline Docker sandbox, diagnose the root cause, and verify a fix.",
};

const INITIAL_STATE: IncidentStreamState = {
  connectionState: "idle",
  currentStage: null,
  queuePosition: null,
  currentAttempt: 0,
  reductionPercent: null,
  isReplay: false,
  startedAtMs: null,
  narration: IDLE_NARRATION,
  activityItems: [],
  terminalEntries: [],
  failureMessage: null,
};

function classifyLogTone(message: string): TerminalEntry["tone"] {
  if (
    message.includes("BUILD FAILURE") ||
    message.startsWith("[ERROR]") ||
    message.includes("Failures: 1") ||
    message.includes("Errors: 1") ||
    message.includes("Exception") ||
    message.includes("AssertionFailedError")
  ) {
    return "error";
  }
  if (
    message.includes("BUILD SUCCESS") ||
    (message.includes("Tests run:") &&
      message.includes("Failures: 0") &&
      message.includes("Errors: 0"))
  ) {
    return "success";
  }
  return "default";
}

function readString(payload: Record<string, unknown>, key: string): string | null {
  const value = payload[key];
  return typeof value === "string" ? value : null;
}

function readNumber(payload: Record<string, unknown>, key: string): number | null {
  const value = payload[key];
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function readStringArray(payload: Record<string, unknown>, key: string): string[] {
  const value = payload[key];
  if (!Array.isArray(value)) return [];
  return value.filter((item): item is string => typeof item === "string");
}

function shortFileName(path: string): string {
  const parts = path.split("/");
  return parts[parts.length - 1] ?? path;
}

function formatEventToTerminalEntry(envelope: SseEventEnvelope): TerminalEntry | null {
  const { payload, type, stage, eventId, timestamp } = envelope;

  if (type === "LOG_LINE") {
    const message = readString(payload, "message") ?? "";
    const phase = readString(payload, "phase");
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase,
      message,
      tone: classifyLogTone(message),
    };
  }

  if (type === "TOOL_CALL") {
    const tool = readString(payload, "tool") ?? "tool";
    const summary = readString(payload, "summary") ?? "";
    const latency = readNumber(payload, "latencyMs");
    const ms = latency !== null ? ` (${latency}ms)` : "";
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "tool",
      message: `[AGENT] ${tool} -> ${summary}${ms}`,
      tone: "meta",
    };
  }

  if (type === "PATCH_PROPOSED") {
    const rootCause = readString(payload, "rootCauseSummary") ?? "Patch proposed";
    const files = readStringArray(payload, "files");
    const fileList = files.length > 0 ? ` [${files.map(shortFileName).join(", ")}]` : "";
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "patch",
      message: `[PATCH] ${rootCause}${fileList}`,
      tone: "meta",
    };
  }

  if (type === "PATCH_REJECTED") {
    const reason = readString(payload, "reason") ?? "REJECTED";
    const detail = readString(payload, "detail") ?? "";
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "policy",
      message: `[POLICY] Patch rejected (${reason}): ${detail}`,
      tone: "error",
    };
  }

  if (type === "STAGE_UPDATE") {
    const phase = readString(payload, "phase");
    const queuePos = readNumber(payload, "queuePosition");
    const reduction = readNumber(payload, "reductionPercent");
    const branch = readString(payload, "branch");
    const attempt = readNumber(payload, "attempt");
    let detail = `Stage -> ${stage}`;
    if (queuePos !== null) {
      detail = `Queued for sandbox slot (position ${queuePos})`;
    } else if (branch !== null) {
      detail = `Cloned failing branch ${branch} and running baseline Maven suite`;
    } else if (reduction !== null) {
      detail = `Distilled Maven failure log (${Math.round(reduction)}% noise removed)`;
    } else if (phase === "attempt_start" && attempt !== null) {
      detail = `Starting healing attempt ${attempt} of 3`;
    } else if (phase === "verify_start" && attempt !== null) {
      detail = `Patch passed Test Integrity Policy — running verification Maven sandbox (attempt ${attempt})`;
    } else if (phase === "opening_pr") {
      detail = "Creating verified GitHub Draft PR";
    } else if (stage === "AGENT_PATCHING") {
      detail = "Agent inspecting workspace and proposing search/replace edits";
    }
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: phase ?? "stage",
      message: detail,
      tone: "meta",
    };
  }

  if (type === "ATTEMPT_RESULT") {
    const attempt = readNumber(payload, "attempt") ?? 1;
    const outcome = readString(payload, "outcome") ?? "UNKNOWN";
    const testsRun = readNumber(payload, "testsRun");
    const testsFailed = readNumber(payload, "testsFailed");
    const counts =
      testsRun !== null && testsFailed !== null
        ? ` (tests run: ${testsRun}, failed: ${testsFailed})`
        : "";
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "attempt",
      message: `Attempt ${attempt}: ${outcome}${counts}`,
      tone: outcome === "VERIFIED" ? "success" : "error",
    };
  }

  if (type === "COMPLETED") {
    const summary = readString(payload, "rootCauseSummary");
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "done",
      message: summary
        ? `Verified green build. Root cause: ${summary}`
        : "Verified green build. Run completed.",
      tone: "success",
    };
  }

  if (type === "FAILED") {
    const reason = readString(payload, "reason") ?? "FAILED";
    const msg = readString(payload, "message");
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: "failed",
      message: msg ? `Run failed (${reason}): ${msg}` : `Run failed (${reason})`,
      tone: "error",
    };
  }

  const fallbackMessage = readString(payload, "message");
  if (fallbackMessage) {
    return {
      eventId,
      timestamp,
      stage,
      type,
      phase: null,
      message: fallbackMessage,
      tone: "meta",
    };
  }
  return null;
}

function buildActivityAndNarration(
  envelope: SseEventEnvelope,
  elapsedSec: number,
): { item: ActivityItem | null; narration: LiveNarration | null } {
  const { payload, type, stage, eventId, timestamp } = envelope;

  if (type === "LOG_LINE") {
    return { item: null, narration: null };
  }

  if (type === "STAGE_UPDATE") {
    const phase = readString(payload, "phase");
    const queuePos = readNumber(payload, "queuePosition");
    const branch = readString(payload, "branch");
    const reduction = readNumber(payload, "reductionPercent");
    const attempt = readNumber(payload, "attempt");
    const maxAttempts = readNumber(payload, "maxAttempts") ?? 3;

    if (stage === "QUEUED" || queuePos !== null) {
      const pos = queuePos ?? 1;
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: "Queued for isolated sandbox slot",
          detail: `Waiting for an available Docker worker (position ${pos}). Concurrency is bounded to protect host memory and CPU.`,
          badges: [`Queue #${pos}`],
          tone: "info",
        },
        narration: {
          headline: `Queued (position ${pos})`,
          explanation:
            "Waiting for an open hardened Docker sandbox slot before cloning the failing branch.",
        },
      };
    }

    if (stage === "INCIDENT_RECEIVED") {
      const branchLabel = branch ?? "failing branch";
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: `Cloned ${branchLabel} & reproducing failure`,
          detail:
            "Host-side JGit checked out the failing commit into a temporary workspace and launched an offline (--network=none) Maven container to capture the exact failing oracle test.",
          badges: [branchLabel, "--network=none"],
          tone: "info",
        },
        narration: {
          headline: "Step 1/5 · Reproducing baseline crash in Docker sandbox",
          explanation: `Cloned ${branchLabel} and running 'mvn -o test' inside a network-isolated, read-only container to capture the original failing test.`,
        },
      };
    }

    if (stage === "LOG_DISTILLED") {
      const testsRun = readNumber(payload, "baselineTestsRun");
      const testsFailed = readNumber(payload, "baselineTestsFailed");
      const baselineMs = readNumber(payload, "baselineDurationMs");
      const ragMatches = readNumber(payload, "ragMatches");
      const failingTests = readStringArray(payload, "failingTests");
      const badges: string[] = [];
      if (reduction !== null) badges.push(`-${Math.round(reduction)}% noise`);
      if (testsRun !== null && testsFailed !== null) {
        badges.push(`${testsFailed}/${testsRun} tests failing`);
      }
      if (baselineMs !== null) badges.push(`${(baselineMs / 1000).toFixed(1)}s baseline`);
      if (ragMatches !== null && ragMatches > 0) {
        badges.push(`${ragMatches} pgvector RAG ${ragMatches === 1 ? "match" : "matches"}`);
      }

      const failingSummary =
        failingTests.length > 0
          ? `Reproduced failing oracle: ${failingTests.join(", ")}. `
          : "";
      const distillSummary =
        reduction !== null
          ? `Stripped ${Math.round(reduction)}% of verbose Maven/JVM noise so Gemini sees only the stack trace and relevant source files.`
          : "Distilled raw Maven output down to the core failure signal.";

      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: "Distilled failure logs & queried historical RAG",
          detail: `${failingSummary}${distillSummary}`,
          badges,
          tone: "info",
        },
        narration: {
          headline: "Step 2/5 · Failure distilled — handing context to Gemini agent",
          explanation:
            "Stripped Maven noise and fetched similar past Java/Spring resolutions via pgvector similarity search.",
        },
      };
    }

    if (stage === "AGENT_PATCHING" && phase === "attempt_start" && attempt !== null) {
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: `Healing attempt ${attempt} of ${maxAttempts} started`,
          detail:
            attempt === 1
              ? "Gemini is exploring the workspace with read-only, path-traversal-safe tools before proposing a targeted search/replace patch."
              : "Feeding the exact compiler/test failure from the previous attempt back into Gemini to refine the fix.",
          badges: [`Attempt ${attempt}/${maxAttempts}`],
          tone: "info",
        },
        narration: {
          headline: `Step 3/5 · Agent diagnosing root cause (attempt ${attempt}/${maxAttempts})`,
          explanation:
            "Gemini is reading source files and searching symbols to pinpoint the bug and craft a minimal search/replace fix.",
        },
      };
    }

    if (stage === "AGENT_PATCHING") {
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: "Agentic triage loop started",
          detail:
            "Starting bounded diagnostic loop (up to 3 attempts). The agent can list, read, and search files, then propose exact search/replace edits.",
          badges: [`Max ${maxAttempts} attempts`],
          tone: "info",
        },
        narration: {
          headline: "Step 3/5 · Agent inspecting codebase",
          explanation:
            "Gemini is examining the failing stack trace and source files using path-safe workspace tools.",
        },
      };
    }

    if (stage === "SANDBOX_VERIFY" && phase === "verify_start") {
      const attemptLabel = attempt ?? 1;
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "verify",
          title: "Test Integrity Policy passed — verifying in Docker",
          detail:
            "Verified that the patch only modifies src/main/** (no weakened tests or build-file edits). Running full offline Maven test suite in a fresh container.",
          badges: [`Attempt ${attemptLabel}`, "Policy OK", "mvn -o test"],
          tone: "info",
        },
        narration: {
          headline: `Step 4/5 · Verifying patch in isolated Docker sandbox (attempt ${attemptLabel})`,
          explanation:
            "Patch passed Test Integrity Policy and applied cleanly. Running the original failing test + full suite inside a fresh --network=none container.",
        },
      };
    }

    if (stage === "PR_OPENED" && phase === "opening_pr") {
      const repo = readString(payload, "repo");
      return {
        item: {
          eventId,
          timestamp,
          elapsedSec,
          stage,
          kind: "stage",
          title: "Opening GitHub Draft PR",
          detail: repo
            ? `Pushing verified fix branch to ${repo} and opening a Draft Pull Request with root-cause analysis and verification evidence.`
            : "Pushing verified fix branch and opening a GitHub Draft Pull Request.",
          badges: repo ? [repo, "Draft PR"] : ["Draft PR"],
          tone: "info",
        },
        narration: {
          headline: "Step 5/5 · Publishing verified GitHub Draft PR",
          explanation:
            "All tests passed in the sandbox. Committing the verified diff to a new branch and opening a Draft PR for human review.",
        },
      };
    }

    return { item: null, narration: null };
  }

  if (type === "TOOL_CALL") {
    const tool = readString(payload, "tool") ?? "tool";
    const summary = readString(payload, "summary") ?? "";
    const latencyMs = readNumber(payload, "latencyMs");
    const step = readNumber(payload, "step");

    const actionVerb =
      tool === "read_file"
        ? "Agent read file"
        : tool === "search_code"
          ? "Agent searched codebase"
          : tool === "list_files"
            ? "Agent listed workspace files"
            : `Agent called ${tool}`;

    const badges = [tool];
    if (step !== null) badges.push(`step ${step}`);
    if (latencyMs !== null) badges.push(`${latencyMs}ms`);

    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "tool",
        title: `${actionVerb}: ${summary}`,
        detail:
          "Executed a read-only, path-traversal-safe tool against the host workspace to gather exact source context before editing.",
        badges,
        tone: "info",
      },
      narration: {
        headline: `Step 3/5 · ${actionVerb}`,
        explanation: `Inspecting ${summary} to understand the surrounding implementation before proposing a fix.`,
      },
    };
  }

  if (type === "PATCH_PROPOSED") {
    const rootCause = readString(payload, "rootCauseSummary") ?? "Proposed targeted code fix";
    const files = readStringArray(payload, "files");
    const attempt = readNumber(payload, "attempt") ?? 1;
    const shortFiles = files.map(shortFileName);

    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "patch",
        title: `Agent proposed patch (attempt ${attempt})`,
        detail: `Root-cause hypothesis: ${rootCause}`,
        badges: shortFiles.length > 0 ? shortFiles : [`Attempt ${attempt}`],
        tone: "info",
      },
      narration: {
        headline: "Step 3/5 · Patch proposed — checking Test Integrity Policy",
        explanation: `Root cause identified: "${rootCause}". Validating that no existing tests or build files were modified.`,
      },
    };
  }

  if (type === "PATCH_REJECTED") {
    const reason = readString(payload, "reason") ?? "REJECTED";
    const detail = readString(payload, "detail") ?? "Patch did not pass validation.";
    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "policy",
        title: `Patch blocked (${reason})`,
        detail,
        badges: [reason, "Retrying"],
        tone: "warning",
      },
      narration: {
        headline: `Step 3/5 · Patch rejected (${reason}) — retrying`,
        explanation:
          "Sending the exact rejection feedback back to Gemini so it can propose a compliant patch.",
      },
    };
  }

  if (type === "ATTEMPT_RESULT") {
    const attempt = readNumber(payload, "attempt") ?? 1;
    const outcome = readString(payload, "outcome") ?? "UNKNOWN";
    const testsRun = readNumber(payload, "testsRun");
    const testsFailed = readNumber(payload, "testsFailed");
    const durationMs = readNumber(payload, "durationMs");
    const verified = outcome === "VERIFIED";

    const badges: string[] = [`Attempt ${attempt}`, outcome];
    if (testsRun !== null && testsFailed !== null) {
      badges.push(`${testsRun - testsFailed}/${testsRun} passed`);
    }
    if (durationMs !== null && durationMs > 0) {
      badges.push(`${(durationMs / 1000).toFixed(1)}s`);
    }

    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "verify",
        title: verified
          ? `Sandbox verified green build (attempt ${attempt})`
          : `Attempt ${attempt} failed verification (${outcome})`,
        detail: verified
          ? "Exit code 0, original failing oracle test passed, and total executed test count did not decrease."
          : "Verification did not pass. AutoHeal will feed the distilled error back to Gemini for the next attempt.",
        badges,
        tone: verified ? "success" : "warning",
      },
      narration: verified
        ? {
            headline: "Step 4/5 · Verification passed — green build confirmed",
            explanation:
              "The original failing test now passes with zero regressions inside the isolated Docker sandbox.",
          }
        : {
            headline: `Step 4/5 · Attempt ${attempt} failed (${outcome}) — feeding error back`,
            explanation:
              "Sharing the exact verification error with Gemini for a refined patch attempt.",
          },
    };
  }

  if (type === "COMPLETED") {
    const summary = readString(payload, "rootCauseSummary");
    const prUrl = readString(payload, "prUrl");
    const costUsd = readString(payload, "costUsd");
    const badges: string[] = ["Verified Green"];
    if (costUsd) badges.push(`$${costUsd}`);
    if (prUrl) badges.push("Draft PR opened");

    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "done",
        title: prUrl ? "Incident healed & Draft PR opened" : "Incident healed & verified green",
        detail: summary ?? "Patch verified against the original failing test with zero regressions.",
        badges,
        tone: "success",
      },
      narration: {
        headline: "Completed · Verified green build",
        explanation: summary
          ? `Root cause fixed: ${summary}`
          : "All tests pass in the isolated sandbox. Inspect the Patch diff tab or open the GitHub Draft PR.",
      },
    };
  }

  if (type === "FAILED") {
    const reason = readString(payload, "reason") ?? "FAILED";
    const msg = readString(payload, "message");
    return {
      item: {
        eventId,
        timestamp,
        elapsedSec,
        stage,
        kind: "error",
        title: `Healing stopped (${reason})`,
        detail:
          msg ??
          "AutoHeal could not produce a verified green patch within the bounded attempt limit. No PR was opened.",
        badges: [reason],
        tone: "error",
      },
      narration: {
        headline: `Failed · ${reason}`,
        explanation:
          msg ??
          "The bounded agentic loop exhausted its attempts without a verified fix, so no PR was opened.",
      },
    };
  }

  return { item: null, narration: null };
}

export function useIncidentStream(
  runId: string | null,
  streamUrl: string | null,
  isReplayMode: boolean,
  onTerminal?: (runId: string, status: "COMPLETED" | "FAILED") => void,
): IncidentStreamState {
  const [state, setState] = useState<IncidentStreamState>(INITIAL_STATE);
  const onTerminalRef = useRef(onTerminal);
  onTerminalRef.current = onTerminal;

  useEffect(() => {
    if (!runId || !streamUrl) {
      setState(INITIAL_STATE);
      return;
    }

    const seenEventIds = new Set<number>();
    let closedByTerminal = false;
    let firstEventTimeMs: number | null = null;
    const runStartMs = Date.now();

    setState({
      ...INITIAL_STATE,
      connectionState: "connecting",
      currentStage: "QUEUED",
      isReplay: isReplayMode,
      startedAtMs: runStartMs,
      narration: {
        headline: isReplayMode
          ? "Connecting to recorded replay stream..."
          : "Connecting to live healing pipeline...",
        explanation: isReplayMode
          ? "Replaying a previously verified run with zero LLM cost."
          : "Opening SSE stream and reserving a hardened Docker sandbox slot.",
      },
    });

    const resolvedUrl = API_ROUTES.resolveStreamUrl(streamUrl);
    const eventSource = new EventSource(resolvedUrl);

    const handleEnvelope = (raw: string) => {
      let envelope: SseEventEnvelope;
      try {
        envelope = JSON.parse(raw) as SseEventEnvelope;
      } catch {
        return;
      }

      if (seenEventIds.has(envelope.eventId)) {
        return;
      }
      seenEventIds.add(envelope.eventId);

      const parsedTs = Date.parse(envelope.timestamp);
      const eventTimeMs = Number.isFinite(parsedTs) ? parsedTs : Date.now();
      if (firstEventTimeMs === null) {
        firstEventTimeMs = eventTimeMs;
      }
      const elapsedSec = Math.max(0, (eventTimeMs - firstEventTimeMs) / 1000);

      const terminalEntry = formatEventToTerminalEntry(envelope);
      const { item: activityItem, narration } = buildActivityAndNarration(
        envelope,
        elapsedSec,
      );
      const payload = envelope.payload ?? {};

      setState((prev) => {
        const nextQueuePos =
          envelope.stage === "QUEUED"
            ? (readNumber(payload, "queuePosition") ?? prev.queuePosition)
            : null;
        const attemptFromPayload = readNumber(payload, "attempt");
        const nextAttempt =
          attemptFromPayload !== null
            ? Math.max(prev.currentAttempt, attemptFromPayload)
            : envelope.stage === "AGENT_PATCHING" && prev.currentAttempt === 0
              ? 1
              : prev.currentAttempt;
        const nextReduction =
          readNumber(payload, "reductionPercent") ?? prev.reductionPercent;
        const replayFlag = payload["replay"] === true ? true : prev.isReplay;

        let nextConn: StreamConnectionState = "streaming";
        let failureMessage = prev.failureMessage;
        if (envelope.type === "COMPLETED") {
          nextConn = "completed";
        } else if (envelope.type === "FAILED") {
          nextConn = "failed";
          const reason = readString(payload, "reason") ?? "FAILED";
          const msg = readString(payload, "message");
          failureMessage = msg ? `${reason}: ${msg}` : reason;
        }

        return {
          connectionState: nextConn,
          currentStage: envelope.stage,
          queuePosition: nextQueuePos,
          currentAttempt: nextAttempt,
          reductionPercent: nextReduction,
          isReplay: replayFlag,
          startedAtMs: prev.startedAtMs ?? runStartMs,
          narration: narration ?? prev.narration,
          activityItems: activityItem
            ? [...prev.activityItems, activityItem]
            : prev.activityItems,
          terminalEntries: terminalEntry
            ? [...prev.terminalEntries, terminalEntry]
            : prev.terminalEntries,
          failureMessage,
        };
      });

      if (envelope.type === "COMPLETED" || envelope.type === "FAILED") {
        closedByTerminal = true;
        eventSource.close();
        onTerminalRef.current?.(runId, envelope.type);
      }
    };

    const listener = (event: MessageEvent<string>) => {
      handleEnvelope(event.data);
    };

    eventSource.onopen = () => {
      setState((prev) =>
        prev.connectionState === "completed" || prev.connectionState === "failed"
          ? prev
          : { ...prev, connectionState: "streaming" },
      );
    };

    eventSource.onmessage = listener;
    for (const eventType of ALL_SSE_EVENT_TYPES) {
      eventSource.addEventListener(eventType, listener as EventListener);
    }

    eventSource.onerror = () => {
      if (closedByTerminal) {
        return;
      }
      setState((prev) =>
        prev.connectionState === "completed" || prev.connectionState === "failed"
          ? prev
          : { ...prev, connectionState: "reconnecting" },
      );
    };

    return () => {
      closedByTerminal = true;
      for (const eventType of ALL_SSE_EVENT_TYPES) {
        eventSource.removeEventListener(eventType, listener as EventListener);
      }
      eventSource.close();
    };
  }, [runId, streamUrl, isReplayMode]);

  return state;
}
