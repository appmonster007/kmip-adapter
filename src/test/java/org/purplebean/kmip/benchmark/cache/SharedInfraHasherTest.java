package org.purplebean.kmip.benchmark.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for {@link SharedInfraHasher}, using a temp copy of just its (fixed, small) file
 * list so a change to any one shared-infrastructure file is shown to flip the hash.
 */
class SharedInfraHasherTest {

  @Test
  void hashIsStableAcrossRepeatedCalls() throws IOException {
    Path root = ProjectPaths.findProjectRoot();
    assertThat(SharedInfraHasher.hash(root)).isEqualTo(SharedInfraHasher.hash(root));
  }

  @Test
  void hashChangesWhenAnySharedInfraFileChanges(@TempDir Path tempDir) throws IOException {
    Path realRoot = ProjectPaths.findProjectRoot();
    for (String relative : SharedInfraHasher.FILES) {
      Path dest = tempDir.resolve(relative);
      Files.createDirectories(dest.getParent());
      Files.copy(realRoot.resolve(relative), dest);
    }

    String before = SharedInfraHasher.hash(tempDir);

    String oneFile = SharedInfraHasher.FILES.get(0);
    Path file = tempDir.resolve(oneFile);
    Files.writeString(file, Files.readString(file, StandardCharsets.UTF_8) + "// touched\n",
        StandardCharsets.UTF_8);

    String after = SharedInfraHasher.hash(tempDir);

    assertThat(after).isNotEqualTo(before);
  }

  @Test
  void treatsMissingFileAsSignificant(@TempDir Path tempDir) throws IOException {
    Path realRoot = ProjectPaths.findProjectRoot();
    for (String relative : SharedInfraHasher.FILES) {
      Path dest = tempDir.resolve(relative);
      Files.createDirectories(dest.getParent());
      Files.copy(realRoot.resolve(relative), dest);
    }
    String before = SharedInfraHasher.hash(tempDir);

    Files.delete(tempDir.resolve(SharedInfraHasher.FILES.get(0)));
    String after = SharedInfraHasher.hash(tempDir);

    assertThat(after).isNotEqualTo(before);
  }
}
