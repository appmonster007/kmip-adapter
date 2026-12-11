package org.purplebean.kmip.codec.xml.model.core.structure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.model.core.enumeration.State;
import org.purplebean.kmip.model.core.structure.CustomAttribute;
import org.purplebean.kmip.model.core.type.AttributeValue;

/**
 * XML counterpart of the JSON {@code CustomAttributeEnumerationValueJsonTest}: a custom/vendor
 * attribute name doesn't resolve to a registered {@link org.purplebean.kmip.api.KmipTag}, but
 * its {@link State} value still serializes by its registered name (e.g. {@code "Active"}), not
 * as a number or hex string, and the XML deserializer must read that back without crashing. Per
 * the KMIP spec, the receiver isn't required to interpret a custom attribute's value, so it's
 * read back as the plain {@link String} name rather than a resolved enum constant.
 */
@DisplayName("CustomAttribute with enumeration value and unmapped attribute name (XML)")
class CustomAttributeEnumerationValueXmlTest {

  @Test
  @DisplayName("round-trips without throwing and preserves the enum's name")
  void roundTripsEnumerationValueUnderCustomAttributeName() throws Exception {
    XmlMapper mapper = KmipCodecManager.getXmlMapper();
    CustomAttribute original =
        CustomAttribute.of("x-custom-state", AttributeValue.ofEnumeration(State.Standard.ACTIVE));

    String xml = mapper.writeValueAsString(original);
    CustomAttribute decoded = mapper.readValue(xml, CustomAttribute.class);

    assertThat(decoded.getAttributeName().getValue()).isEqualTo("x-custom-state");
    assertThat(decoded.getAttributeValue().getValue())
        .isEqualTo(State.Standard.ACTIVE.getDescription());
  }
}
