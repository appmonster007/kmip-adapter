package org.purplebean.kmip.codec.ttlv.model.core.structure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.api.KmipEnumeration;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvMapper;
import org.purplebean.kmip.model.core.enumeration.State;
import org.purplebean.kmip.model.core.structure.CustomAttribute;
import org.purplebean.kmip.model.core.type.AttributeValue;

/**
 * TTLV counterpart of the JSON/XML {@code CustomAttributeEnumerationValueJsonTest}/
 * {@code CustomAttributeEnumerationValueXmlTest}: a custom/vendor attribute name doesn't
 * resolve to a registered {@link org.purplebean.kmip.api.KmipTag}, so the {@link State} value
 * nested under it round-trips as a {@link KmipEnumeration.UnknownValue} that still preserves
 * its raw integer value (TTLV is binary, so there's no name-string ambiguity here).
 */
@DisplayName("CustomAttribute with enumeration value and unmapped attribute name (TTLV)")
class CustomAttributeEnumerationValueTtlvTest {

  @Test
  @DisplayName("round-trips without throwing and preserves the enum's integer value")
  void roundTripsEnumerationValueUnderCustomAttributeName() throws Exception {
    TtlvMapper mapper = KmipCodecManager.getTtlvMapper();
    CustomAttribute original =
        CustomAttribute.of("x-custom-state", AttributeValue.ofEnumeration(State.Standard.ACTIVE));

    byte[] ttlv = mapper.writeValueAsBytes(original);
    CustomAttribute decoded = mapper.readValue(ttlv, CustomAttribute.class);

    assertThat(decoded.getAttributeName().getValue()).isEqualTo("x-custom-state");
    assertThat(decoded.getAttributeValue().getValue())
        .isInstanceOfSatisfying(KmipEnumeration.Value.class,
            value -> assertThat(value.getValue())
                .isEqualTo(State.Standard.ACTIVE.getValue()));
  }
}
