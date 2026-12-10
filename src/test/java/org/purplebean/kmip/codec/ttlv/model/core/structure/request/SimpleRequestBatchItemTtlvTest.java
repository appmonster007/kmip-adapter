package org.purplebean.kmip.codec.ttlv.model.core.structure.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.model.core.enumeration.Operation;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestBatchItem;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestPayload;
import org.purplebean.kmip.test.suite.AbstractTtlvSerializationTestSuite;

@DisplayName("SimpleRequestBatchItem TTLV Serialization")
class SimpleRequestBatchItemTtlvTest
    extends AbstractTtlvSerializationTestSuite<SimpleRequestBatchItem> {

  @Override
  public Class<SimpleRequestBatchItem> type() {
    return SimpleRequestBatchItem.class;
  }

  @Override
  public SimpleRequestBatchItem createDefault() {
    return SimpleRequestBatchItem
        .builder()
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();
  }

  @Override
  public SimpleRequestBatchItem createVariant() {
    return SimpleRequestBatchItem
        .builder()
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();
  }

  @Override
  public boolean unsupportedSpecShouldFailSerialize() {
    return false; // model supports UnsupportedVersion
  }

  @Test
  @DisplayName("TTLV decode with a populated Operation field does not throw (regression for #129)")
  void decodeWithOperationFieldDoesNotThrow() throws Exception {
    SimpleRequestBatchItem withOperation = SimpleRequestBatchItem
        .builder()
        .operation(Operation.of(Operation.Standard.CREATE))
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();

    var serialized = serialize(withOperation);
    SimpleRequestBatchItem decoded = deserialize(serialized);

    // Operation is deliberately not decoded by this internal peek-only structure (see #129);
    // only the payload, which the real peek pass relies on, round-trips. The key regression
    // guard is that decoding a batch item with a populated Operation field does not throw.
    assertThat(decoded.getRequestPayloadStructure())
        .isEqualTo(withOperation.getRequestPayloadStructure());
  }
}
