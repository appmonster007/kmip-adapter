package org.purplebean.kmip.benchmark.cache;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Tiny SHA-256 hex-digest helper shared by the subject and shared-infrastructure hashers.
 */
final class Sha256 {

  private Sha256() {
  }

  /**
   * Returns the lower-case hex SHA-256 digest of {@code input} (UTF-8 encoded).
   */
  static String hex(String input) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashed = digest.digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hashed);
    } catch (NoSuchAlgorithmException e) {
      // SHA-256 is guaranteed to be available on every standard JVM.
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
