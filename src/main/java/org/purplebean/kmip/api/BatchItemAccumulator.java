package org.purplebean.kmip.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Accumulates a {@code RequestMessage}/{@code ResponseMessage}'s batch items and decode-failure
 * messages together, deriving each failure's index from append order instead of asking the
 * caller to track and pass it by hand.
 *
 * <p>The internal TTLV/JSON/XML deserializers get this correctness property for free: they
 * share a single loop with one running counter, so a decode failure is always tagged with
 * whichever index the loop happens to be on. A caller hand-building a message has no such loop,
 * so computing the index by hand leaves nothing to catch a wrong one. This class gives
 * hand-building callers the same guarantee: call {@link #add(Object)} for each batch item in
 * order, and {@link #add(Throwable)} in place of one that failed, and the indices can never
 * drift out of sync with what was actually appended.
 *
 * <p>Not thread-safe - like the builders it feeds, a single instance is meant to be built up by
 * one thread.
 *
 * <pre>{@code
 * var items = new BatchItemAccumulator<RequestBatchItemStructure>()
 *     .add(firstItem)
 *     .add(someCause)
 *     .add(thirdItem);
 * RequestMessage.builder()
 *     .requestHeader(header)
 *     .requestBatchItems(items.items())
 *     .requestBatchItemErrors(items.errors())
 *     .build();
 * }</pre>
 *
 * @param <T> the batch item type being accumulated
 */
public final class BatchItemAccumulator<T> {

  private int nextIndex;
  private final List<T> items = new ArrayList<>();
  private final Map<Integer, String> errors = new LinkedHashMap<>();

  /**
   * Appends a successfully-built batch item.
   *
   * @param item the batch item to append
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(T item) {
    items.add(item);
    nextIndex++;
    return this;
  }

  /**
   * Appends a placeholder for a batch item that failed to decode, recording a message describing
   * {@code cause} at the position this call occupies in the sequence.
   *
   * @param cause the failure to record
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(Throwable cause) {
    items.add(null);
    errors.put(nextIndex, describe(cause));
    nextIndex++;
    return this;
  }

  /**
   * Returns the accumulated batch items, in append order ({@code null} at any index recorded via
   * {@link #add(Throwable)}).
   *
   * @return a new list of the accumulated batch items
   */
  public List<T> items() {
    return Collections.unmodifiableList(new ArrayList<>(items));
  }

  /**
   * Returns the accumulated decode-failure messages, each keyed by the index it was appended at.
   *
   * @return an unmodifiable view of the accumulated decode-failure messages
   */
  public Map<Integer, String> errors() {
    return Map.copyOf(errors);
  }

  /**
   * Describes a decode failure as a human-readable message: {@code cause}'s message, or its
   * class name if it has none.
   *
   * @param cause the failure to describe
   * @return a human-readable description of {@code cause}
   */
  public static String describe(Throwable cause) {
    return cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
  }
}
