package org.purplebean.kmip.benchmark.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.purplebean.kmip.benchmark.subjects.model.core.enumeration.AlternativeNameTypeBenchmarkSubject;
import org.purplebean.kmip.benchmark.subjects.model.core.structure.AttestationCredentialBenchmarkSubject;

/**
 * Unit tests for {@link SubjectContentHasher}.
 *
 * <p>Rather than operating on the real, full source tree, {@link #isolatedFixtureRoot} copies
 * only the handful of files a given subject's hash actually depends on (its own class, its model
 * class, and the resolved TTLV/JSON/XML serializer/deserializer classes) into a small temp
 * directory. That keeps the "does editing one of these files change the hash" tests fast and
 * precise, with no risk of unrelated MISSING_FILE noise from files the test never touches.
 */
class SubjectContentHasherTest {

  @Test
  void hashIsStableAcrossRepeatedCalls() throws Exception {
    AlternativeNameTypeBenchmarkSubject subject = new AlternativeNameTypeBenchmarkSubject();
    Path projectRoot = ProjectPaths.findProjectRoot();

    String first = SubjectContentHasher.hash(subject, projectRoot);
    String second = SubjectContentHasher.hash(subject, projectRoot);

    assertThat(first).isNotBlank();
    assertThat(first).isEqualTo(second);
  }

  @Test
  void differentSubjectsHaveDifferentHashes() throws Exception {
    AlternativeNameTypeBenchmarkSubject a = new AlternativeNameTypeBenchmarkSubject();
    AttestationCredentialBenchmarkSubject b = new AttestationCredentialBenchmarkSubject();
    Path projectRoot = ProjectPaths.findProjectRoot();

    assertThat(SubjectContentHasher.hash(a, projectRoot))
        .isNotEqualTo(SubjectContentHasher.hash(b, projectRoot));
  }

  @Test
  void hashChangesWhenTheResolvedTtlvSerializerSourceChanges(@TempDir Path tempDir)
      throws Exception {
    AlternativeNameTypeBenchmarkSubject subject = new AlternativeNameTypeBenchmarkSubject();
    Path realRoot = ProjectPaths.findProjectRoot();
    Class<?> ttlvSerializer =
        CodecResolver.resolveSerializer(CodecResolver.Format.TTLV, subject.getType());
    assertThat(ttlvSerializer).isNotNull();

    isolatedFixtureRoot(tempDir, realRoot, subject, ttlvSerializer);

    String before = SubjectContentHasher.hash(subject, tempDir);
    appendTo(tempDir, "src/main/java/" + ttlvSerializer
        .getName()
        .replace('.', '/') + ".java", "// perturbed for test\n");
    String after = SubjectContentHasher.hash(subject, tempDir);

    assertThat(after).isNotEqualTo(before);
  }

  @Test
  void hashChangesWhenOnlyTheBenchmarkSubjectClassItselfChanges(@TempDir Path tempDir)
      throws Exception {
    AlternativeNameTypeBenchmarkSubject subject = new AlternativeNameTypeBenchmarkSubject();
    Path realRoot = ProjectPaths.findProjectRoot();

    isolatedFixtureRoot(tempDir, realRoot, subject, null);

    String before = SubjectContentHasher.hash(subject, tempDir);
    appendTo(tempDir, "src/test/java/" + subject
        .getClass()
        .getName()
        .replace('.', '/') + ".java", "// fixture data changed\n");
    String after = SubjectContentHasher.hash(subject, tempDir);

    assertThat(after).isNotEqualTo(before);
  }

  /**
   * Copies, into {@code tempDir}, exactly the files {@link SubjectContentHasher} reads for
   * {@code subject}: its own class, its model class, and every resolved TTLV/JSON/XML
   * serializer/deserializer class. {@code extraClassAlreadyIncluded} is accepted purely so
   * callers can assert it was resolved before isolating the fixture; it does not change what is
   * copied.
   */
  private static void isolatedFixtureRoot(Path tempDir, Path realRoot,
      AlternativeNameTypeBenchmarkSubject subject, Class<?> extraClassAlreadyIncluded)
      throws IOException {
    List<String> relativePaths = new ArrayList<>();
    relativePaths.add("src/test/java/" + subject
        .getClass()
        .getName()
        .replace('.', '/') + ".java");
    relativePaths.add("src/main/java/" + subject
        .getType()
        .getName()
        .replace('.', '/') + ".java");
    for (Class<?> codecClass : SubjectContentHasher.resolvedCodecClasses(subject)) {
      if (codecClass != null) {
        relativePaths.add("src/main/java/" + codecClass
            .getName()
            .replace('.', '/') + ".java");
      }
    }

    for (String relative : relativePaths) {
      Path source = realRoot.resolve(relative);
      Path dest = tempDir.resolve(relative);
      Files.createDirectories(dest.getParent());
      Files.copy(source, dest);
    }
  }

  private static void appendTo(Path root, String relativePath, String suffix)
      throws IOException {
    Path file = root.resolve(relativePath);
    String content = Files.readString(file, StandardCharsets.UTF_8);
    Files.writeString(file, content + suffix, StandardCharsets.UTF_8);
  }
}
