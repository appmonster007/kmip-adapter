package org.purplebean.kmip.benchmark.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Loads and saves the persistent, git-committed incremental-benchmark cache.
 *
 * <p>The cache is a single pretty-printed, key-sorted JSON file so that diffs stay small and
 * reviewable in a PR. It lives outside {@code target/} (which is wiped by {@code mvn clean} and
 * is not shared across machines/CI runs) so the recorded measurements and change-detection hashes
 * survive between runs. See {@link BenchmarkCacheEntry} for the shape of each entry, and
 * {@link #sharedInfraHashPath(Path)} for the small sibling file holding the shared-infrastructure
 * hash (kept separate from the per-subject map for a minimal, obvious diff when shared codec
 * machinery changes).
 */
public final class BenchmarkCache {

  /** Default location of the committed cache file, relative to the project root. */
  public static final String DEFAULT_CACHE_PATH = ".benchmark-cache/subjects.json";

  /** Default location of the shared-infrastructure hash marker, relative to the project root. */
  public static final String DEFAULT_SHARED_INFRA_HASH_PATH = ".benchmark-cache/shared-infra.hash";

  private static final ObjectMapper MAPPER = new ObjectMapper()
      .enable(SerializationFeature.INDENT_OUTPUT)
      .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
      .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY);

  private final TreeMap<String, BenchmarkCacheEntry> entries;

  private BenchmarkCache(Map<String, BenchmarkCacheEntry> entries) {
    this.entries = new TreeMap<>(entries);
  }

  /**
   * Loads the cache from {@code path}, or returns an empty cache if the file does not exist yet
   * (e.g. the very first run).
   */
  public static BenchmarkCache load(Path path) throws IOException {
    if (!Files.exists(path)) {
      return new BenchmarkCache(Map.of());
    }
    String json = Files.readString(path, StandardCharsets.UTF_8);
    if (json.isBlank()) {
      return new BenchmarkCache(Map.of());
    }
    Map<String, BenchmarkCacheEntry> loaded =
        MAPPER.readValue(json, new TypeReference<TreeMap<String, BenchmarkCacheEntry>>() {
        });
    return new BenchmarkCache(loaded);
  }

  /**
   * Returns the cached entry for {@code subjectName}, or {@code null} if this subject has never
   * been measured.
   */
  public BenchmarkCacheEntry get(String subjectName) {
    return entries.get(subjectName);
  }

  /**
   * Inserts or replaces the cache entry for {@code subjectName}.
   */
  public void put(String subjectName, BenchmarkCacheEntry entry) {
    entries.put(subjectName, entry);
  }

  /**
   * Removes cache entries whose subject name is not in {@code liveSubjectNames}. Intended to be
   * called on a forced/full run so that types removed from the ServiceLoader registry do not
   * linger in the committed cache forever.
   *
   * @return the names pruned, in sorted order
   */
  public java.util.List<String> pruneMissing(java.util.Collection<String> liveSubjectNames) {
    java.util.List<String> removed = new java.util.ArrayList<>();
    entries.keySet().removeIf(name -> {
      boolean missing = !liveSubjectNames.contains(name);
      if (missing) {
        removed.add(name);
      }
      return missing;
    });
    return removed;
  }

  /**
   * Returns an immutable, name-sorted view of every cached entry.
   */
  public Map<String, BenchmarkCacheEntry> asMap() {
    return java.util.Collections.unmodifiableMap(entries);
  }

  /**
   * Writes this cache to {@code path} as pretty-printed, key-sorted JSON, creating parent
   * directories as needed.
   */
  public void save(Path path) throws IOException {
    if (path.getParent() != null) {
      Files.createDirectories(path.getParent());
    }
    String json = MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(entries);
    Files.writeString(path, json + "\n", StandardCharsets.UTF_8);
  }

  /**
   * Reads the previously recorded shared-infrastructure hash, or {@code null} if none has been
   * recorded yet (first run).
   */
  public static String loadSharedInfraHash(Path path) throws IOException {
    if (!Files.exists(path)) {
      return null;
    }
    String content = Files.readString(path, StandardCharsets.UTF_8).trim();
    return content.isEmpty() ? null : content;
  }

  /**
   * Persists the current shared-infrastructure hash.
   */
  public static void saveSharedInfraHash(Path path, String hash) throws IOException {
    if (path.getParent() != null) {
      Files.createDirectories(path.getParent());
    }
    Files.writeString(path, hash + "\n", StandardCharsets.UTF_8);
  }
}
