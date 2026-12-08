package org.purplebean.kmip.model.v2x1.type;

import org.junit.jupiter.api.DisplayName;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.test.suite.AbstractKmipDataTypeTestSuite;

@DisplayName("ClusterInfo Domain Tests")
class ClusterInfoTest extends AbstractKmipDataTypeTestSuite<ClusterInfo> {

  @Override
  protected void setupDefaultSpec() {
    defaultSpec = KmipSpec.UnknownVersion;
  }

  @Override
  protected Class<ClusterInfo> type() {
    return ClusterInfo.class;
  }

  @Override
  protected ClusterInfo createDefault() {
    return ClusterInfo.of("default-string");
  }

  @Override
  protected EncodingType expectedEncodingType() {
    return EncodingType.TEXT_STRING;
  }
}