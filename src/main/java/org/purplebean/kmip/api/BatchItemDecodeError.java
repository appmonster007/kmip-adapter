package org.purplebean.kmip.api;

import java.util.Objects;

/**
 * Describes a single batch item within a {@code RequestMessage}/{@code ResponseMessage} that
 * failed to decode.
 *
 * <p>This replaces the raw {@link Exception} previously stored alongside each message. An
 * {@link Exception} compares by identity, so a message built fresh never equals a round-tripped
 * copy of itself; a plain record with structural {@code equals()}/{@code hashCode()} does not
 * have that problem, and it stays a simple, serializable value rather than a live stack trace.
 *
 * @param batchItemIndex the zero-based position, within the message's batch item list, of the
 *                        item that failed to decode
 * @param message        a human-readable description of the failure
 */
public record BatchItemDecodeError(int batchItemIndex, String message) {

  /**
   * Validates the record's components.
   */
  public BatchItemDecodeError {
    if (batchItemIndex < 0) {
      throw new IllegalArgumentException("batchItemIndex must not be negative");
    }
    Objects.requireNonNull(message, "message must not be null");
  }

  /**
   * Builds a {@link BatchItemDecodeError} describing the given failure.
   *
   * @param batchItemIndex the zero-based position of the failed batch item
   * @param message        a human-readable description of the failure
   * @return a new {@link BatchItemDecodeError}
   */
  public static BatchItemDecodeError of(int batchItemIndex, String message) {
    return new BatchItemDecodeError(batchItemIndex, message);
  }

  /**
   * Builds a {@link BatchItemDecodeError} describing the given failure.
   *
   * @param batchItemIndex the zero-based position of the failed batch item
   * @param cause          the exception raised while decoding that batch item
   * @return a new {@link BatchItemDecodeError} capturing {@code cause}'s message (or its class
   *     name, if it has none)
   */
  public static BatchItemDecodeError of(int batchItemIndex, Throwable cause) {
    Objects.requireNonNull(cause, "cause must not be null");
    String description = cause.getMessage() != null
        ? cause.getMessage()
        : cause.getClass().getSimpleName();
    return new BatchItemDecodeError(batchItemIndex, description);
  }
}
