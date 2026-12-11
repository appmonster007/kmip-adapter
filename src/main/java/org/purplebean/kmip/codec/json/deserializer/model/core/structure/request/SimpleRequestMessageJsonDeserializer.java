package org.purplebean.kmip.codec.json.deserializer.model.core.structure.request;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestBatchItemStructure;
import org.purplebean.kmip.api.request.RequestHeaderStructure;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestMessage;

/**
 * JSON deserializer for {@link SimpleRequestMessage}.
 */
public class SimpleRequestMessageJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<SimpleRequestMessage,
        SimpleRequestMessage.SimpleRequestMessageBuilder> {

  /**
   * Constructs a new {@link SimpleRequestMessageJsonDeserializer}.
   */
  public SimpleRequestMessageJsonDeserializer() {
    super(SimpleRequestMessage.kmipTag, SimpleRequestMessage.encodingType);
  }

  private static final String NEXT_BATCH_ITEM_INDEX_ATTR =
      SimpleRequestMessageJsonDeserializer.class.getName() + ".nextBatchItemIndex";

  private int nextBatchItemIndex(DeserializationContext ctxt) {
    Integer index = (Integer) ctxt.getAttribute(NEXT_BATCH_ITEM_INDEX_ATTR);
    return index == null ? 0 : index;
  }

  @Override
  protected SimpleRequestMessage.SimpleRequestMessageBuilder createBuilder() {
    return SimpleRequestMessage.builder();
  }

  @Override
  protected void setValue(SimpleRequestMessage.SimpleRequestMessageBuilder builder, String tag,
                          String type, JsonParser p, DeserializationContext ctxt)
      throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromName(tag);
    switch (nodeTag) {
      case KmipTag.Standard.REQUEST_HEADER ->
          builder.requestHeader(ctxt.readValue(p, RequestHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        if (p.isExpectedStartArrayToken()) {
          while (p.nextToken()
              != com.fasterxml.jackson.core.JsonToken.END_ARRAY) { // KMIP JSON profile encodes
            // multiple batch items as a JSON array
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
  protected SimpleRequestMessage build(SimpleRequestMessage.SimpleRequestMessageBuilder builder) {
    return builder.build();
  }
}