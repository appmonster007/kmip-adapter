package org.purplebean.kmip.codec.ttlv.model.core.structure.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.model.core.enumeration.ResultStatus;
import org.purplebean.kmip.model.core.structure.ProtocolVersion;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseBatchItem;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseHeader;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseMessage;
import org.purplebean.kmip.model.core.structure.response.SimpleResponsePayload;
import org.purplebean.kmip.model.core.type.ProtocolVersionMajor;
import org.purplebean.kmip.model.core.type.ProtocolVersionMinor;
import org.purplebean.kmip.test.suite.AbstractTtlvSerializationTestSuite;

@DisplayName("SimpleResponseMessage Ttlv Serialization Tests")
class SimpleResponseMessageTtlvTest
    extends AbstractTtlvSerializationTestSuite<SimpleResponseMessage> {

  @Override
  protected void setupDefaultSpec() {
    defaultSpec = KmipSpec.UnknownVersion;
  }

  @Override
  public Class<SimpleResponseMessage> type() {
    return SimpleResponseMessage.class;
  }

  @Override
  public SimpleResponseMessage createDefault() {
    return SimpleResponseMessage
        .builder()
        .responseHeader(SimpleResponseHeader
            .builder()
            .protocolVersion(
                ProtocolVersion.of(ProtocolVersionMajor.of(1), ProtocolVersionMinor.of(2)))
            .build())
        .responseBatchItem(SimpleResponseBatchItem
            .builder()
            .resultStatus(ResultStatus.of(ResultStatus.Standard.SUCCESS))
            .responsePayloadStructure(SimpleResponsePayload
                .builder()
                .build())
            .build())
        .responseBatchItemError(null)
        .build();
  }

  @Override
  public SimpleResponseMessage createVariant() {
    return SimpleResponseMessage
        .builder()
        .responseHeader(SimpleResponseHeader
            .builder()
            .protocolVersion(
                ProtocolVersion.of(ProtocolVersionMajor.of(1), ProtocolVersionMinor.of(3)))
            .build())
        .responseBatchItem(SimpleResponseBatchItem
            .builder()
            .resultStatus(ResultStatus.of(ResultStatus.Standard.OPERATION_FAILED))
            .responsePayloadStructure(SimpleResponsePayload
                .builder()
                .build())
            .build())
        .responseBatchItemError(null)
        .build();
  }

  /**
   * SimpleResponseMessage's only real job is carrying ProtocolVersion for the #112 peek; its
   * batch items are internal peek-only scaffolding (see #129) and deliberately decode to empty
   * over TTLV. The real invariant is "header round-trips, nothing throws."
   */
  @Override
  public void performRoundTrip(SimpleResponseMessage original) {
    try {
      var serialized = serialize(original);
      SimpleResponseMessage restored = deserialize(serialized);
      assertThat(restored.getResponseHeader().getProtocolVersion())
          .isEqualTo(original.getResponseHeader().getProtocolVersion());
      assertThat(restored.getResponseBatchItems())
          .hasSize(original.getResponseBatchItems().size());
      restored.getResponseBatchItems().forEach(restoredItem -> {
        SimpleResponseBatchItem item = (SimpleResponseBatchItem) restoredItem;
        assertThat(item.getOperation()).isNull();
        assertThat(item.getResultStatus()).isNull();
        assertThat(item.getResultReason()).isNull();
        assertThat(item.getResultMessage()).isNull();
        assertThat(item.getResponsePayloadStructure()).isNull();
      });
    } catch (Exception e) {
      throw new AssertionError("Round-trip serialization failed", e);
    }
  }
}
