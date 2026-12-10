package org.purplebean.kmip.benchmark.cache;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Locates the project root directory (the one containing {@code pom.xml}) regardless of the
 * working directory the JVM was started from (Maven's {@code exec:java}, an IDE run
 * configuration, or a plain {@code java -cp ...} invocation all set {@code user.dir} slightly
 * differently).
 */
public final class ProjectPaths {

  private ProjectPaths() {
  }

  /**
   * Walks up from the current working directory until a {@code pom.xml} is found, falling back
   * to the working directory itself if none is found.
   */
  public static Path findProjectRoot() {
    Path dir = Paths.get("").toAbsolutePath();
    Path cursor = dir;
    while (cursor != null) {
      if (Files.exists(cursor.resolve("pom.xml"))) {
        return cursor;
      }
      cursor = cursor.getParent();
    }
    return dir;
  }
}
