package org.purplebean.kmip.api;

import static org.assertj.core.api.Assertions.assertThat;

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

    assertThat(accumulator.errors())
        .extracting(BatchItemDecodeError::batchItemIndex)
        .containsExactly(1, 3);
    assertThat(accumulator.errors())
        .extracting(BatchItemDecodeError::message)
        .containsExactly("boom", "bang");
  }

  @Test
  @DisplayName("an accumulator with no failures produces an empty error list")
  void noFailuresMeansNoErrors() {
    var accumulator = new BatchItemAccumulator<String>().add("only").add("item");

    assertThat(accumulator.items()).containsExactly("only", "item");
    assertThat(accumulator.errors()).isEmpty();
  }

  @Test
  @DisplayName("items() and errors() are independent snapshots, unaffected by later appends")
  void returnedListsAreSnapshots() {
    var accumulator = new BatchItemAccumulator<String>().add("first");
    var itemsSnapshot = accumulator.items();
    var errorsSnapshot = accumulator.errors();

    accumulator.add(new IllegalStateException("boom"));

    assertThat(itemsSnapshot).containsExactly("first");
    assertThat(errorsSnapshot).isEmpty();
  }
}
