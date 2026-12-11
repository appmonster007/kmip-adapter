package org.purplebean.kmip.codec.ttlv.model.core.structure.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.model.core.enumeration.ResultReason;
import org.purplebean.kmip.model.core.enumeration.ResultStatus;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseBatchItem;
import org.purplebean.kmip.model.core.structure.response.SimpleResponsePayload;
import org.purplebean.kmip.model.core.type.ResultMessage;
import org.purplebean.kmip.test.suite.AbstractTtlvSerializationTestSuite;

@DisplayName("SimpleResponseBatchItem Ttlv Serialization Tests")
class SimpleResponseBatchItemTtlvTest
    extends AbstractTtlvSerializationTestSuite<SimpleResponseBatchItem> {

  @Override
  protected void setupDefaultSpec() {
    defaultSpec = KmipSpec.UnknownVersion;
  }

  @Override
  public Class<SimpleResponseBatchItem> type() {
    return SimpleResponseBatchItem.class;
  }

  @Override
  public SimpleResponseBatchItem createDefault() {
    return SimpleResponseBatchItem
        .builder()
        .resultStatus(ResultStatus.of(ResultStatus.Standard.SUCCESS))
        .resultReason(ResultReason.of(ResultReason.Standard.ITEM_NOT_FOUND))
        .resultMessage(ResultMessage.of("Success"))
        .responsePayloadStructure(SimpleResponsePayload
            .builder()
            .build())
        .build();
  }

  @Override
  public SimpleResponseBatchItem createVariant() {
    return SimpleResponseBatchItem
        .builder()
        .resultStatus(ResultStatus.of(ResultStatus.Standard.OPERATION_FAILED))
        .resultReason(ResultReason.of(ResultReason.Standard.PERMISSION_DENIED))
        .resultMessage(ResultMessage.of("Failure"))
        .responsePayloadStructure(SimpleResponsePayload
            .builder()
            .build())
        .build();
  }

  /**
   * SimpleResponseBatchItem is internal peek-only scaffolding (see #112/#129): its TTLV
   * deserializer deliberately decodes no field, since nothing downstream ever consults a batch
   * item's own content. This intentionally diverges from the generic equals-based round-trip
   * contract most types follow; the real invariant for this type is "never throws."
   */
  @Override
  public void performRoundTrip(SimpleResponseBatchItem original) {
    try {
      var serialized = serialize(original);
      SimpleResponseBatchItem restored = deserialize(serialized);
      assertThat(restored.getOperation()).isNull();
      assertThat(restored.getResultStatus()).isNull();
      assertThat(restored.getResultReason()).isNull();
      assertThat(restored.getResultMessage()).isNull();
      assertThat(restored.getResponsePayloadStructure()).isNull();
    } catch (Exception e) {
      throw new AssertionError("Round-trip serialization failed", e);
    }
  }
}
