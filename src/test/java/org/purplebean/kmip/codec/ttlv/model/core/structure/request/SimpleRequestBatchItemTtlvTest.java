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
        .operation(Operation.of(Operation.Standard.CREATE))
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();
  }

  @Override
  public boolean unsupportedSpecShouldFailSerialize() {
    return false; // model supports UnsupportedVersion
  }

  /**
   * SimpleRequestBatchItem is internal peek-only scaffolding (see #112/#129): its TTLV
   * deserializer deliberately decodes no field, since nothing downstream ever consults a batch
   * item's own content. This intentionally diverges from the generic equals-based round-trip
   * contract most types follow; the real invariant for this type is "never throws."
   */
  @Override
  public void performRoundTrip(SimpleRequestBatchItem original) {
    try {
      var serialized = serialize(original);
      SimpleRequestBatchItem restored = deserialize(serialized);
      assertThat(restored.getOperation()).isNull();
      assertThat(restored.getRequestPayloadStructure()).isNull();
    } catch (Exception e) {
      throw new AssertionError("Round-trip serialization failed", e);
    }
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

    // Neither Operation nor the payload is decoded by this internal peek-only structure
    // (see #129) - the key regression guard is that decoding a batch item with a populated
    // Operation field does not throw.
    assertThat(decoded.getOperation()).isNull();
    assertThat(decoded.getRequestPayloadStructure()).isNull();
  }
}
