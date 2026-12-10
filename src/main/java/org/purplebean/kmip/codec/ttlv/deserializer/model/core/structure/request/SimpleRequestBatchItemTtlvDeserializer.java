package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.request;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestPayloadStructure;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestBatchItem;

/**
 * TTLV deserializer for {@link SimpleRequestBatchItem}.
 */
public class SimpleRequestBatchItemTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleRequestBatchItem,
        SimpleRequestBatchItem.SimpleRequestBatchItemBuilder> {

  /**
   * Constructs a new {@link SimpleRequestBatchItemTtlvDeserializer}.
   */
  public SimpleRequestBatchItemTtlvDeserializer() {
    super(SimpleRequestBatchItem.kmipTag, SimpleRequestBatchItem.encodingType);
  }

  @Override
  protected SimpleRequestBatchItem.SimpleRequestBatchItemBuilder createBuilder() {
    return SimpleRequestBatchItem.builder();
  }

  @Override
  protected void setValue(SimpleRequestBatchItem.SimpleRequestBatchItemBuilder builder, byte[] tag,
                          byte type, ByteBuffer p, TtlvMapper mapper) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromBytes(tag);
    switch (nodeTag) {
      case KmipTag.Standard.REQUEST_PAYLOAD ->
          builder.requestPayloadStructure(mapper.readValue(p, RequestPayloadStructure.class));
      default -> {
        // SimpleRequestBatchItem only extracts the RequestPayloadStructure; it is internal
        // peek-only scaffolding, not expected to be KMIP-spec-compliant (see #129). Every other
        // field (e.g. Operation) is deliberately skipped here (rather than generically decoded)
        // since the field has already been fully split into its own buffer, so no further
        // consumption is required to skip it.
      }
    }
  }

  @Override
  protected SimpleRequestBatchItem build(
      SimpleRequestBatchItem.SimpleRequestBatchItemBuilder builder) {
    return builder.build();
  }
}
