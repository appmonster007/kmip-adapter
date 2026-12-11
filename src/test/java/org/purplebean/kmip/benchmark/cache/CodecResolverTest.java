package org.purplebean.kmip.benchmark.cache;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.purplebean.kmip.model.core.enumeration.AlternativeNameType;

/**
 * Verifies that {@link CodecResolver} actually resolves the real, concrete serializer and
 * deserializer classes wired up (via {@code ServiceLoader} + {@code handledType()}) for a known
 * model type, rather than silently falling back to {@code null} for everything.
 */
class CodecResolverTest {

  @Test
  void resolvesRealTtlvJsonAndXmlHandlersForKnownModelType() {
    Class<?> modelType = AlternativeNameType.class;

    assertThat(CodecResolver.resolveSerializer(CodecResolver.Format.TTLV, modelType))
        .as("TTLV serializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeTtlvSerializer"));
    assertThat(CodecResolver.resolveDeserializer(CodecResolver.Format.TTLV, modelType))
        .as("TTLV deserializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeTtlvDeserializer"));

    assertThat(CodecResolver.resolveSerializer(CodecResolver.Format.JSON, modelType))
        .as("JSON serializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeJsonSerializer"));
    assertThat(CodecResolver.resolveDeserializer(CodecResolver.Format.JSON, modelType))
        .as("JSON deserializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeJsonDeserializer"));

    assertThat(CodecResolver.resolveSerializer(CodecResolver.Format.XML, modelType))
        .as("XML serializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeXmlSerializer"));
    assertThat(CodecResolver.resolveDeserializer(CodecResolver.Format.XML, modelType))
        .as("XML deserializer")
        .isNotNull()
        .satisfies(c -> assertThat(c.getName()).contains("AlternativeNameTypeXmlDeserializer"));
  }

  @Test
  void returnsNullRatherThanThrowingForAnUnrelatedType() {
    // Thread has no KMIP serializer/deserializer registered for any format.
    assertThat(CodecResolver.resolveSerializer(CodecResolver.Format.TTLV, Thread.class))
        .isNull();
    assertThat(CodecResolver.resolveDeserializer(CodecResolver.Format.JSON, Thread.class))
        .isNull();
  }
}
