package org.purplebean.kmip.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Accumulates a {@code RequestMessage}/{@code ResponseMessage}'s batch items and
 * {@link BatchItemDecodeError}s together, deriving each error's
 * {@link BatchItemDecodeError#batchItemIndex()} from append order instead of asking the caller
 * to track and pass it by hand.
 *
 * <p>The internal TTLV/JSON/XML deserializers get this correctness property for free: they
 * share a single loop with one running counter, so a decode failure is always tagged with
 * whichever index the loop happens to be on. A caller hand-building a message has no such loop,
 * so a raw {@code BatchItemDecodeError.of(int, Throwable)} call leaves them to compute the right
 * index themselves, with nothing to catch a wrong one. This class gives hand-building callers
 * the same guarantee: call {@link #add(Object)} for each batch item in order, and
 * {@link #add(Throwable)} in place of one that failed, and the indices can never drift out of
 * sync with what was actually appended.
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
 * <p>This class is not thread-safe, the same way a generated Lombok builder is not: it is meant
 * to be built up by a single thread for a single message, then handed off. Calling {@link #add}
 * from more than one thread without external synchronization can corrupt its internal state or
 * produce indices that no longer reflect real append order; the {@code validate()} checks on the
 * message classes this feeds can catch some symptoms of that (for example two errors that ended
 * up with the same index), but that is incidental, not a substitute for correct single-writer
 * use.
 *
 * @param <T> the batch item type being accumulated
 */
public final class BatchItemAccumulator<T> {

  private final List<T> items = new ArrayList<>();
  private final List<BatchItemDecodeError> errors = new ArrayList<>();

  /**
   * Appends a successfully-built batch item.
   *
   * @param item the batch item to append
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(T item) {
    items.add(item);
    return this;
  }

  /**
   * Appends a placeholder for a batch item that failed to decode, recording {@code cause} as a
   * {@link BatchItemDecodeError} at the position this call occupies in the sequence.
   *
   * @param cause the failure to record
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(Throwable cause) {
    items.add(null);
    errors.add(BatchItemDecodeError.of(items.size() - 1, cause));
    return this;
  }

  /**
   * Returns the accumulated batch items, in append order ({@code null} at any index recorded via
   * {@link #add(Throwable)}).
   *
   * @return an unmodifiable view of the accumulated batch items
   */
  public List<T> items() {
    return Collections.unmodifiableList(new ArrayList<>(items));
  }

  /**
   * Returns the accumulated decode errors, each tagged with the index it was appended at.
   *
   * @return an unmodifiable view of the accumulated decode errors
   */
  public List<BatchItemDecodeError> errors() {
    return List.copyOf(errors);
  }
}
