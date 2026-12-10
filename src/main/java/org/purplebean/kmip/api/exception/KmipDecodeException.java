package org.purplebean.kmip.api.exception;

import org.purplebean.kmip.model.core.enumeration.ResultReason;

/**
 * Thrown when a batch item (or its payload) cannot be decoded from the wire at all, before it
 * ever becomes a {@code RequestBatchItemStructure}/{@code ResponseBatchItemStructure} object.
 *
 * <p>Matches the KMIP 1.2-1.4 General Errors table's "Error parsing batch item or payload within
 * batch item" row, which maps to {@code Invalid Message}.
 */
public class KmipDecodeException extends KmipException {

  /**
   * Constructs a new {@link KmipDecodeException} wrapping the underlying decode failure.
   *
   * @param message a human-readable description of the failure
   * @param cause   the underlying decode failure
   */
  public KmipDecodeException(String message, Throwable cause) {
    super(message, ResultReason.Standard.INVALID_MESSAGE, cause);
  }
}
