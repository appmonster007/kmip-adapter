package org.purplebean.kmip.api.exception;

import org.purplebean.kmip.model.core.enumeration.ResultReason;

/**
 * Thrown when a {@link org.purplebean.kmip.api.KmipDataType} is constructed, or a message
 * carrying one is decoded, under a {@link org.purplebean.kmip.api.KmipSpec} that does not
 * support it.
 *
 * <p>This replaces the {@code IllegalArgumentException("Unsupported object type for %s: %s")}
 * historically thrown by every generated model class's {@code validate()} method. Matches the
 * KMIP 1.2-1.4 General Errors table's "Protocol major version mismatch" row, which maps to
 * {@code Invalid Message}.
 */
public class KmipUnsupportedVersionException extends KmipException {

  /**
   * Constructs a new {@link KmipUnsupportedVersionException}.
   *
   * @param message a human-readable description of the failure
   */
  public KmipUnsupportedVersionException(String message) {
    super(message, ResultReason.Standard.INVALID_MESSAGE);
  }
}
