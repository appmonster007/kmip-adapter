package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.response;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseBatchItem;

/**
 * TTLV deserializer for {@link SimpleResponseBatchItem}.
 */
public class SimpleResponseBatchItemTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleResponseBatchItem,
        SimpleResponseBatchItem.SimpleResponseBatchItemBuilder> {

  /**
   * Constructs a new {@link SimpleResponseBatchItemTtlvDeserializer}.
   */
  public SimpleResponseBatchItemTtlvDeserializer() {
    super(SimpleResponseBatchItem.kmipTag, SimpleResponseBatchItem.encodingType);
  }

  @Override
  protected SimpleResponseBatchItem.SimpleResponseBatchItemBuilder createBuilder() {
    return SimpleResponseBatchItem.builder();
  }

  @Override
  protected void setValue(SimpleResponseBatchItem.SimpleResponseBatchItemBuilder builder,
                          byte[] tag, byte type, ByteBuffer p, TtlvMapper mapper)
      throws IOException {
    // SimpleResponseBatchItem is internal peek-only scaffolding used solely to fetch the
    // ProtocolVersion off the message header (see #112); nothing downstream ever consults a
    // batch item's own content. No field is decoded here (see #129) since the field has already
    // been fully split into its own buffer, so no further consumption is required to skip it.
  }

  @Override
  protected SimpleResponseBatchItem build(
      SimpleResponseBatchItem.SimpleResponseBatchItemBuilder builder) {
    return builder.build();
  }
}
