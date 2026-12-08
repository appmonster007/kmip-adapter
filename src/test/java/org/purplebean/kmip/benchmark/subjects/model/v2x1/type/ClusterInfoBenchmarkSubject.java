package org.purplebean.kmip.benchmark.subjects.model.v2x1.type;

import lombok.Getter;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.model.v2x1.type.ClusterInfo;

/**
 * Benchmark subject for {@link ClusterInfo}.
 */
public class ClusterInfoBenchmarkSubject extends KmipBenchmarkSubject<ClusterInfo> {

  @Getter private KmipSpec spec = KmipSpec.UnknownVersion;

  /**
   * Creates the subject from a default {@link ClusterInfo} instance.
   */
  public ClusterInfoBenchmarkSubject() throws Exception {
    ClusterInfo subject = ClusterInfo.of("default-string");
    initialize(subject, ClusterInfo.class);
  }

  @Override
  public String name() {
    return "ClusterInfo";
  }
}