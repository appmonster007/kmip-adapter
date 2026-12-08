package org.purplebean.kmip.codec.xml.deserializer.model.v2x1.type;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.codec.xml.deserializer.api.AbstractKmipDataTypeXmlDeserializer;
import org.purplebean.kmip.model.v2x1.type.ClusterInfo;

/**
 * XML deserializer for {@link ClusterInfo}.
 */
public class ClusterInfoXmlDeserializer
    extends AbstractKmipDataTypeXmlDeserializer<ClusterInfo, ClusterInfo.ClusterInfoBuilder> {

  /**
   * Constructs a new {@link ClusterInfoXmlDeserializer}.
   */
  public ClusterInfoXmlDeserializer() {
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