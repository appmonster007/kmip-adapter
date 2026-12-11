package org.purplebean.kmip.benchmark.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.benchmark.subjects.model.core.enumeration.AlternativeNameTypeBenchmarkSubject;
import org.purplebean.kmip.benchmark.subjects.model.core.structure.AttestationCredentialBenchmarkSubject;

/**
 * Unit tests for {@link ChangeDetector}'s run/skip decision logic, using two small real subjects
 * so the hashing path is exercised end to end without invoking JMH.
 */
class ChangeDetectorTest {

  private static final String A = "A";
  private static final String B = "B";

  @Test
  void newSubjectsAlwaysRun() throws Exception {
    Map<String, KmipBenchmarkSubject> registry = registry();
    BenchmarkCache emptyCache = BenchmarkCache.load(Path.of("does-not-exist.json"));

    ChangeDetector.Plan plan = ChangeDetector.plan(List.of(A, B), registry, emptyCache,
        ProjectPaths.findProjectRoot(), false, false);

    assertThat(plan.toRun()).containsExactlyInAnyOrder(A, B);
    assertThat(plan
        .decisions()
        .stream()
        .map(ChangeDetector.SubjectDecision::reason))
        .allMatch("new"::equals);
  }

  @Test
  void unchangedSubjectIsSkippedWhenHashMatchesCache() throws Exception {
    Map<String, KmipBenchmarkSubject> registry = registry();
    Path projectRoot = ProjectPaths.findProjectRoot();

    BenchmarkCache cache = BenchmarkCache.load(Path.of("does-not-exist.json"));
    String realHashA = SubjectContentHasher.hash(registry.get(A), projectRoot);
    seedCacheEntry(cache, A, realHashA);
    seedCacheEntry(cache, B, "stale-hash-that-will-not-match");

    ChangeDetector.Plan plan = ChangeDetector.plan(List.of(A, B), registry, cache, projectRoot,
        false, false);

    assertThat(decisionFor(plan, A).shouldRun()).isFalse();
    assertThat(decisionFor(plan, A).reason()).isEqualTo("unchanged");
    assertThat(decisionFor(plan, B).shouldRun()).isTrue();
    assertThat(decisionFor(plan, B).reason()).isEqualTo("hash-changed");
  }

  @Test
  void sharedInfraChangeForcesEveryKnownSubjectToRun() throws Exception {
    Map<String, KmipBenchmarkSubject> registry = registry();
    Path projectRoot = ProjectPaths.findProjectRoot();

    BenchmarkCache cache = BenchmarkCache.load(Path.of("does-not-exist.json"));
    seedCacheEntry(cache, A, SubjectContentHasher.hash(registry.get(A), projectRoot));
    seedCacheEntry(cache, B, SubjectContentHasher.hash(registry.get(B), projectRoot));

    ChangeDetector.Plan plan = ChangeDetector.plan(List.of(A, B), registry, cache, projectRoot,
        false, true);

    assertThat(plan.toRun()).containsExactlyInAnyOrder(A, B);
    assertThat(decisionFor(plan, A).reason()).isEqualTo("shared-infra-changed");
  }

  @Test
  void forceMakesEverySubjectRunRegardlessOfCacheState() throws Exception {
    Map<String, KmipBenchmarkSubject> registry = registry();
    Path projectRoot = ProjectPaths.findProjectRoot();

    BenchmarkCache cache = BenchmarkCache.load(Path.of("does-not-exist.json"));
    seedCacheEntry(cache, A, SubjectContentHasher.hash(registry.get(A), projectRoot));
    seedCacheEntry(cache, B, SubjectContentHasher.hash(registry.get(B), projectRoot));

    ChangeDetector.Plan plan = ChangeDetector.plan(List.of(A, B), registry, cache, projectRoot,
        true, false);

    assertThat(plan.toRun()).containsExactlyInAnyOrder(A, B);
    assertThat(decisionFor(plan, A).reason()).isEqualTo("forced");
  }

  private static ChangeDetector.SubjectDecision decisionFor(ChangeDetector.Plan plan,
      String name) {
    return plan
        .decisions()
        .stream()
        .filter(d -> d
            .name()
            .equals(name))
        .findFirst()
        .orElseThrow();
  }

  private static void seedCacheEntry(BenchmarkCache cache, String name, String hash) {
    BenchmarkCacheEntry entry = new BenchmarkCacheEntry();
    entry.contentHash = hash;
    entry.lastMeasuredAt = Instant
        .now()
        .toString();
    cache.put(name, entry);
  }

  private static Map<String, KmipBenchmarkSubject> registry() throws Exception {
    return Map.of(
        A, new AlternativeNameTypeBenchmarkSubject(),
        B, new AttestationCredentialBenchmarkSubject());
  }
}
