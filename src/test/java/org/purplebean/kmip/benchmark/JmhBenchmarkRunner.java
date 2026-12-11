package org.purplebean.kmip.benchmark;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.ChainedOptionsBuilder;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.benchmark.cache.BenchmarkCache;
import org.purplebean.kmip.benchmark.cache.BenchmarkCacheEntry;
import org.purplebean.kmip.benchmark.cache.ChangeDetector;
import org.purplebean.kmip.benchmark.cache.GitInfo;
import org.purplebean.kmip.benchmark.cache.ProjectPaths;
import org.purplebean.kmip.benchmark.report.JmhReportGenerator;
import org.purplebean.kmip.benchmark.util.BenchmarkSubjects;

/**
 * Standalone JMH runner to execute benchmarks only when explicitly invoked.
 * This is not picked up by Surefire/Failsafe.
 *
 * <p>Usage examples:
 * - mvn -q -DskipTests test-compile exec:java -Dexec.mainClass="org.purplebean.kmip.benchmark
 * .JmhBenchmarkRunner"
 * - mvn -q -DskipTests verify -P perf
 * - mvn -q -DskipTests verify -P perf-fast
 *
 * <p><b>Incremental ("skip unchanged") benchmarking.</b> By default this runner only
 * (re-)benchmarks a subject when its own code, the codec classes actually resolved for it, or the
 * shared codec machinery changed since it was last measured (see the
 * {@code org.purplebean.kmip.benchmark.cache} package). Results for unchanged subjects are reused
 * from the committed cache file ({@value BenchmarkCache#DEFAULT_CACHE_PATH}). Escape hatches:
 * <ul>
 *   <li>{@code -Dbench.force=true} ignores the cache and benchmarks everything, as before this
 *       cache existed.</li>
 *   <li>{@code -Dbench.dryrun=true} prints which subjects would be (re)run and why, without
 *       invoking JMH.</li>
 *   <li>{@code -Dbench.subject=Foo,Bar} (existing flag) explicitly names subjects to run; an
 *       explicit request always runs, bypassing the cache for those subjects.</li>
 * </ul>
 */
public final class JmhBenchmarkRunner {

  private JmhBenchmarkRunner() {
  }

  /**
   * Runs the JMH benchmark suite in-process, configured via {@code bench.*} system properties.
   */
  public static void main(String[] args) throws RunnerException {
    try {
      run();
    } catch (IOException e) {
      throw new RunnerException("Incremental benchmark planning/caching failed", e);
    }
  }

  private static void run() throws RunnerException, IOException {
    // Allow overrides via -Dbench.args="-wi 2 -i 3 -f 1"
    String include = System.getProperty("bench.include", ".*Benchmark");
    String resultPath = System.getProperty("bench.result", "target/jmh-results.json");
    String resultFormatProp = System.getProperty("bench.format", "json");
    String reportPath = System.getProperty("bench.report", "target/jmh-report.md");
    String cachePathProp =
        System.getProperty("bench.cache", BenchmarkCache.DEFAULT_CACHE_PATH);
    String sharedHashPathProp = System.getProperty("bench.cache.shared-infra-hash",
        BenchmarkCache.DEFAULT_SHARED_INFRA_HASH_PATH);
    boolean force = Boolean.getBoolean("bench.force");
    boolean dryRun = Boolean.getBoolean("bench.dryrun");

    ResultFormatType resultFormat = switch (resultFormatProp.toLowerCase()) {
      case "csv" -> ResultFormatType.CSV;
      case "text" -> ResultFormatType.TEXT;
      case "json" -> ResultFormatType.JSON;
      default -> ResultFormatType.JSON;
    };

    // Parallelism and timing are configurable via system properties
    int threads = Integer.getInteger("bench.threads", Math.max(1, Runtime
        .getRuntime()
        .availableProcessors()));
    int forks = Integer.getInteger("bench.forks", 0);
    int warmupIters = Integer.getInteger("bench.wi", 1);
    int measureIters = Integer.getInteger("bench.mi", 1);
    long warmupMs = Long.getLong("bench.wt.ms", 5L);
    long measureMs = Long.getLong("bench.mt.ms", 1L);

    // Auto-discover benchmark subjects via ServiceLoader and pass them as JMH @Param values
    List<String> subjects = BenchmarkSubjects.discoverNames();
    Map<String, KmipBenchmarkSubject> registry = BenchmarkSubjects.discoverMap();

    if (subjects.isEmpty()) {
      throw new IllegalStateException(
          "No KmipBenchmarkSubject implementations discovered via ServiceLoader. "
              + "Ensure service entries exist under src/test/resources/META-INF/services/"
              + "org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject");
    }
    System.out.println("JMH Runner discovered subjects: " + subjects);

    Path projectRoot = ProjectPaths.findProjectRoot();
    Path cachePath = projectRoot.resolve(cachePathProp);
    Path sharedHashPath = projectRoot.resolve(sharedHashPathProp);

    BenchmarkCache cache = BenchmarkCache.load(cachePath);
    String previousSharedHash = BenchmarkCache.loadSharedInfraHash(sharedHashPath);

    ChangeDetector.Plan preliminary =
        ChangeDetector.plan(subjects, registry, cache, projectRoot, false, false);
    boolean sharedInfraChanged =
        previousSharedHash == null || !previousSharedHash.equals(preliminary.sharedInfraHash());

    ChangeDetector.Plan plan =
        ChangeDetector.plan(subjects, registry, cache, projectRoot, force, sharedInfraChanged);

    if (dryRun) {
      printDryRunReport(plan);
      return;
    }

    // Allow selecting a subset or a single subject via -Dbench.subject=ArchiveDate[,ActivationDate]
    String subjectProp = System
        .getProperty("bench.subject", "")
        .trim();
    String[] chosenSubjects;
    boolean explicitSubjectRequest = !subjectProp.isEmpty();
    if (explicitSubjectRequest) {
      String[] requested = subjectProp.split(",");
      for (int i = 0; i < requested.length; i++) {
        requested[i] = requested[i].trim();
        if (!subjects.contains(requested[i])) {
          throw new IllegalArgumentException(
              "Unknown subject '" + requested[i] + "'. Available: " + subjects);
        }
      }
      chosenSubjects = requested;
      System.out.println(
          "JMH Runner filtered subjects via bench.subject: " + String.join(", ", requested)
              + " (explicit request bypasses the incremental cache)");
    } else if (force) {
      chosenSubjects = subjects.toArray(String[]::new);
      System.out.println("JMH Runner: bench.force=true, benchmarking all " + subjects.size()
          + " subjects.");
    } else {
      chosenSubjects = plan.toRun().toArray(String[]::new);
      System.out.printf(
          "JMH Runner: incremental run, %d/%d subjects changed (shared-infra-changed=%s).%n",
          chosenSubjects.length, subjects.size(), sharedInfraChanged);
    }

    if (chosenSubjects.length == 0) {
      System.out.println(
          "JMH Runner: nothing changed, no subjects to benchmark. Regenerating report from "
              + "cache only.");
      mergeAndReport(cache, Map.of(), projectRoot, reportPath);
      return;
    }

    System.out.printf(
        "JMH config => threads=%d, forks=%d, wi=%d, wtMs=%d, mi=%d, mtMs=%d, timeUnit=%s%n",
        threads, forks, warmupIters, warmupMs, measureIters, measureMs, TimeUnit.MICROSECONDS);

    // contentHash per subject, needed to update the cache entry once that subject's own run
    // completes (not all at the end): see the per-subject loop below.
    Map<String, String> contentHashBySubject = new LinkedHashMap<>();
    for (ChangeDetector.SubjectDecision decision : plan.decisions()) {
      if (decision.shouldRun()) {
        contentHashBySubject.put(decision.name(), decision.contentHash());
      }
    }

    Path failuresPath = projectRoot.resolve("target/benchmark-failures.txt");
    Set<String> allFailures = new TreeSet<>();
    System.out.println("Starting JMH benchmarks with include: " + include);

    // One subject per Runner.run() call, with the cache (and failures file) saved immediately
    // after each one, rather than running every subject in a single JMH invocation and saving
    // once at the end. A long forced run over every subject can be killed by an external time
    // limit (e.g. a CI job timeout) partway through; saving only at the end would throw away
    // every subject already measured. Saving per subject means a killed run still leaves a
    // cache a later incremental run can pick up from, instead of starting over from scratch.
    for (int i = 0; i < chosenSubjects.length; i++) {
      String subject = chosenSubjects[i];
      System.out.printf("JMH Runner: [%d/%d] benchmarking %s...%n", i + 1, chosenSubjects.length,
          subject);

      ChainedOptionsBuilder builder = new OptionsBuilder()
          .include(include)
          .warmupIterations(warmupIters)
          .warmupTime(TimeValue.milliseconds(warmupMs))
          .measurementIterations(measureIters)
          .measurementTime(TimeValue.milliseconds(measureMs))
          .forks(forks)
          .threads(threads)
          .timeUnit(TimeUnit.MICROSECONDS)
          // false: one subject throwing (e.g. a codec bug) must not abort this subject's run
          // and hide results already written this iteration; failures are instead collected
          // explicitly below so every broken subject is still surfaced, not just the first one.
          .shouldFailOnError(false)
          .shouldDoGC(true)
          .jvmArgs("-Xmx512m", "-Xms512m")
          .param("subject", subject)
          .result(resultPath)
          .resultFormat(resultFormat);

      new Runner(builder.build()).run();

      if (resultFormat != ResultFormatType.JSON) {
        System.out.println(
            "JMH results written to: " + resultPath + " (format: " + resultFormat
                + "); incremental cache merge/report requires JSON format and was skipped for "
                + subject + ".");
        continue;
      }

      Map<String, Map<String, BenchmarkCacheEntry.MetricResult>> subjectResult =
          readJmhResultsBySubject(resultPath);

      collectFailures(subject, subjectResult.get(subject), allFailures);
      writeFailures(failuresPath, allFailures);

      mergeAndReport(cache, subjectResult, projectRoot, reportPath);
      String contentHash = contentHashBySubject.get(subject);
      if (contentHash != null) {
        BenchmarkCacheEntry entry = cache.get(subject);
        if (entry != null) {
          entry.contentHash = contentHash;
        }
      }
      cache.save(cachePath);
      System.out.println("Incremental benchmark cache updated after " + subject + ": "
          + cachePath);
    }

    // Only once the whole chosen batch has actually completed: saving this per subject would
    // mark the shared-infra state "validated" after just one subject, so a run killed partway
    // through (e.g. a CI job timeout) would make a later incremental run wrongly skip every
    // other subject, instead of re-flagging them via sharedInfraChanged as intended.
    BenchmarkCache.saveSharedInfraHash(sharedHashPath, plan.sharedInfraHash());

    // On a forced/full run, the ServiceLoader registry is authoritative: prune anything the
    // cache still remembers that no longer exists.
    if (force) {
      List<String> pruned = cache.pruneMissing(subjects);
      if (!pruned.isEmpty()) {
        System.out.println("JMH Runner: pruned stale cache entries no longer registered: "
            + pruned);
        cache.save(cachePath);
      }
    }

    if (allFailures.isEmpty()) {
      System.out.println("JMH Runner: no benchmark failures.");
    } else {
      System.out.println("JMH Runner: " + allFailures.size()
          + " benchmark(s) failed (see " + failuresPath + "):");
      for (String failure : allFailures) {
        System.out.println("  FAILED  " + failure);
      }
    }
  }

  /**
   * The fixed set of {@code @Benchmark} methods on {@link KmipSerializationBenchmark}. With
   * {@code shouldFailOnError(false)}, a subject whose codec round-trip throws simply has no
   * entry for that method in the JMH results instead of aborting the run, so a per-subject,
   * per-method diff against this expected set is the only way to tell "ran cleanly" apart from
   * "crashed and was silently skipped".
   */
  private static final List<String> BENCHMARK_METHODS = List.of(
      "jsonSerialize", "jsonDeserialize", "xmlSerialize", "xmlDeserialize",
      "ttlvSerialize", "ttlvDeserialize");

  /**
   * Adds every (subject, benchmark method) pair that was requested but produced no JMH result
   * for the given subject, i.e. threw during the run, into {@code failures}.
   */
  private static void collectFailures(String subject,
      Map<String, BenchmarkCacheEntry.MetricResult> subjectResult, Set<String> failures) {
    for (String method : BENCHMARK_METHODS) {
      if (subjectResult == null || !subjectResult.containsKey(method)) {
        failures.add(subject + "." + method);
      }
    }
  }

  /**
   * Writes the failures collected so far to {@code target/benchmark-failures.txt}, overwriting
   * it each time so it always reflects every failure seen up to the current subject. Written
   * even when empty, so CI can always find the file.
   */
  private static void writeFailures(Path failuresPath, Set<String> failures) throws IOException {
    Files.createDirectories(failuresPath.getParent());
    Files.writeString(failuresPath,
        String.join("\n", failures) + (failures.isEmpty() ? "" : "\n"));
  }

  private static void mergeAndReport(BenchmarkCache cache,
      Map<String, Map<String, BenchmarkCacheEntry.MetricResult>> freshResults,
      Path projectRoot, String reportPath) throws IOException {
    String commit = GitInfo.currentCommit(projectRoot);
    String now = Instant
        .now()
        .toString();

    for (Map.Entry<String, Map<String, BenchmarkCacheEntry.MetricResult>> e
        : freshResults.entrySet()) {
      String subject = e.getKey();
      BenchmarkCacheEntry entry = cache.get(subject);
      if (entry == null) {
        entry = new BenchmarkCacheEntry();
      }
      entry.results = new LinkedHashMap<>(e.getValue());
      entry.lastMeasuredAt = now;
      entry.lastMeasuredCommit = commit;
      cache.put(subject, entry);
    }

    try {
      JmhReportGenerator.generateMarkdownSummaryFromCache(cache.asMap(), reportPath);
      System.out.println("JMH report written to: " + reportPath);
    } catch (Exception e) {
      System.err.println("Failed to generate JMH report: " + e.getMessage());
    }
  }

  private static Map<String, Map<String, BenchmarkCacheEntry.MetricResult>>
      readJmhResultsBySubject(String resultPath) throws IOException {
    Path in = Path.of(resultPath);
    if (!Files.exists(in)) {
      throw new IOException("JMH results not found: " + resultPath);
    }
    ObjectMapper mapper = new ObjectMapper();
    List<JsonNode> results =
        mapper.readValue(Files.readString(in), new TypeReference<List<JsonNode>>() {
        });

    Map<String, Map<String, BenchmarkCacheEntry.MetricResult>> bySubject =
        new LinkedHashMap<>();
    for (JsonNode node : results) {
      String benchmark = node
          .path("benchmark")
          .asText("");
      String methodName = benchmark.contains(".")
          ? benchmark.substring(benchmark.lastIndexOf('.') + 1)
          : benchmark;
      String subject = node
          .path("params")
          .path("subject")
          .asText("-");
      JsonNode primary = node.path("primaryMetric");
      Double score = primary.has("score") ? primary
          .path("score")
          .asDouble() : null;
      Double error = primary.has("scoreError") ? primary
          .path("scoreError")
          .asDouble() : null;
      String unit = primary
          .path("scoreUnit")
          .asText(null);
      String mode = node
          .path("mode")
          .asText(null);

      bySubject
          .computeIfAbsent(subject, k -> new LinkedHashMap<>())
          .put(methodName, new BenchmarkCacheEntry.MetricResult(score, error, unit, mode));
    }
    return bySubject;
  }

  private static void printDryRunReport(ChangeDetector.Plan plan) {
    System.out.println("=== Incremental benchmark dry run ===");
    System.out.println("Shared infrastructure hash: " + plan.sharedInfraHash()
        + (plan.sharedInfraChanged() ? " (CHANGED — invalidates every subject)" : ""));
    List<ChangeDetector.SubjectDecision> toRun = new ArrayList<>();
    List<ChangeDetector.SubjectDecision> skipped = new ArrayList<>();
    for (ChangeDetector.SubjectDecision d : plan.decisions()) {
      (d.shouldRun() ? toRun : skipped).add(d);
    }
    System.out.printf("Would run %d/%d subjects:%n", toRun.size(), plan
        .decisions()
        .size());
    for (ChangeDetector.SubjectDecision d : toRun) {
      System.out.printf("  RUN     %-40s reason=%s%n", d.name(), d.reason());
    }
    System.out.printf("Would skip %d subjects (cached results reused).%n", skipped.size());
    for (ChangeDetector.SubjectDecision d : skipped) {
      System.out.printf("  SKIP    %-40s reason=%s%n", d.name(), d.reason());
    }
  }
}
