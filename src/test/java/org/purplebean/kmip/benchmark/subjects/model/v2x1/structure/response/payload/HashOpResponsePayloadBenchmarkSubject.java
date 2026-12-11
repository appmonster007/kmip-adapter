package org.purplebean.kmip.benchmark.subjects.model.v2x1.structure.response.payload;

import lombok.Getter;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.model.v2x1.structure.response.payload.HashOpResponsePayload;

/**
 * Benchmark subject for {@link HashOpResponsePayload}.
 */
public class HashOpResponsePayloadBenchmarkSubject
    extends KmipBenchmarkSubject<HashOpResponsePayload> {

  @Getter
  private final KmipSpec spec = KmipSpec.UnknownVersion;

  /**
   * Constructs a new {@link HashOpResponsePayloadBenchmarkSubject}.
   */
  public HashOpResponsePayloadBenchmarkSubject() throws Exception {
    HashOpResponsePayload subject = HashOpResponsePayload
        .builder()
        .build();
    initialize(subject, HashOpResponsePayload.class);
  }

  @Override
  public String name() {
    return "v2x1.structure.response.payload.HashOpResponsePayload";
  }
}