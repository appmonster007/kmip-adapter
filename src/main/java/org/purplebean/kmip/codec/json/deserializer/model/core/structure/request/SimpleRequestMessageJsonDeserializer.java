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

  /**
   * Zero-based index of the next batch item to be decoded; reset at the start of each
   * {@code deserialize} call via {@link #createBuilder()}.
   */
  private int nextBatchItemIndex;

  @Override
  protected SimpleRequestMessage.SimpleRequestMessageBuilder createBuilder() {
    nextBatchItemIndex = 0;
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
            try {
              builder.requestBatchItem(ctxt.readValue(p, RequestBatchItemStructure.class));
            } catch (Exception e) {
              builder.requestBatchItem(null);
              builder.requestBatchItemError(nextBatchItemIndex, BatchItemAccumulator.describe(e));
            } finally {
              nextBatchItemIndex++;
            }
          }
        } else {
          try {
            builder.requestBatchItem(ctxt.readValue(p, RequestBatchItemStructure.class));
          } catch (Exception e) {
            builder.requestBatchItem(null);
            builder.requestBatchItemError(nextBatchItemIndex, BatchItemAccumulator.describe(e));
          } finally {
            nextBatchItemIndex++;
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