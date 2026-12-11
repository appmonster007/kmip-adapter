package org.purplebean.kmip.codec.ttlv.deserializer.model.v2x1.structure.request;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestBatchItemStructure;
import org.purplebean.kmip.api.request.RequestHeaderStructure;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.v2x1.structure.request.RequestMessage;

/**
 * TTLV deserializer for {@link RequestMessage}.
 */
public class RequestMessageTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<RequestMessage, RequestMessage.RequestMessageBuilder> {

  /**
   * Constructs a new {@link RequestMessageTtlvDeserializer}.
   */
  public RequestMessageTtlvDeserializer() {
    super(RequestMessage.kmipTag, RequestMessage.encodingType);
  }

  private static final String NEXT_BATCH_ITEM_INDEX_ATTR =
      RequestMessageTtlvDeserializer.class.getName() + ".nextBatchItemIndex";

  private int nextBatchItemIndex(TtlvMapper mapper) {
    Integer index = (Integer) mapper.getAttribute(NEXT_BATCH_ITEM_INDEX_ATTR);
    return index == null ? 0 : index;
  }

  @Override
  protected RequestMessage.RequestMessageBuilder createBuilder() {
    return RequestMessage.builder();
  }

  @Override
  protected void setValue(RequestMessage.RequestMessageBuilder builder, byte[] tag, byte type,
                          ByteBuffer p, TtlvMapper mapper) throws IOException {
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
  protected RequestMessage build(RequestMessage.RequestMessageBuilder builder) {
    return builder.build();
  }
}
