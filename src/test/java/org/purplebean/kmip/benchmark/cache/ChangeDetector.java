package org.purplebean.kmip.benchmark.cache;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;

/**
 * Decides, for each known benchmark subject, whether it needs to be re-measured.
 *
 * <p>A subject is (re)run when any of these hold:
 * <ul>
 *   <li>{@code force} was requested (the caller wants everything benchmarked, as before this
 *       cache existed);</li>
 *   <li>it has never been measured (no cache entry yet);</li>
 *   <li>the shared-infrastructure hash changed since the entry was recorded (see
 *       {@link SharedInfraHasher}) &mdash; a shared-logic change can silently affect every type,
 *       so it invalidates the whole cache;</li>
 *   <li>its own content hash changed (see {@link SubjectContentHasher}).</li>
 * </ul>
 * Otherwise the cached result is reused and the subject is skipped.
 */
public final class ChangeDetector {

  private ChangeDetector() {
  }

  /**
   * One subject's run/skip decision, plus its freshly computed content hash (so the caller does
   * not need to re-hash after the JMH run to update the cache).
   */
  public record SubjectDecision(String name, boolean shouldRun, String reason,
                                 String contentHash) {
  }

  /**
   * The outcome of planning a full incremental run.
   */
  public record Plan(List<SubjectDecision> decisions, boolean sharedInfraChanged,
                      String sharedInfraHash) {

    /** Names of the subjects that should actually be benchmarked, in input order. */
    public List<String> toRun() {
      return decisions
          .stream()
          .filter(SubjectDecision::shouldRun)
          .map(SubjectDecision::name)
          .toList();
    }
  }

  /**
   * Computes the plan for {@code subjectNames}.
   *
   * @param subjectNames       every subject known to the ServiceLoader registry, in discovery
   *                           order
   * @param registry           name-&gt;instance map from {@code BenchmarkSubjects.discoverMap()}
   * @param cache               the loaded persistent cache
   * @param projectRoot         the project root, for resolving source files to hash
   * @param force               when {@code true}, every subject is marked to run regardless of
   *                            its hash
   * @param sharedInfraChanged  whether the shared-infrastructure hash (computed by the caller by
   *                            comparing against {@link BenchmarkCache#loadSharedInfraHash}) has
   *                            changed since the cache was last written
   */
  public static Plan plan(List<String> subjectNames, Map<String, KmipBenchmarkSubject> registry,
      BenchmarkCache cache, Path projectRoot, boolean force, boolean sharedInfraChanged)
      throws IOException {
    String sharedInfraHash = SharedInfraHasher.hash(projectRoot);
    boolean invalidateAll = force || sharedInfraChanged;

    List<SubjectDecision> decisions = new ArrayList<>();
    for (String name : subjectNames) {
      KmipBenchmarkSubject<?> subject = registry.get(name);
      String contentHash;
      try {
        contentHash = SubjectContentHasher.hash(subject, projectRoot);
      } catch (IOException e) {
        throw new IOException("Failed to compute content hash for subject '" + name + "'", e);
      }

      BenchmarkCacheEntry entry = cache.get(name);
      String reason;
      boolean shouldRun;
      if (force) {
        shouldRun = true;
        reason = "forced";
      } else if (entry == null) {
        shouldRun = true;
        reason = "new";
      } else if (sharedInfraChanged) {
        shouldRun = true;
        reason = "shared-infra-changed";
      } else if (!contentHash.equals(entry.contentHash)) {
        shouldRun = true;
        reason = "hash-changed";
      } else {
        shouldRun = false;
        reason = "unchanged";
      }
      decisions.add(new SubjectDecision(name, shouldRun, reason, contentHash));
    }
    return new Plan(decisions, invalidateAll, sharedInfraHash);
  }
}
