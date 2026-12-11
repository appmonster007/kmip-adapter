package org.purplebean.kmip.codec.json.model.core.structure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.model.core.enumeration.State;
import org.purplebean.kmip.model.core.structure.CustomAttribute;
import org.purplebean.kmip.model.core.type.AttributeValue;

/**
 * Regression test for a custom/vendor-named attribute whose value is a known
 * {@link org.purplebean.kmip.api.KmipEnumeration} value (e.g. {@link State}). The attribute's
 * own name doesn't resolve to a registered {@link org.purplebean.kmip.api.KmipTag}, but the
 * enumeration value still serializes by its registered name (e.g. {@code "Active"}), not as a
 * number or hex string, and the deserializer must read that back without crashing. Per the
 * KMIP spec, the receiver isn't required to interpret a custom attribute's value, so it's read
 * back as the plain {@link String} name rather than a resolved enum constant.
 */
@DisplayName("CustomAttribute with enumeration value and unmapped attribute name")
class CustomAttributeEnumerationValueJsonTest {

  @Test
  @DisplayName("round-trips without throwing and preserves the enum's name")
  void roundTripsEnumerationValueUnderCustomAttributeName() throws Exception {
    JsonMapper mapper = KmipCodecManager.getJsonMapper();
    CustomAttribute original =
        CustomAttribute.of("x-custom-state", AttributeValue.ofEnumeration(State.Standard.ACTIVE));

    String json = mapper.writeValueAsString(original);
    CustomAttribute decoded = mapper.readValue(json, CustomAttribute.class);

    assertThat(decoded.getAttributeName().getValue()).isEqualTo("x-custom-state");
    assertThat(decoded.getAttributeValue().getValue())
        .isEqualTo(State.Standard.ACTIVE.getDescription());
  }
}
