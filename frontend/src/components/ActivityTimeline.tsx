"use client";

import { useEffect, useRef } from "react";
import type { ActivityItem } from "@/hooks/useIncidentStream";

interface ActivityTimelineProps {
  items: ActivityItem[];
  isStreaming: boolean;
}

const WALKTHROUGH_STEPS = [
  {
    step: "01",
    title: "Clone & reproduce baseline crash",
    desc: "JGit checks out the failing branch and runs Maven offline inside a --network=none Docker container to confirm the exact failing oracle test.",
  },
  {
    step: "02",
    title: "Distill failure logs + pgvector RAG",
    desc: "Strips ~80% of Maven/JVM noise and retrieves similar past Java/Spring incident resolutions from PostgreSQL pgvector.",
  },
  {
    step: "03",
    title: "Agentic codebase inspection & patch",
    desc: "Gemini calls path-safe tools (list_files, read_file, search_code) and proposes exact search/replace edits with a root-cause hypothesis.",
  },
  {
    step: "04",
    title: "Test Integrity Policy & sandbox verify",
    desc: "Blocks edits to existing tests/build files, then runs the full Maven suite in a fresh container to verify exit code 0 with zero regressions.",
  },
  {
    step: "05",
    title: "Verified GitHub Draft PR",
    desc: "Commits the verified diff to a new branch and opens a Draft PR containing root-cause analysis, diff, and test evidence.",
  },
] as const;

const KIND_LABELS: Record<ActivityItem["kind"], string> = {
  stage: "PIPELINE",
  tool: "AGENT TOOL",
  patch: "PATCH",
  policy: "POLICY",
  verify: "SANDBOX",
  done: "VERIFIED",
  error: "FAILED",
};

export function ActivityTimeline({ items, isStreaming }: ActivityTimelineProps) {
  const scrollRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!scrollRef.current || items.length === 0) {
      return;
    }
    scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
  }, [items]);

  return (
    <div
      data-testid="activity-timeline"
      className="bg-[var(--surface-panel)] border border-[var(--border-hairline)] flex flex-col h-[420px]"
    >
      <div className="px-3.5 py-2 border-b border-[var(--border-hairline)] bg-[var(--surface-canvas)] flex items-center justify-between text-xs font-mono text-[var(--ink-secondary)]">
        <div className="flex items-center gap-2">
          <span
            aria-hidden="true"
            className={`w-2 h-2 rounded-full ${
              isStreaming ? "bg-[var(--signal-cobalt)] animate-pulse" : "bg-slate-400"
            }`}
          />
          <span className="text-[var(--ink-primary)] font-medium">
            Step-by-step healing timeline
          </span>
          <span>({items.length} events)</span>
        </div>
        <span className="text-[11px]">
          {isStreaming ? "Updating live" : items.length > 0 ? "Run trace" : "How it works"}
        </span>
      </div>

      <div ref={scrollRef} className="flex-1 overflow-y-auto p-4">
        {items.length === 0 ? (
          <div className="space-y-2.5">
            <p className="text-xs text-[var(--ink-secondary)] mb-3">
              When you click <strong className="text-[var(--ink-primary)]">Simulate crash</strong>,
              every milestone below streams live with timestamps and tool calls:
            </p>
            {WALKTHROUGH_STEPS.map((s) => (
              <div
                key={s.step}
                className="flex gap-3 p-2.5 border border-[var(--border-hairline)] bg-[var(--surface-canvas)]"
              >
                <span className="font-mono text-xs font-semibold text-[var(--signal-cobalt)] shrink-0">
                  {s.step}
                </span>
                <div>
                  <p className="font-display font-semibold text-xs text-[var(--ink-primary)]">
                    {s.title}
                  </p>
                  <p className="text-xs text-[var(--ink-secondary)] mt-0.5 leading-relaxed">
                    {s.desc}
                  </p>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <ol className="relative border-l border-[var(--border-hairline)] ml-2 space-y-3">
            {items.map((item) => {
              let dotColor = "bg-[var(--signal-cobalt)]";
              let cardBorder = "border-[var(--border-hairline)] bg-[var(--surface-canvas)]";
              let labelColor = "text-[var(--signal-cobalt)]";

              if (item.tone === "success") {
                dotColor = "bg-[var(--signal-emerald)]";
                cardBorder = "border-emerald-300 bg-emerald-50/50";
                labelColor = "text-[var(--signal-emerald)]";
              } else if (item.tone === "warning") {
                dotColor = "bg-[var(--signal-amber)]";
                cardBorder = "border-amber-300 bg-amber-50/60";
                labelColor = "text-[var(--signal-amber)]";
              } else if (item.tone === "error") {
                dotColor = "bg-[var(--signal-crimson)]";
                cardBorder = "border-red-300 bg-red-50/60";
                labelColor = "text-[var(--signal-crimson)]";
              }

              return (
                <li key={item.eventId} className="ml-4 relative">
                  <span
                    aria-hidden="true"
                    className={`w-2.5 h-2.5 rounded-full absolute -left-[21px] top-3 ring-4 ring-[var(--surface-panel)] ${dotColor}`}
                  />
                  <div className={`border p-3 ${cardBorder}`}>
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className={`font-mono text-[10px] font-semibold tracking-wider ${labelColor}`}>
                        {KIND_LABELS[item.kind]}
                      </span>
                      <span className="font-mono text-[11px] text-[var(--ink-secondary)]">
                        +{item.elapsedSec.toFixed(1)}s
                      </span>
                    </div>
                    <p className="font-display font-semibold text-xs text-[var(--ink-primary)] mt-1">
                      {item.title}
                    </p>
                    <p className="text-xs text-[var(--ink-secondary)] mt-1 leading-relaxed">
                      {item.detail}
                    </p>
                    {item.badges.length > 0 && (
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {item.badges.map((badge, idx) => (
                          <span
                            key={`${item.eventId}-b-${idx}`}
                            className="px-1.5 py-0.5 text-[10px] font-mono bg-[var(--surface-panel)] border border-[var(--border-hairline)] text-[var(--ink-secondary)]"
                          >
                            {badge}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                </li>
              );
            })}
          </ol>
        )}
      </div>
    </div>
  );
}
