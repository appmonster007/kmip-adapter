package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.request;

import java.io.IOException;
import java.nio.ByteBuffer;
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
    // SimpleRequestBatchItem is internal peek-only scaffolding used solely to fetch the
    // ProtocolVersion off the message header (see #112); nothing downstream ever consults a
    // batch item's own content. No field is decoded here (not even RequestPayloadStructure,
    // see #129) since the field has already been fully split into its own buffer, so no further
    // consumption is required to skip it.
  }

  @Override
  protected SimpleRequestBatchItem build(
      SimpleRequestBatchItem.SimpleRequestBatchItemBuilder builder) {
    return builder.build();
  }
}
