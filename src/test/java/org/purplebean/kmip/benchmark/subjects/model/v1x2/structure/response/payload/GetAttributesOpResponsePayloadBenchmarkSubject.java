package org.purplebean.kmip.benchmark.subjects.model.v1x2.structure.response.payload;

import lombok.Getter;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.model.core.structure.Attribute;
import org.purplebean.kmip.model.core.type.AttributeName;
import org.purplebean.kmip.model.core.type.AttributeValue;
import org.purplebean.kmip.model.core.type.UniqueIdentifier;
import org.purplebean.kmip.model.v1x2.structure.response.payload.GetAttributesOpResponsePayload;

/**
 * Benchmark subject for {@link GetAttributesOpResponsePayload}.
 */
public class GetAttributesOpResponsePayloadBenchmarkSubject
    extends KmipBenchmarkSubject<GetAttributesOpResponsePayload> {

  @Getter
  private final KmipSpec spec = KmipSpec.V1_2;

  /**
   * Constructs a new {@link GetAttributesOpResponsePayloadBenchmarkSubject}.
   */
  public GetAttributesOpResponsePayloadBenchmarkSubject() throws Exception {
    GetAttributesOpResponsePayload subject = GetAttributesOpResponsePayload
        .builder()
        .uniqueIdentifier(UniqueIdentifier.of("123e4567-e89b-12d3-a456-426614174000"))
        .attribute(
            Attribute.of(AttributeName.of("Attribute1"), AttributeValue.ofTextString("Value1")))
        .attribute(
            Attribute.of(AttributeName.of("Attribute2"), AttributeValue.ofTextString("Value2")))
        .build();
    initialize(subject, GetAttributesOpResponsePayload.class);
  }

  @Override
  public String name() {
    return "v1x2.structure.response.payload.GetAttributesOpResponsePayload";
  }
}
