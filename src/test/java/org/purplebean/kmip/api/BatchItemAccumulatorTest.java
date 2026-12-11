package org.purplebean.kmip.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BatchItemAccumulator")
class BatchItemAccumulatorTest {

  @Test
  @DisplayName("items() preserves append order, with null at a failed position")
  void itemsPreservesAppendOrder() {
    var accumulator = new BatchItemAccumulator<String>()
        .add("first")
        .add(new IllegalStateException("boom"))
        .add("third");

    assertThat(accumulator.items()).containsExactly("first", null, "third");
  }

  @Test
  @DisplayName("errors() tags each failure with the index it was appended at")
  void errorsAreTaggedWithAppendIndex() {
    var accumulator = new BatchItemAccumulator<String>()
        .add("first")
        .add(new IllegalStateException("boom"))
        .add("third")
        .add(new IllegalArgumentException("bang"));

    assertThat(accumulator.errors()).containsExactlyInAnyOrderEntriesOf(
        Map.of(1, "boom", 3, "bang"));
  }

  @Test
  @DisplayName("an accumulator with no failures produces an empty error map")
  void noFailuresMeansNoErrors() {
    var accumulator = new BatchItemAccumulator<String>().add("only").add("item");

    assertThat(accumulator.items()).containsExactly("only", "item");
    assertThat(accumulator.errors()).isEmpty();
  }

  @Test
  @DisplayName("set() places a value at the given index regardless of call order")
  void setPlacesValueAtGivenIndex() {
    var accumulator = new BatchItemAccumulator<String>();

    accumulator.set(2, "third");
    accumulator.set(0, "first");
    accumulator.set(1, new IllegalStateException("boom"));

    assertThat(accumulator.items()).containsExactly("first", null, "third");
    assertThat(accumulator.errors()).containsExactly(Map.entry(1, "boom"));
  }

  @Test
  @DisplayName("set() at a repeated index overwrites the previous value, same as any Map")
  void duplicateIndexOverwritesPreviousValue() {
    var accumulator = new BatchItemAccumulator<String>();

    accumulator.set(0, "first");
    accumulator.set(0, "second");

    assertThat(accumulator.items()).containsExactly("second");
    assertThat(accumulator.errors()).isEmpty();
  }

  @Test
  @DisplayName("set() at a repeated index also clears whatever the other kind left there")
  void duplicateIndexAcrossKindsLeavesExactlyOne() {
    var accumulator = new BatchItemAccumulator<String>();

    accumulator.set(0, "first");
    accumulator.set(0, new IllegalStateException("boom"));

    assertThat(accumulator.items()).containsExactly((String) null);
    assertThat(accumulator.errors()).containsExactly(Map.entry(0, "boom"));

    accumulator.set(0, "second");

    assertThat(accumulator.items()).containsExactly("second");
    assertThat(accumulator.errors()).isEmpty();
  }

  @Test
  @DisplayName("concurrent set() calls at known indices land correctly regardless of finish order")
  void concurrentSetCallsAreSafe() throws InterruptedException {
    int taskCount = 50;
    var accumulator = new BatchItemAccumulator<Integer>();
    ExecutorService pool = Executors.newFixedThreadPool(taskCount);
    CountDownLatch ready = new CountDownLatch(taskCount);
    CountDownLatch go = new CountDownLatch(1);
    try {
      List<Integer> indices = IntStream.range(0, taskCount).boxed().toList();
      // Dispatch in reverse order, so the index known at dispatch time never matches arrival
      // order if results were (incorrectly) collected via append order instead of set().
      indices.reversed().forEach(index -> pool.submit(() -> {
        ready.countDown();
        try {
          go.await();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          return;
        }
        if (index % 2 == 0) {
          accumulator.set(index, index);
        } else {
          accumulator.set(index, new RuntimeException("failed-" + index));
        }
      }));
      ready.await();
      go.countDown();
    } finally {
      pool.shutdown();
      pool.awaitTermination(10, TimeUnit.SECONDS);
    }

    List<Integer> items = accumulator.items();
    Map<Integer, String> errors = accumulator.errors();
    assertThat(items).hasSize(taskCount);
    for (int i = 0; i < taskCount; i++) {
      if (i % 2 == 0) {
        assertThat(items.get(i)).as("index %d should hold its own value", i).isEqualTo(i);
      } else {
        assertThat(errors.get(i))
            .as("index %d should hold its own failure", i)
            .isEqualTo("failed-" + i);
      }
    }
  }
}
