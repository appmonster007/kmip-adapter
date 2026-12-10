package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.request;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.ProtocolVersion;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestHeader;

/**
 * TTLV deserializer for {@link SimpleRequestHeader}.
 */
public class SimpleRequestHeaderTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleRequestHeader,
        SimpleRequestHeader.SimpleRequestHeaderBuilder> {

  /**
   * Constructs a new {@link SimpleRequestHeaderTtlvDeserializer}.
   */
  public SimpleRequestHeaderTtlvDeserializer() {
    super(SimpleRequestHeader.kmipTag, SimpleRequestHeader.encodingType);
  }

  @Override
  protected SimpleRequestHeader.SimpleRequestHeaderBuilder createBuilder() {
    return SimpleRequestHeader.builder();
  }

  @Override
  protected void setValue(SimpleRequestHeader.SimpleRequestHeaderBuilder builder, byte[] tag,
                          byte type, ByteBuffer p, TtlvMapper mapper) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromBytes(tag);
    switch (nodeTag) {
      case KmipTag.Standard.PROTOCOL_VERSION ->
          builder.protocolVersion(mapper.readValue(p, ProtocolVersion.class));
      default -> {
        // SimpleRequestHeader only extracts the ProtocolVersion needed to resolve the spec.
        // Every other field is deliberately skipped here (rather than generically decoded)
        // since the tag->class registry is spec-gated and the spec is not yet known at this
        // point; the field has already been fully split into its own buffer, so no further
        // consumption is required to skip it.
      }
    }
  }

  @Override
  protected SimpleRequestHeader build(SimpleRequestHeader.SimpleRequestHeaderBuilder builder) {
    return builder.build();
  }
}
