package org.purplebean.kmip.api.exception;

import org.purplebean.kmip.model.core.enumeration.ResultReason;

/**
 * Base type for exceptions raised by this library's own codec/model layer (version/support
 * checks, registry lookups, decode failures, ...).
 *
 * <p>Unlike the plain {@link IllegalArgumentException}/{@link java.util.NoSuchElementException}
 * these replace, every {@link KmipException} carries the {@link ResultReason.Value} that most
 * closely matches the failure, as defined by the KMIP specification's error-handling tables
 * (e.g. "Error parsing batch item or payload within batch item" / "Message cannot be parsed" /
 * "Protocol major version mismatch" all map to {@code Invalid Message} in KMIP 1.2-1.4's General
 * Errors table). This lets code that builds an actual KMIP response map a caught failure straight
 * onto the wire ({@code ResultStatus=OperationFailed}, {@code ResultReason=<this value>}) without
 * re-deriving it from a free-text message.
 *
 * <p>This class, and its subclasses in this package, are a new, intentionally small hierarchy.
 * Most of the codebase (including most generated model classes) still throws plain
 * {@code IllegalArgumentException}/{@code NoSuchElementException} for the same conditions; this
 * hierarchy is meant to be adopted incrementally, starting with the code generator templates
 * (so all newly generated classes use it) and the request/response message classes touched by
 * batch-item decode handling.
 */
public abstract class KmipException extends RuntimeException {

  private final ResultReason.Value resultReason;

  /**
   * Constructs a new {@link KmipException}.
   *
   * @param message      a human-readable description of the failure
   * @param resultReason the {@link ResultReason.Value} this failure corresponds to on the wire
   */
  protected KmipException(String message, ResultReason.Value resultReason) {
    super(message);
    this.resultReason = resultReason;
  }

  /**
   * Constructs a new {@link KmipException} wrapping an underlying cause.
   *
   * @param message      a human-readable description of the failure
   * @param resultReason the {@link ResultReason.Value} this failure corresponds to on the wire
   * @param cause        the underlying cause
   */
  protected KmipException(String message, ResultReason.Value resultReason, Throwable cause) {
    super(message, cause);
    this.resultReason = resultReason;
  }

  /**
   * Returns the {@link ResultReason.Value} this failure corresponds to on the wire.
   *
   * @return the {@link ResultReason.Value}, never {@code null}
   */
  public ResultReason.Value getResultReason() {
    return resultReason;
  }
}
