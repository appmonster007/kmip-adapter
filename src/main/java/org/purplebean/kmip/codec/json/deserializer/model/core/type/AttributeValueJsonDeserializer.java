package org.purplebean.kmip.codec.json.deserializer.model.core.type;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.core.type.AttributeValue;
import org.purplebean.kmip.util.StringUtils;

/**
 * JSON deserializer for {@link AttributeValue}.
 *
 * <p>{@link AttributeValue} can itself be a STRUCTURE containing nested {@link KmipDataType}
 * values, so this class fully overrides {@link #deserialize(JsonParser,
 * DeserializationContext)} instead of using the {@code setValue}/{@code build} template hooks:
 * each recursive call needs its own encoding-type/value local state, which plain Java recursion
 * already provides for free on a per-call stack frame. (An earlier version kept that state in
 * instance fields, which is unsafe: deserializers are registered once and shared across all
 * callers of the cached mapper, so concurrent decodes on different threads corrupted each
 * other's state.)
 */
public class AttributeValueJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<AttributeValue, AttributeValue.AttributeValueBuilder> {

  /**
   * Constructs a new {@link AttributeValueJsonDeserializer}.
   */
  public AttributeValueJsonDeserializer() {
    super(AttributeValue.kmipTag, null);
  }

  @Override
  protected AttributeValue.AttributeValueBuilder createBuilder() {
    return AttributeValue.builder();
  }

  @Override
  public AttributeValue deserialize(JsonParser p, DeserializationContext ctxt)
      throws IOException {
    JsonNode node = ctxt.readTree(p);
    if (node == null) {
      ctxt.reportInputMismatch(handledType(), "JSON node cannot be null");
      return null;
    }

    AttributeValue.AttributeValueBuilder builder = createBuilder();

    String tag = getTag(node, ctxt, builder);
    if (tag == null) {
      return null;
    }

    EncodingType encodingType = readEncodingType(node, ctxt, builder);
    if (encodingType == null) {
      return null;
    }

    JsonNode valueNode = node.get("value");
    if (valueNode == null) {
      ctxt.reportInputMismatch(handledType(), "Missing 'value' field");
      return null;
    }

    Object value = readValue(encodingType, ctxt, valueNode);
    if (encodingType == EncodingType.STRUCTURE && value instanceof List<?> valueList) {
      builder.value(valueList.toArray(KmipDataType[]::new));
    } else {
      builder.value(value);
    }

    AttributeValue result = builder.build();
    verifyVersionSupport(result);
    return result;
  }

  private EncodingType readEncodingType(JsonNode node, DeserializationContext ctxt,
                                        AttributeValue.AttributeValueBuilder builder)
      throws IOException {
    JsonNode typeNode = node.get("type");
    if (typeNode == null || !typeNode.isTextual()) {
      ctxt.reportInputMismatch(handledType(), "Missing or invalid 'type' field");
      return null;
    }

    EncodingType encodingType = EncodingType
        .fromName(typeNode.asText())
        .orElseThrow(
            () -> new IllegalArgumentException("Unknown encoding type: " + typeNode.asText())
        );
    builder.encodingType(encodingType);
    return encodingType;
  }

  private Object readValue(EncodingType encodingType, DeserializationContext ctxt,
                           JsonNode valueNode) throws IOException {
    return switch (encodingType) {
      case INTEGER, INTERVAL -> ctxt.readTreeAsValue(valueNode, Integer.class);
      case LONG_INTEGER -> ctxt.readTreeAsValue(valueNode, Long.class);
      case BIG_INTEGER -> ctxt.readTreeAsValue(valueNode, BigInteger.class);
      case BOOLEAN -> ctxt.readTreeAsValue(valueNode, Boolean.class);
      case TEXT_STRING -> ctxt.readTreeAsValue(valueNode, String.class);
      case BYTE_STRING -> ctxt.readTreeAsValue(valueNode, ByteBuffer.class);
      case DATE_TIME -> ctxt.readTreeAsValue(valueNode, OffsetDateTime.class);
      case ENUMERATION -> readEnumerationValue(ctxt, valueNode);
      case STRUCTURE -> readStructureValue(ctxt, valueNode);
      default -> throw new IllegalArgumentException("Unsupported encoding type: " + encodingType);
    };
  }

  private Object readEnumerationValue(DeserializationContext ctxt, JsonNode valueNode)
      throws IOException {
    String attributeName = (String) ctxt.getAttribute("attributeName");
    Function<String, KmipEnumeration.Value<?>> factory = null;
    if (attributeName != null) {
      try {
        KmipTag.Value nodeTag =
            KmipTag.fromName(StringUtils.convertTitleToPascalCase(attributeName));
        factory = KmipEnumeration.getFromName(nodeTag);
      } catch (NoSuchElementException e) {
        // Custom/vendor attribute name: no registered KmipTag, so no KmipEnumeration to map a
        // name to. Fall through to the raw numeric fallback below.
      }
    }

    if (factory == null) {
      return readRawEnumerationValue(valueNode, ctxt);
    }
    String value = ctxt.readTreeAsValue(valueNode, String.class);
    return factory.apply(value);
  }

  /**
   * Reads an enumeration value for an attribute whose name has no registered {@link KmipTag},
   * so there's no {@link KmipEnumeration} to resolve a name against. Per the KMIP JSON/XML
   * profile, an unmapped/extension enumeration value is written as a hex string (e.g.
   * {@code "0x80000001"}), not a bare number. But the attribute's name failing to resolve to a
   * {@link KmipTag} doesn't mean the value itself is unmapped: a known {@link KmipEnumeration}
   * value nested under a custom/vendor attribute name still serializes by its registered name
   * (e.g. {@code "Active"}), not as a number. There is no way to recover which enumeration
   * class that name belongs to without the attribute name, so an {@link
   * KmipEnumeration.UnknownValue} preserving whichever of the two is known is returned, rather
   * than throwing. {@link AttributeValue}'s ENUMERATION value is required to be a {@link
   * KmipEnumeration.Value}, so a raw {@link Integer} or {@link String} cannot be stored directly.
   */
  private KmipEnumeration.Value<?> readRawEnumerationValue(JsonNode valueNode,
                                                           DeserializationContext ctxt)
      throws IOException {
    String raw = ctxt.readTreeAsValue(valueNode, String.class);
    if (raw.matches("^0[xX][0-9a-fA-F]+$")) {
      return KmipEnumeration.UnknownValue.ofValue(
          Integer.parseUnsignedInt(raw.replaceFirst("^0[xX]", ""), 16));
    }
    if (raw.matches("^-?[0-9]+$")) {
      return KmipEnumeration.UnknownValue.ofValue(Integer.parseInt(raw));
    }
    return KmipEnumeration.UnknownValue.ofDescription(raw);
  }

  private List<KmipDataType> readStructureValue(DeserializationContext ctxt, JsonNode valueNode)
      throws IOException {
    List<KmipDataType> valueList = new ArrayList<>();
    if (!valueNode.isArray()) {
      return valueList;
    }
    for (JsonNode child : valueNode) {
      if (!child.has("tag") || !child.has("type")) {
        continue;
      }
      valueList.add(ctxt.readTreeAsValue(child, KmipDataType.class));
    }
    return valueList;
  }

  @Override
  protected void setValue(AttributeValue.AttributeValueBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; setValue() is unused");
  }

  @Override
  protected AttributeValue build(AttributeValue.AttributeValueBuilder builder) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; build() is unused");
  }
}
