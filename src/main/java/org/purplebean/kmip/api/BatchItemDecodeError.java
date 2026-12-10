package org.purplebean.kmip.api;

import java.util.Objects;
import org.purplebean.kmip.api.exception.KmipException;
import org.purplebean.kmip.model.core.enumeration.ResultReason;

/**
 * Describes a single batch item within a {@code RequestMessage}/{@code ResponseMessage} that
 * failed to decode.
 *
 * <p>This replaces the raw {@link Exception} previously stored alongside each message. An
 * {@link Exception} compares by identity, so a message built fresh never equals a round-tripped
 * copy of itself; a plain record with structural {@code equals()}/{@code hashCode()} does not
 * have that problem, and it stays a simple, serializable value rather than a live stack trace.
 *
 * <p>{@code resultReason} is the {@link ResultReason.Value} a KMIP server would place on the wire
 * (in a {@code ResultStatus=OperationFailed} batch item) for this failure. Per the KMIP 1.2-1.4
 * General Errors table, "Error parsing batch item or payload within batch item" always maps to
 * {@code Invalid Message}, so that is the default; a more specific reason is used when the
 * underlying cause is a {@link KmipException} that already carries one (for example a tag/value
 * that is not registered for the active {@link KmipSpec}).
 *
 * @param batchItemIndex the zero-based position, within the message's batch item list, of the
 *                        item that failed to decode
 * @param message        a human-readable description of the failure
 * @param resultReason    the {@link ResultReason.Value} this failure corresponds to on the wire
 */
public record BatchItemDecodeError(int batchItemIndex, String message,
                                    ResultReason.Value resultReason) {

  /**
   * Validates the record's components.
   */
  public BatchItemDecodeError {
    if (batchItemIndex < 0) {
      throw new IllegalArgumentException("batchItemIndex must not be negative");
    }
    Objects.requireNonNull(message, "message must not be null");
    Objects.requireNonNull(resultReason, "resultReason must not be null");
  }

  /**
   * Builds a {@link BatchItemDecodeError} describing the given failure, defaulting its
   * {@code resultReason} to {@link ResultReason.Standard#INVALID_MESSAGE}.
   *
   * @param batchItemIndex the zero-based position of the failed batch item
   * @param message        a human-readable description of the failure
   * @return a new {@link BatchItemDecodeError}
   */
  public static BatchItemDecodeError of(int batchItemIndex, String message) {
    return new BatchItemDecodeError(batchItemIndex, message, ResultReason.Standard.INVALID_MESSAGE);
  }

  /**
   * Builds a {@link BatchItemDecodeError} describing the given failure.
   *
   * @param batchItemIndex the zero-based position of the failed batch item
   * @param cause          the exception raised while decoding that batch item
   * @return a new {@link BatchItemDecodeError} capturing {@code cause}'s message (or its class
   *     name, if it has none), and {@code cause}'s {@link ResultReason.Value} if it is a
   *     {@link KmipException}, else {@link ResultReason.Standard#INVALID_MESSAGE}
   */
  public static BatchItemDecodeError of(int batchItemIndex, Throwable cause) {
    Objects.requireNonNull(cause, "cause must not be null");
    String description = cause.getMessage() != null
        ? cause.getMessage()
        : cause.getClass().getSimpleName();
    ResultReason.Value reason = (cause instanceof KmipException kmipException)
        ? kmipException.getResultReason()
        : ResultReason.Standard.INVALID_MESSAGE;
    return new BatchItemDecodeError(batchItemIndex, description, reason);
  }
}
