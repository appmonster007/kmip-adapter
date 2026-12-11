package org.purplebean.kmip.codec.json.deserializer.model.core;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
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
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.core.TtlvDataType;

/**
 * JSON deserializer for {@link TtlvDataType}.
 *
 * <p>{@link TtlvDataType} is recursive (a STRUCTURE value contains nested {@link TtlvDataType}
 * instances), so this class fully overrides {@link #deserialize(JsonParser,
 * DeserializationContext)} instead of using the {@code getTag}/{@code getType}/{@code
 * setValue}/{@code build} template hooks: each recursive call needs its own tag/encoding-type/
 * value local state, which plain Java recursion already provides for free on a per-call stack
 * frame. (An earlier version kept that state in instance fields, which is unsafe: deserializers
 * are registered once and shared across all callers of the cached mapper, so concurrent
 * decodes on different threads corrupted each other's state.)
 */
public class TtlvDataTypeJsonDeserializer
    extends AbstractKmipDataTypeJsonDeserializer<TtlvDataType, TtlvDataType.TtlvDataTypeBuilder> {

  /**
   * Constructs a new {@link TtlvDataTypeJsonDeserializer}.
   */
  public TtlvDataTypeJsonDeserializer() {
    super(null, null);
  }

  @Override
  protected TtlvDataType.TtlvDataTypeBuilder createBuilder() {
    return TtlvDataType.builder();
  }

  @Override
  public TtlvDataType deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
    JsonNode node = ctxt.readTree(p);
    if (node == null) {
      ctxt.reportInputMismatch(handledType(), "JSON node cannot be null");
      return null;
    }

    TtlvDataType.TtlvDataTypeBuilder builder = createBuilder();

    KmipTag.Value nodeTag = readTag(node, ctxt, builder);
    if (nodeTag == null) {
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

    Object value = readValue(encodingType, nodeTag, valueNode, ctxt);
    if (encodingType == EncodingType.STRUCTURE && value instanceof List<?> valueList) {
      builder.value(valueList.toArray(KmipDataType[]::new));
    } else {
      builder.value(value);
    }

    TtlvDataType result = builder.build();
    verifyVersionSupport(result);
    return result;
  }

  private KmipTag.Value readTag(JsonNode node, DeserializationContext ctxt,
                                TtlvDataType.TtlvDataTypeBuilder builder) throws IOException {
    JsonNode nameNode = node.get("name");
    JsonNode tagNode = node.get("tag");

    String tag = null;
    String name = null;
    if (tagNode != null && tagNode.isTextual()) {
      tag = tagNode.asText();
    }
    if (nameNode != null && nameNode.isTextual()) {
      name = nameNode.asText();
    }

    if (tag == null) {
      ctxt.reportInputMismatch(KmipTag.class,
          "Expected 'name' or 'tag' field with string value in object");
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
    }
    builder.kmipTag(nodeTag.inst());
    return nodeTag;
  }

  private EncodingType readEncodingType(JsonNode node, DeserializationContext ctxt,
                                        TtlvDataType.TtlvDataTypeBuilder builder)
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

  private Object readValue(EncodingType encodingType, KmipTag.Value nodeTag, JsonNode valueNode,
                           DeserializationContext ctxt) throws IOException {
    return switch (encodingType) {
      case INTEGER, INTERVAL -> ctxt.readTreeAsValue(valueNode, Integer.class);
      case LONG_INTEGER -> ctxt.readTreeAsValue(valueNode, Long.class);
      case BIG_INTEGER -> ctxt.readTreeAsValue(valueNode, BigInteger.class);
      case BOOLEAN -> ctxt.readTreeAsValue(valueNode, Boolean.class);
      case TEXT_STRING -> ctxt.readTreeAsValue(valueNode, String.class);
      case BYTE_STRING -> ctxt.readTreeAsValue(valueNode, ByteBuffer.class);
      case DATE_TIME -> ctxt.readTreeAsValue(valueNode, OffsetDateTime.class);
      case ENUMERATION -> readEnumerationValue(nodeTag, valueNode, ctxt);
      case STRUCTURE -> readStructureValue(valueNode, ctxt);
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

  private List<KmipDataType> readStructureValue(JsonNode valueNode, DeserializationContext ctxt)
      throws IOException {
    List<KmipDataType> valueList = new ArrayList<>();
    if (!valueNode.isArray()) {
      return valueList;
    }
    for (JsonNode child : valueNode) {
      if (!child.has("tag") || !child.has("type")) {
        continue;
      }
      valueList.add(ctxt.readTreeAsValue(child, TtlvDataType.class));
    }
    return valueList;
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
