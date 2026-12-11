package org.purplebean.kmip.benchmark.subjects.model.core.structure;

import lombok.Getter;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.benchmark.api.KmipBenchmarkSubject;
import org.purplebean.kmip.model.core.enumeration.State;
import org.purplebean.kmip.model.core.structure.Attribute;

/**
 * Benchmark subject for {@link Attribute}.
 */
public class AttributeBenchmarkSubject extends KmipBenchmarkSubject<Attribute> {

  @Getter
  private final KmipSpec spec = KmipSpec.V1_2;

  /**
   * Constructs a new {@link AttributeBenchmarkSubject}.
   */
  public AttributeBenchmarkSubject() throws Exception {
    Attribute attribute = Attribute.of(State.Standard.COMPROMISED.inst());
    initialize(attribute, Attribute.class);
  }

  @Override
  public String name() {
    return "core.structure.Attribute";
  }

}
