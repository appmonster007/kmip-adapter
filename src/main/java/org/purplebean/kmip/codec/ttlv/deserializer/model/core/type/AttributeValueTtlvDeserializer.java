package org.purplebean.kmip.codec.ttlv.deserializer.model.core.type;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.ttlv.TtlvConstants;
import org.purplebean.kmip.codec.ttlv.TtlvObject;
import org.purplebean.kmip.codec.ttlv.deserializer.api.AbstractKmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.type.AttributeValue;
import org.purplebean.kmip.util.StringUtils;

/**
 * TTLV deserializer for {@link AttributeValue}.
 *
 * <p>{@link AttributeValue} can itself be a STRUCTURE containing nested {@link KmipDataType}
 * values, so this class fully overrides {@link #deserialize(ByteBuffer, TtlvMapper)} instead of
 * using the {@code setValue}/{@code build} template hooks: each recursive call needs its own
 * encoding-type/value local state, which plain Java recursion already provides for free on a
 * per-call stack frame, instead of instance fields shared across all callers of the cached,
 * singleton-registered mapper.
 */
public class AttributeValueTtlvDeserializer extends
    AbstractKmipDataTypeTtlvDeserializer<AttributeValue, AttributeValue.AttributeValueBuilder> {

  /**
   * Constructs a new {@link AttributeValueTtlvDeserializer}.
   */
  public AttributeValueTtlvDeserializer() {
    super(AttributeValue.kmipTag, null);
  }

  @Override
  protected AttributeValue.AttributeValueBuilder createBuilder() {
    return AttributeValue.builder();
  }

  @Override
  public AttributeValue deserialize(ByteBuffer ttlvBuffer, TtlvMapper mapper)
      throws IOException {
    AttributeValue.AttributeValueBuilder builder = createBuilder();

    TtlvObject obj = TtlvObject.fromBuffer(ttlvBuffer);
    verifyTag(obj, mapper, builder);
    EncodingType encodingType = readEncodingType(obj, builder);

    Object value;
    if (encodingType == EncodingType.STRUCTURE) {
      value = readStructureValue(obj, mapper);
    } else {
      ByteBuffer bb = ByteBuffer
          .wrap(obj.getValue())
          .order(TtlvConstants.BYTE_ORDER);
      value = readScalarValue(encodingType, bb, mapper);
    }

    if (encodingType == EncodingType.STRUCTURE && value instanceof List<?> valueList) {
      builder.value(valueList.toArray(KmipDataType[]::new));
    } else {
      builder.value(value);
    }

    AttributeValue result = builder.build();
    verifyVersionSupport(result);
    return result;
  }

  private EncodingType readEncodingType(TtlvObject obj,
                                        AttributeValue.AttributeValueBuilder builder) {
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

  private Object readScalarValue(EncodingType encodingType, ByteBuffer p, TtlvMapper mapper)
      throws IOException {
    return switch (encodingType) {
      case INTEGER, INTERVAL -> mapper.readValue(p, Integer.class);
      case LONG_INTEGER -> mapper.readValue(p, Long.class);
      case BIG_INTEGER -> mapper.readValue(p, BigInteger.class);
      case BOOLEAN -> mapper.readValue(p, Boolean.class);
      case TEXT_STRING -> mapper.readValue(p, String.class);
      case BYTE_STRING -> mapper.readValue(p, ByteBuffer.class);
      case DATE_TIME -> mapper.readValue(p, OffsetDateTime.class);
      case ENUMERATION -> readEnumerationValue(p, mapper);
      default -> throw new IllegalArgumentException("Unsupported encoding type: " + encodingType);
    };
  }

  private Object readEnumerationValue(ByteBuffer p, TtlvMapper mapper) throws IOException {
    String attributeName = (String) mapper.getAttribute("attributeName");
    Function<Integer, KmipEnumeration.Value<?>> factory = null;
    if (attributeName != null) {
      try {
        KmipTag.Value nodeTag =
            KmipTag.fromName(StringUtils.convertTitleToPascalCase(attributeName));
        factory = KmipEnumeration.getFromValue(nodeTag);
      } catch (NoSuchElementException e) {
        // Custom/vendor attribute name: no registered KmipTag, so no KmipEnumeration to map a
        // value to. Fall through to the raw value below; TTLV is binary, so the on-the-wire
        // 4-byte int is already unambiguous and needs no extra parsing. AttributeValue's
        // ENUMERATION value is required to be a KmipEnumeration.Value though, so the raw int is
        // wrapped in an UnknownValue rather than returned directly.
      }
    }

    Integer value = mapper.readValue(p, Integer.class);
    return factory == null ? KmipEnumeration.UnknownValue.ofValue(value) : factory.apply(value);
  }

  private List<KmipDataType> readStructureValue(TtlvObject obj, TtlvMapper mapper)
      throws IOException {
    List<KmipDataType> valueList = new ArrayList<>();
    List<TtlvObject> nestedObjects = TtlvObject.fromBytesMultiple(obj.getValue());
    for (TtlvObject nested : nestedObjects) {
      valueList.add(mapper.readValue(nested.toByteBuffer(), KmipDataType.class));
    }
    return valueList;
  }

  @Override
  protected void setValue(AttributeValue.AttributeValueBuilder builder, byte[] tag, byte type,
                          ByteBuffer p, TtlvMapper mapper) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; setValue() is unused");
  }

  @Override
  protected AttributeValue build(AttributeValue.AttributeValueBuilder builder) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; build() is unused");
  }
}
