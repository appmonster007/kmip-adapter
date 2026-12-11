package org.purplebean.kmip.benchmark.cache;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;

/**
 * Computes the per-subject content hash used to decide whether a benchmark subject needs to be
 * re-measured.
 *
 * <p>The hash changes if and only if the source of any of the following changes:
 * <ul>
 *   <li>the benchmark subject class itself (so a fixture/sample-data change still triggers a
 *       rerun even if the type's own production code did not change);</li>
 *   <li>the KMIP model class the subject wraps;</li>
 *   <li>whichever TTLV/JSON/XML serializer and deserializer classes are actually resolved (via
 *       {@link CodecResolver}, i.e. the real runtime wiring) for that model class.</li>
 * </ul>
 *
 * <p>Shared codec machinery (the mappers, modules, and base classes every subject depends on) is
 * deliberately <strong>not</strong> part of this hash; it is tracked separately by
 * {@link SharedInfraHasher} and, when it changes, invalidates every subject regardless of its
 * individual hash.
 */
public final class SubjectContentHasher {

  private SubjectContentHasher() {
  }

  /**
   * Computes the SHA-256 (hex) content hash for {@code subject}.
   *
   * @param subject     the benchmark subject to hash
   * @param projectRoot the project root (containing {@code src/main/java} and
   *                     {@code src/test/java})
   */
  public static String hash(KmipBenchmarkSubject<?> subject, Path projectRoot)
      throws IOException {
    Class<?> modelType = subject.getType();
    StringBuilder combined = new StringBuilder();

    appendSource(combined, projectRoot, "src/test/java", subject.getClass());
    appendSource(combined, projectRoot, "src/main/java", modelType);

    for (CodecResolver.Format format : CodecResolver.Format.values()) {
      appendSource(combined, projectRoot, "src/main/java",
          CodecResolver.resolveSerializer(format, modelType));
      appendSource(combined, projectRoot, "src/main/java",
          CodecResolver.resolveDeserializer(format, modelType));
    }

    return Sha256.hex(combined.toString());
  }

  /**
   * Returns the resolved codec classes (serializer and deserializer, for all three formats) that
   * fed into this subject's hash, for diagnostics/dry-run reporting. Entries may be {@code null}
   * when a format has no handler for this type.
   */
  public static List<Class<?>> resolvedCodecClasses(KmipBenchmarkSubject<?> subject) {
    Class<?> modelType = subject.getType();
    return java.util.Arrays.asList(
        CodecResolver.resolveSerializer(CodecResolver.Format.TTLV, modelType),
        CodecResolver.resolveDeserializer(CodecResolver.Format.TTLV, modelType),
        CodecResolver.resolveSerializer(CodecResolver.Format.JSON, modelType),
        CodecResolver.resolveDeserializer(CodecResolver.Format.JSON, modelType),
        CodecResolver.resolveSerializer(CodecResolver.Format.XML, modelType),
        CodecResolver.resolveDeserializer(CodecResolver.Format.XML, modelType));
  }

  private static void appendSource(StringBuilder combined, Path projectRoot, String sourceRoot,
      Class<?> clazz) throws IOException {
    if (clazz == null) {
      combined
          .append("MISSING_CLASS")
          .append('\u0000');
      return;
    }
    Path file = sourcePathOf(projectRoot, sourceRoot, clazz);
    String content = Files.exists(file)
        ? Files.readString(file, StandardCharsets.UTF_8)
        : "MISSING_FILE:" + file;
    combined
        .append(clazz.getName())
        .append(':')
        .append(content)
        .append('\u0000');
  }

  private static Path sourcePathOf(Path projectRoot, String sourceRoot, Class<?> clazz) {
    String relative = clazz.getName().replace('.', '/') + ".java";
    return projectRoot.resolve(sourceRoot).resolve(relative);
  }
}
