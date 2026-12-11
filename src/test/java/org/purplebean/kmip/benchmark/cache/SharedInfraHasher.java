package org.purplebean.kmip.benchmark.cache;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Hashes the shared codec machinery that every benchmark subject depends on, regardless of its
 * own individual hash.
 *
 * <p>When this hash changes (e.g. someone edits {@code TtlvMapper}, a registry-lookup base class,
 * or the shared {@code KmipContext}), it can silently change the behavior or performance of every
 * single KMIP type, so {@link ChangeDetector} treats a shared-infrastructure change as
 * "invalidate everything" rather than trying to track the blast radius per type.
 */
public final class SharedInfraHasher {

  private SharedInfraHasher() {
  }

  /**
   * Source files (relative to the project root) whose content participates in the shared
   * infrastructure hash. Kept as an explicit, reviewable list rather than a package scan so a PR
   * that adds a new shared base class has to deliberately add it here.
   */
  public static final List<String> FILES = List.of(
      // Context / registry plumbing every (de)serializer relies on.
      "src/main/java/org/purplebean/kmip/api/KmipContext.java",
      "src/main/java/org/purplebean/kmip/api/KmipDataType.java",
      "src/main/java/org/purplebean/kmip/api/KmipInitializer.java",
      "src/main/java/org/purplebean/kmip/api/KmipTag.java",
      "src/main/java/org/purplebean/kmip/api/EncodingType.java",
      // Codec manager + mapper factories.
      "src/main/java/org/purplebean/kmip/codec/KmipCodecManager.java",
      // TTLV mapper/module machinery.
      "src/main/java/org/purplebean/kmip/codec/ttlv/mapper/TtlvMapper.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/mapper/TtlvSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/mapper/TtlvDeserializer.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/mapper/TtlvModule.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/KmipTtlvModule.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/TtlvObject.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/TtlvConstants.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/serializer/api/"
          + "KmipDataTypeTtlvSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/serializer/api/"
          + "AbstractKmipDataTypeTtlvSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/deserializer/api/"
          + "KmipDataTypeTtlvDeserializer.java",
      "src/main/java/org/purplebean/kmip/codec/ttlv/deserializer/api/"
          + "AbstractKmipDataTypeTtlvDeserializer.java",
      // JSON module + base (de)serializers.
      "src/main/java/org/purplebean/kmip/codec/json/KmipJsonModule.java",
      "src/main/java/org/purplebean/kmip/codec/json/serializer/api/"
          + "KmipDataTypeJsonSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/json/deserializer/api/"
          + "KmipDataTypeJsonDeserializer.java",
      // XML module + base (de)serializers.
      "src/main/java/org/purplebean/kmip/codec/xml/KmipXmlModule.java",
      "src/main/java/org/purplebean/kmip/codec/xml/serializer/api/"
          + "KmipDataTypeXmlSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/xml/serializer/api/"
          + "AbstractKmipDataTypeXmlSerializer.java",
      "src/main/java/org/purplebean/kmip/codec/xml/deserializer/api/"
          + "KmipDataTypeXmlDeserializer.java",
      "src/main/java/org/purplebean/kmip/codec/xml/deserializer/api/"
          + "AbstractKmipDataTypeXmlDeserializer.java",
      // The benchmark harness itself: a change here affects what/how every subject is measured.
      "src/test/java/org/purplebean/kmip/benchmark/KmipSerializationBenchmark.java",
      "src/test/java/org/purplebean/kmip/benchmark/api/KmipBenchmarkSubject.java");

  /**
   * Computes the SHA-256 (hex) hash of all {@link #FILES}, concatenated in the fixed order above.
   */
  public static String hash(Path projectRoot) throws IOException {
    StringBuilder combined = new StringBuilder();
    for (String relative : FILES) {
      Path file = projectRoot.resolve(relative);
      combined
          .append(relative)
          .append(':');
      if (Files.exists(file)) {
        combined.append(Files.readString(file, StandardCharsets.UTF_8));
      } else {
        combined
            .append("MISSING:")
            .append(file);
      }
      combined.append('\u0000');
    }
    return Sha256.hex(combined.toString());
  }
}
