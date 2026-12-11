package org.purplebean.kmip.codec.ttlv.model.core.structure.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.purplebean.kmip.model.core.structure.ProtocolVersion;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestBatchItem;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestHeader;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestMessage;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestPayload;
import org.purplebean.kmip.test.suite.AbstractTtlvSerializationTestSuite;

@DisplayName("SimpleRequestMessage TTLV Serialization")
class SimpleRequestMessageTtlvTest
    extends AbstractTtlvSerializationTestSuite<SimpleRequestMessage> {

  @Override
  public Class<SimpleRequestMessage> type() {
    return SimpleRequestMessage.class;
  }

  @Override
  public SimpleRequestMessage createDefault() {
    SimpleRequestHeader header = SimpleRequestHeader
        .builder()
        .protocolVersion(ProtocolVersion.of(1, 2))
        .build();
    SimpleRequestBatchItem item = SimpleRequestBatchItem
        .builder()
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();
    return SimpleRequestMessage
        .builder()
        .requestHeader(header)
        .requestBatchItem(item)
        .requestBatchItemError(null)
        .build();
  }

  @Override
  public SimpleRequestMessage createVariant() {
    SimpleRequestHeader header = SimpleRequestHeader
        .builder()
        .protocolVersion(ProtocolVersion.of(2, 0))
        .build();
    SimpleRequestBatchItem item = SimpleRequestBatchItem
        .builder()
        .requestPayloadStructure(SimpleRequestPayload.of())
        .build();
    return SimpleRequestMessage
        .builder()
        .requestHeader(header)
        .requestBatchItem(item)
        .requestBatchItemError(null)
        .build();
  }

  @Override
  public boolean unsupportedSpecShouldFailSerialize() {
    return false; // model supports UnsupportedVersion
  }

  /**
   * SimpleRequestMessage's only real job is carrying ProtocolVersion for the #112 peek; its
   * batch items are internal peek-only scaffolding (see #129) and deliberately decode to empty
   * over TTLV. The real invariant is "header round-trips, nothing throws."
   */
  @Override
  public void performRoundTrip(SimpleRequestMessage original) {
    try {
      var serialized = serialize(original);
      SimpleRequestMessage restored = deserialize(serialized);
      assertThat(restored.getRequestHeader().getProtocolVersion())
          .isEqualTo(original.getRequestHeader().getProtocolVersion());
      assertThat(restored.getRequestBatchItems()).hasSize(original.getRequestBatchItems().size());
      restored.getRequestBatchItems().forEach(restoredItem -> {
        SimpleRequestBatchItem item = (SimpleRequestBatchItem) restoredItem;
        assertThat(item.getOperation()).isNull();
        assertThat(item.getRequestPayloadStructure()).isNull();
      });
    } catch (Exception e) {
      throw new AssertionError("Round-trip serialization failed", e);
    }
  }
}
