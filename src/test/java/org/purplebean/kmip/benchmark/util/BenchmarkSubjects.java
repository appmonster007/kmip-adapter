package org.purplebean.kmip.benchmark.util;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;

/**
 * Utilities to discover benchmark subjects in a single, reusable place.
 */
public final class BenchmarkSubjects {

  private BenchmarkSubjects() {
  }

  /**
   * Discover all subjects via ServiceLoader and return a name->impl map.
   */
  public static Map<String, KmipBenchmarkSubject> discoverMap() {
    Map<String, KmipBenchmarkSubject> registry = new LinkedHashMap<>();
    ServiceLoader<KmipBenchmarkSubject> loader = ServiceLoader.load(KmipBenchmarkSubject.class);
    for (KmipBenchmarkSubject subj : loader) {
      KmipBenchmarkSubject existing = registry.putIfAbsent(subj.name(), subj);
      if (existing != null) {
        throw new IllegalStateException(
            "Duplicate benchmark subject name \"" + subj.name() + "\" returned by both "
                + existing.getClass().getName() + " and " + subj.getClass().getName()
                + " - name() must be unique across all KmipBenchmarkSubject implementations.");
      }
    }
    return registry;
  }

  /**
   * Get JSON serialization mapping impl->String.
   */
  public static String getJsonStr(String subject) {
    return discoverMap()
        .get(subject)
        .getJsonStr();
  }

  /**
   * Get XML serialization mapping impl->String.
   */
  public static String getXmlStr(String subject) {
    return discoverMap()
        .get(subject)
        .getXmlStr();
  }

  /**
   * Get TTLV serialization mapping impl->ByteBuffer.
   */
  public static String getTtlvBuf(String subject) {
    HexFormat hexFormat = HexFormat.of();
    return hexFormat.formatHex(discoverMap()
        .get(subject)
        .getTtlvBuf()
        .array());
  }

  /**
   * Discover all subjects and return their names in a stable order.
   */
  public static List<String> discoverNames() {
    return new ArrayList<>(discoverMap().keySet());
  }
}
