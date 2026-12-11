package org.purplebean.kmip.codec.json.deserializer.model.v2x1.structure.response;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.response.ResponseBatchItemStructure;
import org.purplebean.kmip.api.response.ResponseHeaderStructure;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.v2x1.structure.response.ResponseMessage;

/**
 * JSON deserializer for {@link ResponseMessage}.
 */
public class ResponseMessageJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<ResponseMessage, ResponseMessage.ResponseMessageBuilder> {

  /**
   * Constructs a new {@link ResponseMessageJsonDeserializer}.
   */
  public ResponseMessageJsonDeserializer() {
    super(ResponseMessage.kmipTag, ResponseMessage.encodingType);
  }

  private static final String NEXT_BATCH_ITEM_INDEX_ATTR =
      ResponseMessageJsonDeserializer.class.getName() + ".nextBatchItemIndex";

  private int nextBatchItemIndex(DeserializationContext ctxt) {
    Integer index = (Integer) ctxt.getAttribute(NEXT_BATCH_ITEM_INDEX_ATTR);
    return index == null ? 0 : index;
  }

  @Override
  protected ResponseMessage.ResponseMessageBuilder createBuilder() {
    return ResponseMessage.builder();
  }

  @Override
  protected void setValue(ResponseMessage.ResponseMessageBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromName(tag);
    switch (nodeTag) {
      case KmipTag.Standard.RESPONSE_HEADER ->
          builder.responseHeader(ctxt.readValue(p, ResponseHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        if (p.isExpectedStartArrayToken()) {
          while (p.nextToken() != JsonToken.END_ARRAY) {
            int index = nextBatchItemIndex(ctxt);
            try {
              builder.responseBatchItem(ctxt.readValue(p, ResponseBatchItemStructure.class));
            } catch (Exception e) {
              builder.responseBatchItem(null);
              builder.responseBatchItemError(index, BatchItemAccumulator.describe(e));
            } finally {
              ctxt.setAttribute(NEXT_BATCH_ITEM_INDEX_ATTR, index + 1);
            }
          }
        } else {
          int index = nextBatchItemIndex(ctxt);
          try {
            builder.responseBatchItem(ctxt.readValue(p, ResponseBatchItemStructure.class));
          } catch (Exception e) {
            builder.responseBatchItem(null);
            builder.responseBatchItemError(index, BatchItemAccumulator.describe(e));
          } finally {
            ctxt.setAttribute(NEXT_BATCH_ITEM_INDEX_ATTR, index + 1);
          }
        }
      }
      default -> throw new IllegalArgumentException("Unsupported tag: " + nodeTag);
    }
  }

  @Override
  protected ResponseMessage build(ResponseMessage.ResponseMessageBuilder builder) {
    return builder.build();
  }
}
