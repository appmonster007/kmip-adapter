package org.purplebean.kmip.codec.json.deserializer.model.v2x1.type;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.v2x1.type.ClusterInfo;

/**
 * JSON deserializer for {@link ClusterInfo}.
 */
public class ClusterInfoJsonDeserializer
    extends AbstractKmipDataTypeJsonDeserializer<ClusterInfo, ClusterInfo.ClusterInfoBuilder> {

  /**
   * Constructs a new {@link ClusterInfoJsonDeserializer}.
   */
  public ClusterInfoJsonDeserializer() {
    super(ClusterInfo.kmipTag, ClusterInfo.encodingType);
  }

  @Override
  protected ClusterInfo.ClusterInfoBuilder createBuilder() {
    return ClusterInfo.builder();
  }

  @Override
  protected void setValue(ClusterInfo.ClusterInfoBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) throws IOException {
    builder.value(ctxt.readValue(p, String.class));
  }

  @Override
  protected ClusterInfo build(ClusterInfo.ClusterInfoBuilder builder) {
    return builder.build();
  }
}