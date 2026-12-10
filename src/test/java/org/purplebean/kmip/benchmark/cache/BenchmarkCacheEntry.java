package org.purplebean.kmip.benchmark.cache;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A single committed cache record for one benchmark subject.
 *
 * <p>Persisted as one entry of the map in {@code .benchmark-cache/subjects.json}. The
 * {@code contentHash} captures everything that can affect the subject's serialization /
 * deserialization behavior or performance (its model class, the resolved TTLV/JSON/XML
 * serializer and deserializer classes, and the benchmark subject class itself); when it
 * stops matching the freshly computed hash, the subject is re-benchmarked. {@code results}
 * holds the most recently measured JMH metrics, keyed by benchmark method name (e.g.
 * {@code jsonSerialize}).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"contentHash", "lastMeasuredAt", "lastMeasuredCommit", "results"})
public class BenchmarkCacheEntry {

  /**
   * SHA-256 (hex) of the subject's model/codec/benchmark sources.
   *
   * @see SubjectContentHasher
   */
  public String contentHash;

  /** ISO-8601 instant of the last time this subject was actually benchmarked. */
  public String lastMeasuredAt;

  /** Git commit SHA the measurement was taken at, if determinable; {@code null} otherwise. */
  public String lastMeasuredCommit;

  /** Latest known JMH metrics for this subject, keyed by benchmark method name. */
  public Map<String, MetricResult> results = new LinkedHashMap<>();

  /** No-args constructor required for Jackson deserialization. */
  public BenchmarkCacheEntry() {
  }

  /**
   * One JMH primary-metric measurement for a single benchmark method.
   */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @JsonPropertyOrder({"score", "error", "unit", "mode"})
  public static class MetricResult {
    public Double score;
    public Double error;
    public String unit;
    public String mode;

    /** No-args constructor required for Jackson deserialization. */
    public MetricResult() {
    }

    /**
     * Constructs a fully populated metric result.
     *
     * @param score the JMH primary metric score
     * @param error the JMH primary metric error (99.9% confidence interval half-width)
     * @param unit  the score unit (e.g. {@code ops/us})
     * @param mode  the JMH benchmark mode (e.g. {@code thrpt})
     */
    public MetricResult(Double score, Double error, String unit, String mode) {
      this.score = score;
      this.error = error;
      this.unit = unit;
      this.mode = mode;
    }
  }
}
