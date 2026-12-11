package org.purplebean.kmip.codec.json.deserializer.model.core.structure.response;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.api.BatchItemAccumulator;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.response.ResponseBatchItemStructure;
import org.purplebean.kmip.api.response.ResponseHeaderStructure;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseMessage;

/**
 * JSON deserializer for {@link SimpleResponseMessage}.
 */
public class SimpleResponseMessageJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<SimpleResponseMessage,
        SimpleResponseMessage.SimpleResponseMessageBuilder> {

  /**
   * Constructs a new {@link SimpleResponseMessageJsonDeserializer}.
   */
  public SimpleResponseMessageJsonDeserializer() {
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
  protected void setValue(SimpleResponseMessage.SimpleResponseMessageBuilder builder, String tag,
                          String type, JsonParser p, DeserializationContext ctxt)
      throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromName(tag);
    switch (nodeTag) {
      case KmipTag.Standard.RESPONSE_HEADER ->
          builder.responseHeader(ctxt.readValue(p, ResponseHeaderStructure.class));
      case KmipTag.Standard.BATCH_ITEM -> {
        if (p.isExpectedStartArrayToken()) {
          while (p.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
            try {
              builder.responseBatchItem(ctxt.readValue(p, ResponseBatchItemStructure.class));
            } catch (Exception e) {
              builder.responseBatchItem(null);
              builder.responseBatchItemError(nextBatchItemIndex, BatchItemAccumulator.describe(e));
            } finally {
              nextBatchItemIndex++;
            }
          }
        } else {
          try {
            builder.responseBatchItem(ctxt.readValue(p, ResponseBatchItemStructure.class));
          } catch (Exception e) {
            builder.responseBatchItem(null);
            builder.responseBatchItemError(nextBatchItemIndex, BatchItemAccumulator.describe(e));
          } finally {
            nextBatchItemIndex++;
          }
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
