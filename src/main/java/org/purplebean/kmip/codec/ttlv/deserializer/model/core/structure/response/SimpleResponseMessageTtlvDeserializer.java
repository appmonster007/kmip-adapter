package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.response;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.response.ResponseBatchItemStructure;
import org.purplebean.kmip.api.response.ResponseHeaderStructure;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseMessage;

/**
 * TTLV deserializer for {@link SimpleResponseMessage}.
 */
public class SimpleResponseMessageTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleResponseMessage,
        SimpleResponseMessage.SimpleResponseMessageBuilder> {

  /**
   * Constructs a new {@link SimpleResponseMessageTtlvDeserializer}.
   */
  public SimpleResponseMessageTtlvDeserializer() {
    super(SimpleResponseMessage.kmipTag, SimpleResponseMessage.encodingType);
  }

  /**
   * Zero-based index of the next batch item to be decoded; reset at the start of each
   * {@code deserialize} call via {@link #createBuilder()}.
   */
  private int nextBatchItemIndex;

  @Override
  protected SimpleResponseMessage.SimpleResponseMessageBuilder createBuilder() {
    nextBatchItemIndex = 0;
    return SimpleResponseMessage.builder();
  }

  @Override
  protected void setValue(SimpleResponseMessage.SimpleResponseMessageBuilder builder, byte[] tag,
                          byte type, ByteBuffer p, TtlvMapper mapper) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromBytes(tag);
    switch (nodeTag) {
      case KmipTag.Standard.RESPONSE_HEADER ->
          builder.responseHeader(mapper.readValue(p, ResponseHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        try {
          builder.responseBatchItem(mapper.readValue(p, ResponseBatchItemStructure.class));
        } catch (Exception e) {
          builder.responseBatchItem(null);
          builder.responseBatchItemError(nextBatchItemIndex, BatchItemAccumulator.describe(e));
        } finally {
          nextBatchItemIndex++;
        }
      }
      default -> throw new IllegalArgumentException("Unsupported tag: " + nodeTag);
    }
  }

  @Override
  protected SimpleResponseMessage build(
      SimpleResponseMessage.SimpleResponseMessageBuilder builder) {
    return builder.build();
  }
}
