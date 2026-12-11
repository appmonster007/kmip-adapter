package org.purplebean.kmip.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Accumulates a {@code RequestMessage}/{@code ResponseMessage}'s batch items and decode-failure
 * messages together, so the caller is only responsible for processing each item - not for
 * computing or synchronizing the index it ends up at.
 *
 * <p>Two ways to append, matching two different calling patterns:
 *
 * <ul>
 *   <li>{@link #add(Object)} / {@link #add(Throwable)} - for sequential building. The index is
 *       derived from append order, so a single-threaded caller never has to track or pass one by
 *       hand. This is what the internal TTLV/JSON/XML deserializers get for free from their own
 *       loop counter, and what a simple hand-built message should use too.
 *   <li>{@link #set(int, Object)} / {@link #set(int, Throwable)} - for concurrent per-item
 *       processing, where each batch item is dispatched to its own worker (e.g. a thread pool)
 *       and results come back in whatever order the workers finish in. The caller already knows
 *       which request-item index a given task belongs to - it's the position the task was
 *       dispatched at, fixed before any thread starts running - so it passes that index directly
 *       instead of letting completion order decide it. Unlike {@code add}, two {@code set} calls
 *       can land in any order without affecting the result, since each writes to its own
 *       pre-determined slot.
 * </ul>
 *
 * <p>Both styles, and any mix of the two, are safe to call concurrently on the same instance:
 * index-to-slot assignment ({@code add}'s {@link AtomicInteger#getAndIncrement()}) and storage
 * ({@link ConcurrentHashMap}) are both safe for concurrent callers, and the final size tracked
 * for {@link #items()} is a high-water mark over every index written by either method.
 *
 * <pre>{@code
 * // Sequential:
 * var items = new BatchItemAccumulator<RequestBatchItemStructure>()
 *     .add(firstItem)
 *     .add(someCause)
 *     .add(thirdItem);
 *
 * // Concurrent, index known at dispatch time:
 * var results = new BatchItemAccumulator<ResponseBatchItemStructure>();
 * for (int i = 0; i < requestItems.size(); i++) {
 *   int index = i;
 *   pool.submit(() -> {
 *     try {
 *       results.set(index, process(requestItems.get(index)));
 *     } catch (Exception e) {
 *       results.set(index, e);
 *     }
 *   });
 * }
 * }</pre>
 *
 * @param <T> the batch item type being accumulated
 */
public final class BatchItemAccumulator<T> {

  private final AtomicInteger nextIndex = new AtomicInteger();
  private final AtomicInteger size = new AtomicInteger();
  private final Map<Integer, T> items = new ConcurrentHashMap<>();
  private final Map<Integer, String> errors = new ConcurrentHashMap<>();

  /**
   * Appends a successfully-built batch item, deriving its index from append order.
   *
   * @param item the batch item to append
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(T item) {
    return set(nextIndex.getAndIncrement(), item);
  }

  /**
   * Appends a placeholder for a batch item that failed to decode, deriving its index from append
   * order and recording a message describing {@code cause}.
   *
   * @param cause the failure to record
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> add(Throwable cause) {
    return set(nextIndex.getAndIncrement(), cause);
  }

  /**
   * Records a successfully-processed batch item at a caller-supplied index, for use when the
   * index is already known (e.g. the position a concurrent task was dispatched at) rather than
   * derived from call order.
   *
   * @param index the index to record {@code item} at
   * @param item the batch item to record
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> set(int index, T item) {
    items.put(index, item);
    errors.remove(index);
    bumpSize(index);
    return this;
  }

  /**
   * Records a decode/processing failure at a caller-supplied index, for use when the index is
   * already known rather than derived from call order.
   *
   * @param index the index to record the failure at
   * @param cause the failure to record
   * @return this accumulator, for chaining
   */
  public BatchItemAccumulator<T> set(int index, Throwable cause) {
    errors.put(index, describe(cause));
    items.remove(index);
    bumpSize(index);
    return this;
  }

  private void bumpSize(int index) {
    size.getAndAccumulate(index + 1, Math::max);
  }

  /**
   * Returns the accumulated batch items, indexed by position ({@code null} at any index recorded
   * via {@link #add(Throwable)}/{@link #set(int, Throwable)}).
   *
   * @return a new list of the accumulated batch items
   */
  public List<T> items() {
    List<T> result = new ArrayList<>(size.get());
    for (int i = 0; i < size.get(); i++) {
      result.add(items.get(i));
    }
    return result;
  }

  /**
   * Returns the accumulated decode-failure messages, each keyed by the index it was recorded at.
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
