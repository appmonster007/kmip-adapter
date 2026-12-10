package org.purplebean.kmip.benchmark.cache;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Best-effort lookup of the current git commit SHA, used to stamp
 * {@link BenchmarkCacheEntry#lastMeasuredCommit}. Returns {@code null} rather than throwing when
 * git is unavailable or the directory is not a git checkout (e.g. a source tarball).
 */
public final class GitInfo {

  private GitInfo() {
  }

  /**
   * Returns the current {@code HEAD} commit SHA under {@code projectRoot}, or {@code null} if it
   * cannot be determined (git missing, not a repo, timeout, etc).
   */
  public static String currentCommit(Path projectRoot) {
    try {
      Process process = new ProcessBuilder("git", "rev-parse", "HEAD")
          .directory(projectRoot.toFile())
          .redirectErrorStream(true)
          .start();
      byte[] output = process.getInputStream().readAllBytes();
      boolean finished = process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
      if (!finished || process.exitValue() != 0) {
        return null;
      }
      String sha = new String(output, StandardCharsets.UTF_8).trim();
      return sha.isEmpty() ? null : sha;
    } catch (Exception e) {
      return null;
    }
  }
}
