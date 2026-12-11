package org.purplebean.kmip.codec.json.deserializer.model.core.structure;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import java.io.IOException;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.codec.json.deserializer.api.AbstractKmipDataTypeJsonDeserializer;
import org.purplebean.kmip.model.core.structure.CustomAttribute;
import org.purplebean.kmip.model.core.type.AttributeName;
import org.purplebean.kmip.model.core.type.AttributeValue;

/**
 * JSON deserializer for {@link CustomAttribute}.
 */
public class CustomAttributeJsonDeserializer extends
    AbstractKmipDataTypeJsonDeserializer<CustomAttribute, CustomAttribute.CustomAttributeBuilder> {

  /**
   * Constructs a new {@link CustomAttributeJsonDeserializer}.
   */
  public CustomAttributeJsonDeserializer() {
    super(CustomAttribute.kmipTag, CustomAttribute.encodingType);
  }

  @Override
  protected CustomAttribute.CustomAttributeBuilder createBuilder() {
    return CustomAttribute.builder();
  }

  @Override
  protected void setValue(CustomAttribute.CustomAttributeBuilder builder, String tag, String type,
                          JsonParser p, DeserializationContext ctxt) throws IOException {
    KmipTag.Value nodeTag = KmipTag.fromName(tag);
    switch (nodeTag) {
      case KmipTag.Standard.ATTRIBUTE_NAME -> {
        AttributeName attributeName = ctxt.readValue(p, AttributeName.class);
        ctxt.setAttribute("attributeName", attributeName.getValue());
        builder.attributeName(attributeName);
      }
      case KmipTag.Standard.ATTRIBUTE_VALUE ->
          builder.attributeValue(ctxt.readValue(p, AttributeValue.class));
      default -> throw new IllegalArgumentException("Unsupported tag: " + nodeTag);
    }
  }

  @Override
  protected CustomAttribute build(CustomAttribute.CustomAttributeBuilder builder) {
    return builder.build();
  }
}
