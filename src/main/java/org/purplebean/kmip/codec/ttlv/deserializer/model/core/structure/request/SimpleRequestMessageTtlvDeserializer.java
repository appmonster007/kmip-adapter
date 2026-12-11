package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.request;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestBatchItemStructure;
import org.purplebean.kmip.api.request.RequestHeaderStructure;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestMessage;

/**
 * TTLV deserializer for {@link SimpleRequestMessage}.
 */
public class SimpleRequestMessageTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleRequestMessage,
        SimpleRequestMessage.SimpleRequestMessageBuilder> {

  /**
   * Constructs a new {@link SimpleRequestMessageTtlvDeserializer}.
   */
  public SimpleRequestMessageTtlvDeserializer() {
    super(SimpleRequestMessage.kmipTag, SimpleRequestMessage.encodingType);
  }

  private static final String NEXT_BATCH_ITEM_INDEX_ATTR =
      SimpleRequestMessageTtlvDeserializer.class.getName() + ".nextBatchItemIndex";

  private int nextBatchItemIndex(TtlvMapper mapper) {
    Integer index = (Integer) mapper.getAttribute(NEXT_BATCH_ITEM_INDEX_ATTR);
    return index == null ? 0 : index;
  }

  @Override
  protected SimpleRequestMessage.SimpleRequestMessageBuilder createBuilder() {
    return SimpleRequestMessage.builder();
  }

  @Override
  protected void setValue(SimpleRequestMessage.SimpleRequestMessageBuilder builder, byte[] tag,
                          byte type, ByteBuffer p, TtlvMapper mapper) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromBytes(tag);
    switch (nodeTag) {
      case KmipTag.Standard.REQUEST_HEADER ->
          builder.requestHeader(mapper.readValue(p, RequestHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        int index = nextBatchItemIndex(mapper);
        try {
          builder.requestBatchItem(mapper.readValue(p, RequestBatchItemStructure.class));
        } catch (Exception e) {
          builder.requestBatchItem(null);
          builder.requestBatchItemError(index, BatchItemAccumulator.describe(e));
        } finally {
          mapper.setAttribute(NEXT_BATCH_ITEM_INDEX_ATTR, index + 1);
        }
      }
      default -> throw new IllegalArgumentException("Unsupported tag: " + nodeTag);
    }
  }

  @Override
  protected SimpleRequestMessage build(SimpleRequestMessage.SimpleRequestMessageBuilder builder) {
    return builder.build();
  }
}
