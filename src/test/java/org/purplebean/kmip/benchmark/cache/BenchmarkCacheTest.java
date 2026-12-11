package org.purplebean.kmip.benchmark.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for {@link BenchmarkCache}: load/save round-tripping, missing-file handling, and
 * pruning of stale entries.
 */
class BenchmarkCacheTest {

  @Test
  void loadOfMissingFileReturnsEmptyCache(@TempDir Path tempDir) throws IOException {
    BenchmarkCache cache = BenchmarkCache.load(tempDir.resolve("does-not-exist.json"));
    assertThat(cache.asMap()).isEmpty();
  }

  @Test
  void saveThenLoadRoundTripsEntries(@TempDir Path tempDir) throws IOException {
    BenchmarkCacheEntry entry = new BenchmarkCacheEntry();
    entry.contentHash = "deadbeef";
    entry.lastMeasuredAt = "2026-01-01T00:00:00Z";
    entry.lastMeasuredCommit = "abc123";
    entry.results.put("jsonSerialize",
        new BenchmarkCacheEntry.MetricResult(1.23, 0.04, "ops/us", "thrpt"));

    Path cachePath = tempDir.resolve("subjects.json");
    BenchmarkCache cache = BenchmarkCache.load(cachePath);
    cache.put("AlternativeNameType", entry);
    cache.save(cachePath);

    BenchmarkCache reloaded = BenchmarkCache.load(cachePath);
    BenchmarkCacheEntry reloadedEntry = reloaded.get("AlternativeNameType");

    assertThat(reloadedEntry).isNotNull();
    assertThat(reloadedEntry.contentHash).isEqualTo("deadbeef");
    assertThat(reloadedEntry.lastMeasuredCommit).isEqualTo("abc123");
    assertThat(reloadedEntry.results.get("jsonSerialize").score).isEqualTo(1.23);
    assertThat(reloadedEntry.results.get("jsonSerialize").unit).isEqualTo("ops/us");
  }

  @Test
  void savedFileIsPrettyPrintedAndKeySorted(@TempDir Path tempDir) throws IOException {
    Path cachePath = tempDir.resolve("subjects.json");
    BenchmarkCache cache = BenchmarkCache.load(cachePath);
    cache.put("Zebra", new BenchmarkCacheEntry());
    cache.put("Alpha", new BenchmarkCacheEntry());
    cache.save(cachePath);

    String json = java.nio.file.Files.readString(cachePath);
    assertThat(json).contains("\n");
    assertThat(json.indexOf("\"Alpha\"")).isLessThan(json.indexOf("\"Zebra\""));
  }

  @Test
  void pruneMissingRemovesEntriesNotInTheLiveSet(@TempDir Path tempDir) throws IOException {
    BenchmarkCache cache = BenchmarkCache.load(tempDir.resolve("subjects.json"));
    cache.put("StillThere", new BenchmarkCacheEntry());
    cache.put("RemovedType", new BenchmarkCacheEntry());

    java.util.List<String> removed = cache.pruneMissing(java.util.List.of("StillThere"));

    assertThat(removed).containsExactly("RemovedType");
    assertThat(cache.asMap()).containsOnlyKeys("StillThere");
  }

  @Test
  void sharedInfraHashRoundTrips(@TempDir Path tempDir) throws IOException {
    Path markerPath = tempDir.resolve("shared-infra.hash");
    assertThat(BenchmarkCache.loadSharedInfraHash(markerPath)).isNull();

    BenchmarkCache.saveSharedInfraHash(markerPath, "cafebabe");
    assertThat(BenchmarkCache.loadSharedInfraHash(markerPath)).isEqualTo("cafebabe");
  }
}
