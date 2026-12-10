package org.purplebean.kmip.codec.ttlv.deserializer.model.core.structure.response;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.structure.ProtocolVersion;
import org.purplebean.kmip.model.core.structure.response.SimpleResponseHeader;

/**
 * TTLV deserializer for {@link SimpleResponseHeader}.
 */
public class SimpleResponseHeaderTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<SimpleResponseHeader,
        SimpleResponseHeader.SimpleResponseHeaderBuilder> {

  /**
   * Constructs a new {@link SimpleResponseHeaderTtlvDeserializer}.
   */
  public SimpleResponseHeaderTtlvDeserializer() {
    super(SimpleResponseHeader.kmipTag, SimpleResponseHeader.encodingType);
  }

  @Override
  protected SimpleResponseHeader.SimpleResponseHeaderBuilder createBuilder() {
    return SimpleResponseHeader.builder();
  }

  @Override
  protected void setValue(SimpleResponseHeader.SimpleResponseHeaderBuilder builder, byte[] tag,
                          byte type, ByteBuffer p, TtlvMapper mapper) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromBytes(tag);
    switch (nodeTag) {
      case KmipTag.Standard.PROTOCOL_VERSION ->
          builder.protocolVersion(mapper.readValue(p, ProtocolVersion.class));
      default -> {
        // SimpleResponseHeader only extracts the ProtocolVersion needed to resolve the spec.
        // Every other field is deliberately skipped here (rather than generically decoded)
        // since the tag->class registry is spec-gated and the spec is not yet known at this
        // point; the field has already been fully split into its own buffer, so no further
        // consumption is required to skip it.
      }
    }
  }

  @Override
  protected SimpleResponseHeader build(SimpleResponseHeader.SimpleResponseHeaderBuilder builder) {
    return builder.build();
  }
}
