package org.purplebean.kmip.codec.json.deserializer.model.v2x1.structure.request;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestBatchItemStructure;
import org.purplebean.kmip.api.request.RequestHeaderStructure;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.v2x1.structure.request.RequestMessage;

/**
 * JSON deserializer for {@link RequestMessage}.
 */
public class RequestMessageJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<RequestMessage, RequestMessage.RequestMessageBuilder> {

  /**
   * Constructs a new {@link RequestMessageJsonDeserializer}.
   */
  public RequestMessageJsonDeserializer() {
    super(RequestMessage.kmipTag, RequestMessage.encodingType);
  }

  private static final String NEXT_BATCH_ITEM_INDEX_ATTR =
      RequestMessageJsonDeserializer.class.getName() + ".nextBatchItemIndex";

  private int nextBatchItemIndex(DeserializationContext ctxt) {
    Integer index = (Integer) ctxt.getAttribute(NEXT_BATCH_ITEM_INDEX_ATTR);
    return index == null ? 0 : index;
  }

  @Override
  protected RequestMessage.RequestMessageBuilder createBuilder() {
    return RequestMessage.builder();
  }

  @Override
  protected void setValue(RequestMessage.RequestMessageBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromName(tag);
    switch (nodeTag) {
      case KmipTag.Standard.REQUEST_HEADER ->
          builder.requestHeader(ctxt.readValue(p, RequestHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        if (p.isExpectedStartArrayToken()) {
          while (p.nextToken() != JsonToken.END_ARRAY) {
            int index = nextBatchItemIndex(ctxt);
            try {
              builder.requestBatchItem(ctxt.readValue(p, RequestBatchItemStructure.class));
            } catch (Exception e) {
              builder.requestBatchItem(null);
              builder.requestBatchItemError(index, BatchItemAccumulator.describe(e));
            } finally {
              ctxt.setAttribute(NEXT_BATCH_ITEM_INDEX_ATTR, index + 1);
            }
          }
        } else {
          int index = nextBatchItemIndex(ctxt);
          try {
            builder.requestBatchItem(ctxt.readValue(p, RequestBatchItemStructure.class));
          } catch (Exception e) {
            builder.requestBatchItem(null);
            builder.requestBatchItemError(index, BatchItemAccumulator.describe(e));
          } finally {
            ctxt.setAttribute(NEXT_BATCH_ITEM_INDEX_ATTR, index + 1);
          }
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
