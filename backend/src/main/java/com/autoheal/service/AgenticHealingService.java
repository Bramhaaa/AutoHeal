package com.autoheal.service;

import com.autoheal.domain.AppliedPatch;
import com.autoheal.domain.AttemptOutcome;
import com.autoheal.domain.AttemptRecord;
import com.autoheal.domain.DistilledLog;
import com.autoheal.domain.HealingContext;
import com.autoheal.domain.HealingProgressListener;
import com.autoheal.domain.HealingResult;
import com.autoheal.domain.LlmClient;
import com.autoheal.domain.LlmMessage;
import com.autoheal.domain.LlmMessage.Role;
import com.autoheal.domain.LlmToolCall;
import com.autoheal.domain.LlmTurnResponse;
import com.autoheal.domain.LlmUsage;
import com.autoheal.domain.PatchApplyException;
import com.autoheal.domain.PatchProposal;
import com.autoheal.domain.PathTraversalException;
import com.autoheal.domain.PolicyValidationResult;
import com.autoheal.domain.SandboxRequest;
import com.autoheal.domain.SandboxResult;
import com.autoheal.domain.SandboxRunner;
import com.autoheal.domain.SearchMatch;
import com.autoheal.domain.TestSuiteReport;
import com.autoheal.domain.VerificationResult;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgenticHealingService {

  private static final Logger log = LoggerFactory.getLogger(AgenticHealingService.class);
  public static final int MAX_ATTEMPTS = 3;
  public static final int MAX_TOOL_CALLS_PER_ATTEMPT = 15;
  private static final Set<String> SKIPPED_COPY_DIRS = Set.of(".git", "target");

  private final LlmClient llmClient;
  private final WorkspaceTools workspaceTools;
  private final TestIntegrityPolicy integrityPolicy;
  private final PatchApplier patchApplier;
  private final SandboxRunner sandboxRunner;
  private final SurefireReportParser surefireParser;
  private final LogDistiller logDistiller;

  public AgenticHealingService(
      LlmClient llmClient,
      WorkspaceTools workspaceTools,
      TestIntegrityPolicy integrityPolicy,
      PatchApplier patchApplier,
      SandboxRunner sandboxRunner,
      SurefireReportParser surefireParser,
      LogDistiller logDistiller) {
    this.llmClient = Objects.requireNonNull(llmClient, "llmClient must not be null");
    this.workspaceTools = Objects.requireNonNull(workspaceTools, "workspaceTools must not be null");
    this.integrityPolicy =
        Objects.requireNonNull(integrityPolicy, "integrityPolicy must not be null");
    this.patchApplier = Objects.requireNonNull(patchApplier, "patchApplier must not be null");
    this.sandboxRunner = Objects.requireNonNull(sandboxRunner, "sandboxRunner must not be null");
    this.surefireParser = Objects.requireNonNull(surefireParser, "surefireParser must not be null");
    this.logDistiller = Objects.requireNonNull(logDistiller, "logDistiller must not be null");
  }

  public HealingResult heal(HealingContext context, Consumer<String> onSandboxLine) {
    return heal(context, MAX_ATTEMPTS, onSandboxLine, HealingProgressListener.NOOP);
  }

  public HealingResult heal(
      HealingContext context, int maxAttempts, Consumer<String> onSandboxLine) {
    return heal(context, maxAttempts, onSandboxLine, HealingProgressListener.NOOP);
  }

  public HealingResult heal(
      HealingContext context,
      int maxAttempts,
      Consumer<String> onSandboxLine,
      HealingProgressListener listener) {
    Objects.requireNonNull(context, "context must not be null");
    Objects.requireNonNull(onSandboxLine, "onSandboxLine must not be null");
    Objects.requireNonNull(listener, "listener must not be null");
    if (maxAttempts < 1 || maxAttempts > MAX_ATTEMPTS) {
      throw new IllegalArgumentException(
          "maxAttempts must be between 1 and " + MAX_ATTEMPTS + ", got: " + maxAttempts);
    }

    List<LlmMessage> conversation = new ArrayList<>();
    conversation.add(new LlmMessage(Role.SYSTEM, systemPrompt()));
    conversation.add(new LlmMessage(Role.USER, initialUserPrompt(context)));

    List<AttemptRecord> attempts = new ArrayList<>();
    List<LlmUsage> llmCalls = new ArrayList<>();

    for (int attemptNo = 1; attemptNo <= maxAttempts; attemptNo++) {
      listener.onAttemptStarted(attemptNo, maxAttempts);
      PatchProposal proposal =
          runToolLoop(attemptNo, context.workspaceRoot(), conversation, llmCalls, listener);
      if (proposal == null) {
        String feedback =
            "Reached maximum of "
                + MAX_TOOL_CALLS_PER_ATTEMPT
                + " tool calls without calling propose_patch.";
        AttemptRecord record =
            new AttemptRecord(
                attemptNo, AttemptOutcome.TOOL_LIMIT_EXCEEDED, "", -1, 0, 0, 0L, feedback);
        attempts.add(record);
        listener.onAttemptCompleted(record);
        conversation.add(new LlmMessage(Role.USER, feedback + " Submit a patch now."));
        continue;
      }

      List<String> touchedFiles = collectTouchedFiles(proposal);
      listener.onPatchProposed(attemptNo, proposal.rootCauseSummary(), touchedFiles);

      ProposalEvaluation evaluation =
          evaluateProposal(attemptNo, context, proposal, onSandboxLine, listener);
      AttemptRecord record = evaluation.record();
      attempts.add(record);
      listener.onAttemptCompleted(record);
      if (record.outcome() == AttemptOutcome.VERIFIED) {
        AppliedPatch applied = evaluation.appliedPatch();
        return HealingResult.succeeded(
            proposal.rootCauseSummary(),
            record.unifiedDiff(),
            applied.modifiedFiles(),
            applied.createdFiles(),
            applied.fileContents(),
            attempts,
            llmCalls);
      }
      conversation.add(
          new LlmMessage(
              Role.USER,
              "Attempt "
                  + attemptNo
                  + " failed ("
                  + record.outcome()
                  + "):\n"
                  + record.feedback()
                  + "\nPlease analyze the error and propose a corrected patch."));
    }

    return HealingResult.failed("MAX_ATTEMPTS", attempts, llmCalls);
  }

  private PatchProposal runToolLoop(
      int attemptNo,
      Path workspaceRoot,
      List<LlmMessage> conversation,
      List<LlmUsage> llmCalls,
      HealingProgressListener listener) {
    for (int step = 0; step < MAX_TOOL_CALLS_PER_ATTEMPT; step++) {
      LlmTurnResponse turn = llmClient.nextAction(List.copyOf(conversation));
      llmCalls.add(turn.usage());

      LlmToolCall toolCall = turn.toolCall();
      log.info(
          "Agent tool step {}/{}: {} ({}ms)",
          step + 1,
          MAX_TOOL_CALLS_PER_ATTEMPT,
          describeToolCall(toolCall),
          turn.usage().latencyMs());
      if (toolCall instanceof LlmToolCall.ProposePatchCall propose) {
        return propose.proposal();
      }
      listener.onToolCall(
          attemptNo,
          step + 1,
          toolName(toolCall),
          summarizeToolCall(toolCall),
          turn.usage().latencyMs());
      conversation.add(new LlmMessage(Role.ASSISTANT, "Calling " + describeToolCall(toolCall)));
      String toolOutput = executeReadTool(workspaceRoot, toolCall);
      conversation.add(new LlmMessage(Role.TOOL, toolOutput));
    }
    return null;
  }

  private static String toolName(LlmToolCall toolCall) {
    return switch (toolCall) {
      case LlmToolCall.ListFilesCall ignored -> "list_files";
      case LlmToolCall.ReadFileCall ignored -> "read_file";
      case LlmToolCall.SearchCodeCall ignored -> "search_code";
      case LlmToolCall.ProposePatchCall ignored -> "propose_patch";
    };
  }

  private static String summarizeToolCall(LlmToolCall toolCall) {
    return switch (toolCall) {
      case LlmToolCall.ListFilesCall c ->
          (c.dir().isBlank() ? "." : c.dir()) + (c.glob().isBlank() ? "" : " (" + c.glob() + ")");
      case LlmToolCall.ReadFileCall c ->
          c.path() + " (lines " + c.startLine() + "-" + c.endLine() + ")";
      case LlmToolCall.SearchCodeCall c ->
          "\"" + c.query() + "\"" + (c.glob().isBlank() ? "" : " in " + c.glob());
      case LlmToolCall.ProposePatchCall c -> c.proposal().edits().size() + " edit(s)";
    };
  }

  private static List<String> collectTouchedFiles(PatchProposal proposal) {
    List<String> files = new ArrayList<>();
    proposal.edits().stream().map(e -> e.file()).distinct().forEach(files::add);
    proposal.newTestFiles().stream()
        .map(t -> t.path())
        .filter(path -> !files.contains(path))
        .forEach(files::add);
    return List.copyOf(files);
  }

  private static String describeToolCall(LlmToolCall toolCall) {
    return switch (toolCall) {
      case LlmToolCall.ListFilesCall c ->
          "list_files(dir=\"" + c.dir() + "\", glob=\"" + c.glob() + "\")";
      case LlmToolCall.ReadFileCall c ->
          "read_file(path=\""
              + c.path()
              + "\", startLine="
              + c.startLine()
              + ", endLine="
              + c.endLine()
              + ")";
      case LlmToolCall.SearchCodeCall c ->
          "search_code(query=\"" + c.query() + "\", glob=\"" + c.glob() + "\")";
      case LlmToolCall.ProposePatchCall c ->
          "propose_patch(edits=" + c.proposal().edits().size() + ")";
    };
  }

  private String executeReadTool(Path workspaceRoot, LlmToolCall toolCall) {
    try {
      return switch (toolCall) {
        case LlmToolCall.ListFilesCall c ->
            String.join("\n", workspaceTools.listFiles(workspaceRoot, c.dir(), c.glob()));
        case LlmToolCall.ReadFileCall c ->
            workspaceTools.readFile(workspaceRoot, c.path(), c.startLine(), c.endLine());
        case LlmToolCall.SearchCodeCall c ->
            workspaceTools.searchCode(workspaceRoot, c.query(), c.glob()).stream()
                .map(SearchMatch::toString)
                .collect(Collectors.joining("\n"));
        case LlmToolCall.ProposePatchCall ignored ->
            throw new IllegalStateException("ProposePatchCall must be handled by caller");
      };
    } catch (PathTraversalException | IllegalArgumentException e) {
      return "TOOL_ERROR: " + e.getMessage();
    }
  }

  private ProposalEvaluation evaluateProposal(
      int attemptNo,
      HealingContext context,
      PatchProposal proposal,
      Consumer<String> onSandboxLine,
      HealingProgressListener listener) {
    Path attemptWorkspace = copyCleanWorkspace(context.workspaceRoot());
    try {
      PolicyValidationResult policyResult =
          integrityPolicy.validatePatch(attemptWorkspace, proposal);
      if (!policyResult.allowed()) {
        String violations = String.join("; ", policyResult.violations());
        listener.onPatchRejected(attemptNo, AttemptOutcome.POLICY_VIOLATION.name(), violations);
        return new ProposalEvaluation(
            new AttemptRecord(
                attemptNo, AttemptOutcome.POLICY_VIOLATION, "", -1, 0, 0, 0L, violations),
            null);
      }

      AppliedPatch applied;
      try {
        applied = patchApplier.apply(attemptWorkspace, proposal);
      } catch (PatchApplyException | PathTraversalException e) {
        listener.onPatchRejected(attemptNo, AttemptOutcome.APPLY_ERROR.name(), e.getMessage());
        return new ProposalEvaluation(
            new AttemptRecord(
                attemptNo, AttemptOutcome.APPLY_ERROR, "", -1, 0, 0, 0L, e.getMessage()),
            null);
      }

      listener.onSandboxVerifyStarted(attemptNo);
      SandboxResult sandbox =
          sandboxRunner.runTests(
              new SandboxRequest(attemptWorkspace, SandboxRequest.DEFAULT_TIMEOUT), onSandboxLine);
      if (sandbox.timedOut()) {
        return new ProposalEvaluation(
            new AttemptRecord(
                attemptNo,
                AttemptOutcome.TIMEOUT,
                applied.unifiedDiff(),
                sandbox.exitCode(),
                0,
                0,
                sandbox.durationMs(),
                "Sandbox timed out after " + sandbox.durationMs() + "ms"),
            applied);
      }

      TestSuiteReport afterPatch = surefireParser.parse(attemptWorkspace);
      VerificationResult verification =
          integrityPolicy.verifyOutcome(sandbox.exitCode(), context.baselineReport(), afterPatch);
      if (verification.verified()) {
        return new ProposalEvaluation(
            new AttemptRecord(
                attemptNo,
                AttemptOutcome.VERIFIED,
                applied.unifiedDiff(),
                sandbox.exitCode(),
                afterPatch.executedTests(),
                afterPatch.failures() + afterPatch.errors(),
                sandbox.durationMs(),
                "Verified"),
            applied);
      }

      String rawOutput = String.join("\n", sandbox.outputLines());
      DistilledLog distilled = logDistiller.distill(rawOutput);
      AttemptOutcome outcome =
          rawOutput.contains("COMPILATION ERROR")
              ? AttemptOutcome.COMPILE_ERROR
              : AttemptOutcome.TEST_FAILURE;
      String feedback =
          String.join("; ", verification.reasons())
              + (distilled.summary().isEmpty() ? "" : "\n" + distilled.summary());
      return new ProposalEvaluation(
          new AttemptRecord(
              attemptNo,
              outcome,
              applied.unifiedDiff(),
              sandbox.exitCode(),
              afterPatch.executedTests(),
              afterPatch.failures() + afterPatch.errors(),
              sandbox.durationMs(),
              feedback),
          applied);
    } finally {
      deleteRecursively(attemptWorkspace);
    }
  }

  private record ProposalEvaluation(AttemptRecord record, AppliedPatch appliedPatch) {}

  private Path copyCleanWorkspace(Path sourceRoot) {
    try {
      Path parent = sourceRoot.toAbsolutePath().normalize().getParent();
      Path targetRoot =
          (parent != null && Files.isDirectory(parent))
              ? Files.createTempDirectory(parent, "autoheal-attempt-")
              : Files.createTempDirectory("autoheal-attempt-");
      Files.walkFileTree(
          sourceRoot,
          new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                throws IOException {
              if (!dir.equals(sourceRoot)) {
                Path name = dir.getFileName();
                if (name != null && SKIPPED_COPY_DIRS.contains(name.toString())) {
                  return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(targetRoot.resolve(sourceRoot.relativize(dir)));
              }
              return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                throws IOException {
              if (attrs.isRegularFile()) {
                Path dest = targetRoot.resolve(sourceRoot.relativize(file));
                Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING);
              }
              return FileVisitResult.CONTINUE;
            }
          });
      return targetRoot;
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to copy workspace for patch attempt", e);
    }
  }

  private void deleteRecursively(Path dir) {
    if (!Files.exists(dir)) {
      return;
    }
    try (Stream<Path> walk = Files.walk(dir)) {
      walk.sorted(Comparator.reverseOrder())
          .forEach(
              path -> {
                try {
                  Files.deleteIfExists(path);
                } catch (IOException e) {
                  throw new UncheckedIOException("Failed to delete " + path, e);
                }
              });
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to clean up attempt workspace: " + dir, e);
    }
  }

  private String systemPrompt() {
    return """
        You are AutoHeal, a Java/Spring Boot incident triage agent.
        Use list_files, read_file, and search_code to inspect the workspace, then call propose_patch.
        Rules: only edit existing files under src/main/; never modify existing tests or build files.
        """;
  }

  private String initialUserPrompt(HealingContext context) {
    StringBuilder prompt = new StringBuilder();
    prompt
        .append("Failing tests: ")
        .append(context.baselineReport().failingTests())
        .append("\n\nDistilled failure log:\n")
        .append(context.baselineLog().summary());
    if (!context.recentGitDiffs().isBlank()) {
      prompt.append("\n\nRecent Git diffs:\n").append(context.recentGitDiffs());
    }
    if (!context.historicalMatches().isEmpty()) {
      prompt.append("\n\nSimilar past incidents (for reference):");
      for (int i = 0; i < context.historicalMatches().size(); i++) {
        var match = context.historicalMatches().get(i);
        prompt
            .append("\n")
            .append(i + 1)
            .append(". Error: ")
            .append(match.errorSignature())
            .append("\n   Fix pattern: ")
            .append(match.resolutionSummary());
      }
    }
    return prompt.toString();
  }
}
