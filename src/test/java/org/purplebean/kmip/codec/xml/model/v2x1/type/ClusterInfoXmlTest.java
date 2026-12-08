package org.purplebean.kmip.codec.xml.model.v2x1.type;

import org.junit.jupiter.api.DisplayName;
import org.purplebean.kmip.model.v2x1.type.ClusterInfo;
import org.purplebean.kmip.test.suite.AbstractXmlSerializationTestSuite;

@DisplayName("ClusterInfo Xml Serialization Tests")
class ClusterInfoXmlTest extends AbstractXmlSerializationTestSuite<ClusterInfo> {

  @Override
  public Class<ClusterInfo> type() {
    return ClusterInfo.class;
  }

  @Override
  public ClusterInfo createDefault() {
    return ClusterInfo.of("default-string");
  }

  @Override
  public ClusterInfo createVariant() {
    return ClusterInfo.of("variant-string");
  }
}