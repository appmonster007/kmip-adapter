package org.purplebean.kmip.codec.xml.deserializer.model.core.type;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.api.KmipMaskType;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.xml.deserializer.api.AbstractKmipDataTypeXmlDeserializer;
import org.purplebean.kmip.model.core.type.AttributeValue;
import org.purplebean.kmip.util.StringUtils;

/**
 * XML deserializer for {@link AttributeValue}.
 *
 * <p>{@link AttributeValue} can itself be a STRUCTURE containing nested {@link KmipDataType}
 * values, so this class fully overrides {@link #deserialize(JsonParser,
 * DeserializationContext)} instead of using the {@code setValue}/{@code build} template hooks:
 * each recursive call needs its own encoding-type/value local state, which plain Java recursion
 * already provides for free on a per-call stack frame, instead of instance fields shared across
 * all callers of the cached, singleton-registered mapper.
 */
public class AttributeValueXmlDeserializer extends
    AbstractKmipDataTypeXmlDeserializer<AttributeValue, AttributeValue.AttributeValueBuilder> {

  /**
   * Constructs a new {@link AttributeValueXmlDeserializer}.
   */
  public AttributeValueXmlDeserializer() {
    super(AttributeValue.kmipTag, null);
  }

  @Override
  protected AttributeValue.AttributeValueBuilder createBuilder() {
    return AttributeValue.builder();
  }

  @Override
  public AttributeValue deserialize(JsonParser p, DeserializationContext ctxt)
      throws IOException {
    if (p.currentToken() == null) {
      p.nextToken();
    }

    String xmlTagName;
    if (p instanceof com.fasterxml.jackson.dataformat.xml.deser.FromXmlParser xmlParser) {
      xmlTagName = xmlParser
          .getStaxReader()
          .getLocalName();
    } else {
      xmlTagName = (String) ctxt.getAttribute("tag");
    }

    JsonNode node = ctxt.readTree(p);
    if (node == null) {
      ctxt.reportInputMismatch(handledType(), "XML node cannot be null");
      return null;
    }

    AttributeValue.AttributeValueBuilder builder = createBuilder();

    String tag = getTag(xmlTagName, node, ctxt, builder);
    if (tag == null) {
      return null;
    }

    EncodingType encodingType = readEncodingType(node, builder);

    Object value;
    if (encodingType == EncodingType.STRUCTURE) {
      value = readStructureValue(node, ctxt);
    } else {
      JsonNode valueNode = node.get("value");
      if (valueNode == null) {
        valueNode = node.get("");
      }
      if (valueNode == null) {
        ctxt.reportInputMismatch(handledType(), "Missing 'value' field");
        return null;
      }
      value = readScalarValue(encodingType, valueNode, ctxt, builder);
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

  private EncodingType readEncodingType(JsonNode node, AttributeValue.AttributeValueBuilder
      builder) {
    JsonNode typeNode = node.get("type");
    String type;
    if (typeNode == null || !typeNode.isTextual()) {
      type = EncodingType.STRUCTURE.getDescription();
    } else {
      type = typeNode.asText();
    }

    EncodingType encodingType = EncodingType
        .fromName(type)
        .orElseThrow(
            () -> new IllegalArgumentException("Unknown encoding type: " + type)
        );
    builder.encodingType(encodingType);
    return encodingType;
  }

  private Object readScalarValue(EncodingType encodingType, JsonNode valueNode,
                                 DeserializationContext ctxt,
                                 AttributeValue.AttributeValueBuilder builder)
      throws IOException {
    return switch (encodingType) {
      case INTEGER -> readIntegerOrMaskValue(valueNode, ctxt, builder);
      case LONG_INTEGER -> ctxt.readTreeAsValue(valueNode, Long.class);
      case BIG_INTEGER -> ctxt.readTreeAsValue(valueNode, BigInteger.class);
      case BOOLEAN -> ctxt.readTreeAsValue(valueNode, Boolean.class);
      case TEXT_STRING -> ctxt.readTreeAsValue(valueNode, String.class);
      case BYTE_STRING -> ctxt.readTreeAsValue(valueNode, ByteBuffer.class);
      case DATE_TIME -> ctxt.readTreeAsValue(valueNode, OffsetDateTime.class);
      case INTERVAL -> ctxt.readTreeAsValue(valueNode, Integer.class);
      case ENUMERATION -> readEnumerationValue(valueNode, ctxt);
      default -> throw new IllegalArgumentException("Unsupported encoding type: " + encodingType);
    };
  }

  private Object readIntegerOrMaskValue(JsonNode valueNode, DeserializationContext ctxt,
                                        AttributeValue.AttributeValueBuilder builder)
      throws IOException {
    String value = ctxt.readTreeAsValue(valueNode, String.class);
    String attributeName = (String) ctxt.getAttribute("attributeName");
    if (attributeName != null && attributeName
        .toLowerCase()
        .contains("mask")) {
      KmipTag.Value kmipTag =
          KmipTag.fromName(StringUtils.convertTitleToPascalCase(attributeName));
      Function<String, ? extends KmipMaskType> fromMaskString =
          KmipMaskType.getFromMaskString(kmipTag);
      builder.maskString(value);
      return fromMaskString
          .apply(value)
          .getValue();
    }
    return ctxt.readTreeAsValue(valueNode, Integer.class);
  }

  private Object readEnumerationValue(JsonNode valueNode, DeserializationContext ctxt)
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

  private List<KmipDataType> readStructureValue(JsonNode node, DeserializationContext ctxt)
      throws IOException {
    List<KmipDataType> valueList = new ArrayList<>();
    Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      String fieldName = field.getKey();
      JsonNode fieldValue = field.getValue();

      if ("type".equals(fieldName) || "tag".equals(fieldName)) {
        continue;
      }

      if (fieldValue.isArray()) {
        for (JsonNode item : fieldValue) {
          valueList.add(readChild(fieldName, item, ctxt));
        }
      } else {
        valueList.add(readChild(fieldName, fieldValue, ctxt));
      }
    }
    return valueList;
  }

  private KmipDataType readChild(String fieldName, JsonNode node, DeserializationContext ctxt)
      throws IOException {
    String itemTag = fieldName;
    if ("TTLV".equals(itemTag) && node.has("tag")) {
      itemTag = node
          .get("tag")
          .asText();
    }
    ctxt.setAttribute("tag", itemTag);
    return ctxt.readTreeAsValue(node, KmipDataType.class);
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
