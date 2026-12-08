package org.purplebean.kmip.codec.ttlv.deserializer.model.v2x1.type;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.v2x1.type.ClusterInfo;

/**
 * TTLV deserializer for {@link ClusterInfo}.
 */
public class ClusterInfoTtlvDeserializer
    extends AbstractKmipDataTypeTtlvDeserializer<ClusterInfo, ClusterInfo.ClusterInfoBuilder> {

  /**
   * Constructs a new {@link ClusterInfoTtlvDeserializer}.
   */
  public ClusterInfoTtlvDeserializer() {
    super(ClusterInfo.kmipTag, ClusterInfo.encodingType);
  }

  @Override
  protected ClusterInfo.ClusterInfoBuilder createBuilder() {
    return ClusterInfo.builder();
  }

  @Override
  protected void setValue(ClusterInfo.ClusterInfoBuilder builder, byte[] tag, byte type,
                          ByteBuffer p, TtlvMapper mapper) throws IOException {
    builder.value(mapper.readValue(p, String.class));
  }

  @Override
  protected ClusterInfo build(ClusterInfo.ClusterInfoBuilder builder) {
    return builder.build();
  }
}