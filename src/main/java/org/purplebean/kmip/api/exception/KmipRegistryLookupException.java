package org.purplebean.kmip.api.exception;

import org.purplebean.kmip.model.core.enumeration.ResultReason;

/**
 * Thrown when a tag, encoding type, or enumeration value cannot be resolved against this
 * library's registries for the currently active {@link org.purplebean.kmip.api.KmipSpec} (for
 * example, an unregistered TTLV tag, or a name/value with no matching enumeration constant).
 *
 * <p>This replaces the {@code NoSuchElementException} historically thrown by generated
 * {@code fromName}/{@code fromValue} lookups and by the codec's class-registry lookups. Matches
 * the KMIP General Errors table's "unknown field" row, which maps to {@code Invalid Field}.
 */
public class KmipRegistryLookupException extends KmipException {

  /**
   * Constructs a new {@link KmipRegistryLookupException}.
   *
   * @param message a human-readable description of the failure
   */
  public KmipRegistryLookupException(String message) {
    super(message, ResultReason.Standard.INVALID_FIELD);
  }
}
