package org.purplebean.kmip.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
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
}
