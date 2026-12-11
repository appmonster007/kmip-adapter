package org.purplebean.kmip.codec.ttlv.deserializer.model.core;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipContext;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.ttlv.TtlvConstants;
import org.purplebean.kmip.codec.ttlv.TtlvObject;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.TtlvDataType;

/**
 * TTLV deserializer for {@link TtlvDataType}.
 *
 * <p>{@link TtlvDataType} is recursive (a STRUCTURE value contains nested {@link TtlvDataType}
 * instances), so this class fully overrides {@link #deserialize(ByteBuffer, TtlvMapper)}
 * instead of using the {@code verifyTag}/{@code verifyType}/{@code setValue}/{@code build}
 * template hooks: each recursive call needs its own tag/encoding-type/value local state, which
 * plain Java recursion already provides for free on a per-call stack frame. (An earlier version
 * kept that state in instance fields, which is unsafe: deserializers are registered once and
 * shared across all callers of the cached mapper, so concurrent decodes on different threads
 * corrupted each other's state.)
 */
public class TtlvDataTypeTtlvDeserializer
    extends AbstractKmipDataTypeTtlvDeserializer<TtlvDataType, TtlvDataType.TtlvDataTypeBuilder> {

  /**
   * Constructs a new {@link TtlvDataTypeTtlvDeserializer}.
   */
  public TtlvDataTypeTtlvDeserializer() {
    super(null, null);
  }

  @Override
  protected TtlvDataType.TtlvDataTypeBuilder createBuilder() {
    return TtlvDataType.builder();
  }

  @Override
  public TtlvDataType deserialize(ByteBuffer ttlvBuffer, TtlvMapper mapper) throws IOException {
    TtlvDataType.TtlvDataTypeBuilder builder = createBuilder();

    TtlvObject obj = TtlvObject.fromBuffer(ttlvBuffer);

    KmipTag.Value nodeTag = readTag(obj, builder);
    EncodingType encodingType = readEncodingType(obj, builder);

    Object value;
    if (encodingType == EncodingType.STRUCTURE) {
      value = readStructureValue(obj, mapper);
    } else {
      ByteBuffer bb = ByteBuffer
          .wrap(obj.getValue())
          .order(TtlvConstants.BYTE_ORDER);
      value = readScalarValue(encodingType, nodeTag, bb, mapper);
    }

    if (encodingType == EncodingType.STRUCTURE && value instanceof List<?> valueList) {
      builder.value(valueList.toArray(KmipDataType[]::new));
    } else {
      builder.value(value);
    }

    TtlvDataType result = builder.build();
    verifyVersionSupport(result);
    return result;
  }

  private KmipTag.Value readTag(TtlvObject obj, TtlvDataType.TtlvDataTypeBuilder builder) {
    byte[] tag = obj.getTag();
    KmipTag.Value nodeTag;
    try {
      nodeTag = KmipTag.fromBytes(tag);
    } catch (NoSuchElementException e) {
      nodeTag = KmipTag.register(
          tag,
          null,
          Stream
              .of(KmipSpec.UnknownVersion, KmipContext.getSpec())
              .collect(Collectors.toSet())
      );
    }
    builder.kmipTag(nodeTag.inst());
    return nodeTag;
  }

  private EncodingType readEncodingType(TtlvObject obj,
                                        TtlvDataType.TtlvDataTypeBuilder builder) {
    byte type = obj.getType();
    EncodingType encodingType = EncodingType
        .fromTypeValue(type)
        .orElseThrow(
            () -> new IllegalArgumentException("Unknown encoding type: " + HexFormat
                .of()
                .toHexDigits(type))
        );
    builder.encodingType(encodingType);
    return encodingType;
  }

  private Object readScalarValue(EncodingType encodingType, KmipTag.Value nodeTag, ByteBuffer p,
                                 TtlvMapper mapper) throws IOException {
    return switch (encodingType) {
      case INTEGER, INTERVAL -> mapper.readValue(p, Integer.class);
      case LONG_INTEGER -> mapper.readValue(p, Long.class);
      case BIG_INTEGER -> mapper.readValue(p, BigInteger.class);
      case BOOLEAN -> mapper.readValue(p, Boolean.class);
      case TEXT_STRING -> mapper.readValue(p, String.class);
      case BYTE_STRING -> mapper.readValue(p, ByteBuffer.class);
      case DATE_TIME -> mapper.readValue(p, OffsetDateTime.class);
      case ENUMERATION -> readEnumerationValue(nodeTag, p, mapper);
      default -> throw new IllegalArgumentException("Unsupported encoding type: " + encodingType);
    };
  }

  private Object readEnumerationValue(KmipTag.Value nodeTag, ByteBuffer p, TtlvMapper mapper)
      throws IOException {
    var factory = KmipEnumeration.getFromValue(nodeTag);
    Integer value = mapper.readValue(p, Integer.class);
    if (factory == null) {
      throw new IllegalArgumentException(
          String.format("Invalid value [%d] for enumeration tag %s", value,
              nodeTag.getDescription()));
    }
    return factory.apply(value);
  }

  private List<KmipDataType> readStructureValue(TtlvObject obj, TtlvMapper mapper)
      throws IOException {
    List<KmipDataType> valueList = new ArrayList<>();
    List<TtlvObject> nestedObjects = TtlvObject.fromBytesMultiple(obj.getValue());
    for (TtlvObject nested : nestedObjects) {
      valueList.add(mapper.readValue(nested.toByteBuffer(), TtlvDataType.class));
    }
    return valueList;
  }

  @Override
  protected void setValue(TtlvDataType.TtlvDataTypeBuilder builder, byte[] tag, byte type,
                          ByteBuffer p, TtlvMapper mapper) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; setValue() is unused");
  }

  @Override
  protected TtlvDataType build(TtlvDataType.TtlvDataTypeBuilder builder) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; build() is unused");
  }
}
