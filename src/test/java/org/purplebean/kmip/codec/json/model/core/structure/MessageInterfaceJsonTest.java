package org.purplebean.kmip.codec.json.model.core.structure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.api.KmipContext;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.api.request.RequestMessageStructure;
import org.purplebean.kmip.api.response.ResponseMessageStructure;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.model.core.type.BatchCount;
import org.purplebean.kmip.model.core.type.TimeStamp;
import org.purplebean.kmip.model.v1x2.structure.request.RequestHeader;
import org.purplebean.kmip.model.v1x2.structure.request.RequestMessage;
import org.purplebean.kmip.model.v1x2.structure.response.ResponseHeader;
import org.purplebean.kmip.model.v1x2.structure.response.ResponseMessage;

/**
 * Regression coverage for
 * <a href="https://github.com/appmonster007/kmip-adapter/issues/112">issue #112</a>: reading a
 * JSON {@code RequestMessage}/{@code ResponseMessage} through the {@code RequestMessageStructure}
 * /{@code ResponseMessageStructure} interface types already succeeds for every KMIP spec. This
 * is a regression guard mirroring the TTLV coverage added for the same issue.
 */
@DisplayName("Message interface-typed Json Serialization Tests")
class MessageInterfaceJsonTest {

  private final JsonMapper jsonMapper = KmipCodecManager.getJsonMapper();

  @AfterEach
  void tearDown() {
    KmipContext.clear();
  }

  @Test
  @DisplayName("V1.2 RequestMessage round-trips through RequestMessageStructure interface")
  void requestMessage_v1x2_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V1_2);
    RequestMessage original = RequestMessage
        .builder()
        .requestHeader(RequestHeader
            .builder()
            .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(1, 2))
            .batchCount(BatchCount.of(0))
            .build())
        .build();

    assertInterfaceRoundTrip(original, RequestMessageStructure.class);
  }

  @Test
  @DisplayName("V1.2 ResponseMessage round-trips through ResponseMessageStructure interface")
  void responseMessage_v1x2_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V1_2);
    ResponseMessage original = ResponseMessage
        .builder()
        .responseHeader(ResponseHeader
            .builder()
            .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(1, 2))
            .timeStamp(TimeStamp.of(OffsetDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC)))
            .batchCount(BatchCount.of(0))
            .build())
        .build();

    assertInterfaceRoundTrip(original, ResponseMessageStructure.class);
  }

  @Test
  @DisplayName("V2.1 RequestMessage round-trips through RequestMessageStructure interface")
  void requestMessage_v2x1_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V2_1);
    org.purplebean.kmip.model.v2x1.structure.request.RequestMessage original =
        org.purplebean.kmip.model.v2x1.structure.request.RequestMessage
            .builder()
            .requestHeader(org.purplebean.kmip.model.v2x1.structure.request.RequestHeader
                .builder()
                .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(2, 1))
                .batchCount(BatchCount.of(0))
                .build())
            .build();

    assertInterfaceRoundTrip(original, RequestMessageStructure.class);
  }

  @Test
  @DisplayName("V2.1 ResponseMessage round-trips through ResponseMessageStructure interface")
  void responseMessage_v2x1_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V2_1);
    org.purplebean.kmip.model.v2x1.structure.response.ResponseMessage original =
        org.purplebean.kmip.model.v2x1.structure.response.ResponseMessage
            .builder()
            .responseHeader(org.purplebean.kmip.model.v2x1.structure.response.ResponseHeader
                .builder()
                .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(2, 1))
                .timeStamp(TimeStamp.of(OffsetDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC)))
                .batchCount(BatchCount.of(0))
                .build())
            .build();

    assertInterfaceRoundTrip(original, ResponseMessageStructure.class);
  }

  @Test
  @DisplayName("V3.0 RequestMessage round-trips through RequestMessageStructure interface")
  void requestMessage_v3x0_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V3_0);
    org.purplebean.kmip.model.v2x1.structure.request.RequestMessage original =
        org.purplebean.kmip.model.v2x1.structure.request.RequestMessage
            .builder()
            .requestHeader(org.purplebean.kmip.model.v3x0.structure.request.RequestHeader
                .builder()
                .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(3, 0))
                .build())
            .build();

    assertInterfaceRoundTrip(original, RequestMessageStructure.class);
  }

  @Test
  @DisplayName("V3.0 ResponseMessage round-trips through ResponseMessageStructure interface")
  void responseMessage_v3x0_interfaceRoundTrip() throws Exception {
    KmipContext.setSpec(KmipSpec.V3_0);
    org.purplebean.kmip.model.v2x1.structure.response.ResponseMessage original =
        org.purplebean.kmip.model.v2x1.structure.response.ResponseMessage
            .builder()
            .responseHeader(org.purplebean.kmip.model.v3x0.structure.response.ResponseHeader
                .builder()
                .protocolVersion(org.purplebean.kmip.model.core.structure.ProtocolVersion.of(3, 0))
                .timeStamp(TimeStamp.of(OffsetDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC)))
                .build())
            .build();

    assertInterfaceRoundTrip(original, ResponseMessageStructure.class);
  }

  private <T> void assertInterfaceRoundTrip(T original, Class<? super T> interfaceType)
      throws Exception {
    String serialized = jsonMapper.writeValueAsString(original);
    Object restored = jsonMapper.readValue(serialized, interfaceType);
    assertThat(restored).isEqualTo(original);
  }
}
