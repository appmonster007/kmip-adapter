package org.purplebean.kmip.codec.xml.deserializer.model.core;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.xml.deser.FromXmlParser;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipContext;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.xml.deserializer.api.AbstractKmipDataTypeXmlDeserializer;
import org.purplebean.kmip.model.core.TtlvDataType;

/**
 * XML deserializer for {@link TtlvDataType}.
 *
 * <p>{@link TtlvDataType} is recursive (a STRUCTURE value contains nested {@link TtlvDataType}
 * instances), so this class fully overrides {@link #deserialize(JsonParser,
 * DeserializationContext)} instead of using the {@code getTag}/{@code getType}/{@code
 * setValue}/{@code build} template hooks: each recursive call needs its own tag/encoding-type/
 * value local state, which plain Java recursion already provides for free on a per-call stack
 * frame. (An earlier version kept that state in instance fields, which is unsafe: deserializers
 * are registered once and shared across all callers of the cached mapper, so concurrent
 * decodes on different threads corrupted each other's state.) The base class's own
 * {@code ctxt.setAttribute("tag", ...)}/{@code getAttribute("tag")} relay, used to hand a
 * recursive call the XML element name it can no longer read off a real {@link FromXmlParser},
 * is untouched and reproduced here as-is.
 */
public class TtlvDataTypeXmlDeserializer
    extends AbstractKmipDataTypeXmlDeserializer<TtlvDataType, TtlvDataType.TtlvDataTypeBuilder> {

  /**
   * Constructs a new {@link TtlvDataTypeXmlDeserializer}.
   */
  public TtlvDataTypeXmlDeserializer() {
    super(null, null);
  }

  @Override
  protected TtlvDataType.TtlvDataTypeBuilder createBuilder() {
    return TtlvDataType.builder();
  }

  @Override
  public TtlvDataType deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
    if (p.currentToken() == null) {
      p.nextToken();
    }

    String xmlTagName;
    if (p instanceof FromXmlParser xmlParser) {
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

    TtlvDataType.TtlvDataTypeBuilder builder = createBuilder();

    KmipTag.Value nodeTag = readTag(xmlTagName, node, ctxt, builder);
    if (nodeTag == null) {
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
      value = readScalarValue(encodingType, nodeTag, valueNode, ctxt);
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

  private KmipTag.Value readTag(String xmlTagName, JsonNode node, DeserializationContext ctxt,
                                TtlvDataType.TtlvDataTypeBuilder builder) throws IOException {
    String tag = xmlTagName;
    String name = null;

    if ("TTLV".equals(tag) && node.has("tag")) {
      tag = node
          .get("tag")
          .asText();
    }

    if (tag == null || tag.isEmpty()) {
      if (node.has("tag")) {
        tag = node
            .get("tag")
            .asText();
      } else if (node.has("name")) {
        name = node
            .get("name")
            .asText();
        tag = name;
      }
    }

    if (tag == null) {
      ctxt.reportInputMismatch(KmipTag.class, "Could not determine tag");
      return null;
    }

    KmipTag.Value nodeTag;
    try {
      nodeTag = KmipTag.fromName(tag);
    } catch (NoSuchElementException e) {
      String hexTag = tag;
      if (hexTag.matches("^[0-9][xX].*")) {
        hexTag = hexTag.replaceFirst("^[0-9][xX]", "");
      }
      try {
        byte[] tagBytes = HexFormat
            .of()
            .parseHex(hexTag);
        nodeTag = KmipTag.register(
            tagBytes,
            name,
            Stream
                .of(KmipSpec.UnknownVersion, KmipContext.getSpec())
                .collect(Collectors.toSet())
        );
      } catch (IllegalArgumentException ex) {
        throw new IllegalArgumentException("Unknown tag and not valid hex: " + tag, e);
      }
    }
    builder.kmipTag(nodeTag.inst());
    return nodeTag;
  }

  private EncodingType readEncodingType(JsonNode node, TtlvDataType.TtlvDataTypeBuilder builder) {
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

  private Object readScalarValue(EncodingType encodingType, KmipTag.Value nodeTag,
                                 JsonNode valueNode, DeserializationContext ctxt)
      throws IOException {
    return switch (encodingType) {
      case INTEGER, INTERVAL -> ctxt.readTreeAsValue(valueNode, Integer.class);
      case LONG_INTEGER -> ctxt.readTreeAsValue(valueNode, Long.class);
      case BIG_INTEGER -> ctxt.readTreeAsValue(valueNode, BigInteger.class);
      case BOOLEAN -> ctxt.readTreeAsValue(valueNode, Boolean.class);
      case TEXT_STRING -> ctxt.readTreeAsValue(valueNode, String.class);
      case BYTE_STRING -> ctxt.readTreeAsValue(valueNode, ByteBuffer.class);
      case DATE_TIME -> ctxt.readTreeAsValue(valueNode, OffsetDateTime.class);
      case ENUMERATION -> readEnumerationValue(nodeTag, valueNode, ctxt);
      default -> throw new IllegalArgumentException("Unsupported encoding type: " + encodingType);
    };
  }

  private Object readEnumerationValue(KmipTag.Value nodeTag, JsonNode valueNode,
                                      DeserializationContext ctxt) throws IOException {
    var factory = KmipEnumeration.getFromName(nodeTag);
    String value = ctxt.readTreeAsValue(valueNode, String.class);
    if (factory == null) {
      throw new IllegalArgumentException(
          String.format("Invalid value [%s] for enumeration tag %s", value,
              nodeTag.getDescription()));
    }
    return factory.apply(value);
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

  private TtlvDataType readChild(String fieldName, JsonNode node, DeserializationContext ctxt)
      throws IOException {
    String itemTag = fieldName;
    if ("TTLV".equals(itemTag) && node.has("tag")) {
      itemTag = node
          .get("tag")
          .asText();
    }
    ctxt.setAttribute("tag", itemTag);
    return ctxt.readTreeAsValue(node, TtlvDataType.class);
  }

  @Override
  protected void setValue(TtlvDataType.TtlvDataTypeBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; setValue() is unused");
  }

  @Override
  protected TtlvDataType build(TtlvDataType.TtlvDataTypeBuilder builder) {
    throw new UnsupportedOperationException(
        "deserialize() is fully overridden; build() is unused");
  }
}
