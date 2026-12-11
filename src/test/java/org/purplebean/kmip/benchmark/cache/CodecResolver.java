package org.purplebean.kmip.benchmark.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.ServiceLoader;
import org.purplebean.kmip.codec.json.deserializer.api.KmipDataTypeJsonDeserializer;
import org.purplebean.kmip.codec.json.serializer.api.KmipDataTypeJsonSerializer;
import org.purplebean.kmip.codec.ttlv.deserializer.api.KmipDataTypeTtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvDeserializer;
import org.purplebean.kmip.codec.ttlv.mapper.TtlvSerializer;
import org.purplebean.kmip.codec.ttlv.serializer.api.KmipDataTypeTtlvSerializer;
import org.purplebean.kmip.codec.xml.deserializer.api.KmipDataTypeXmlDeserializer;
import org.purplebean.kmip.codec.xml.serializer.api.KmipDataTypeXmlSerializer;

/**
 * Resolves, at runtime, the concrete serializer/deserializer class that actually handles a given
 * KMIP model class for TTLV, JSON, or XML.
 *
 * <p>This mirrors (rather than guesses at) how the real codec modules wire themselves up:
 * {@code KmipTtlvModule}, {@code KmipJsonModule}, and {@code KmipXmlModule} all discover their
 * handlers via {@link ServiceLoader} and register them under the {@code Class} returned by each
 * handler's {@code handledType()} (reflection over the handler's own generic superclass — see
 * e.g. {@code TtlvSerializer#handledType()}). Re-running that exact discovery here means the
 * change-detection hash tracks whatever class is genuinely wired up for a type, which stays
 * correct across future package/naming refactors instead of drifting out of sync with a
 * hand-maintained naming convention.
 *
 * <p>Lookup order for TTLV matches {@code TtlvMapper}'s own resolution: exact type, then walk up
 * the superclass chain, then the directly implemented interfaces. JSON/XML lookups are exact-type
 * only, matching how {@code SimpleModule.addSerializer}/{@code addDeserializer} register handlers.
 */
public final class CodecResolver {

  private CodecResolver() {
  }

  /** The three wire formats a KMIP model type can be serialized to/from. */
  public enum Format {
    TTLV, JSON, XML
  }

  private static final Index TTLV_INDEX = buildTtlvIndex();
  private static final Index JSON_INDEX = buildJsonIndex();
  private static final Index XML_INDEX = buildXmlIndex();

  /**
   * Returns the class that serializes {@code type} for {@code format}, or {@code null} if none is
   * registered (e.g. the type only has a deserializer, or no handler could be resolved).
   */
  public static Class<?> resolveSerializer(Format format, Class<?> type) {
    return resolve(indexFor(format).serializers, type, format == Format.TTLV);
  }

  /**
   * Returns the class that deserializes {@code type} for {@code format}, or {@code null} if none
   * is registered.
   */
  public static Class<?> resolveDeserializer(Format format, Class<?> type) {
    return resolve(indexFor(format).deserializers, type, format == Format.TTLV);
  }

  private static Index indexFor(Format format) {
    return switch (format) {
      case TTLV -> TTLV_INDEX;
      case JSON -> JSON_INDEX;
      case XML -> XML_INDEX;
    };
  }

  private static Class<?> resolve(Map<Class<?>, Class<?>> map, Class<?> type,
      boolean walkHierarchy) {
    if (type == null) {
      return null;
    }
    Class<?> direct = map.get(type);
    if (direct != null || !walkHierarchy) {
      return direct;
    }
    Class<?> current = type.getSuperclass();
    while (current != null && current != Object.class) {
      Class<?> found = map.get(current);
      if (found != null) {
        return found;
      }
      current = current.getSuperclass();
    }
    for (Class<?> iface : type.getInterfaces()) {
      Class<?> found = map.get(iface);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private static Index buildTtlvIndex() {
    Index index = new Index();
    for (TtlvSerializer<?> ser : ServiceLoader.load(TtlvSerializer.class)) {
      registerQuietly(index.serializers, safeHandledType(ser::handledType), ser.getClass());
    }
    for (KmipDataTypeTtlvSerializer<?> ser : ServiceLoader.load(KmipDataTypeTtlvSerializer.class)) {
      registerQuietly(index.serializers, safeHandledType(ser::handledType), ser.getClass());
    }
    for (TtlvDeserializer<?> deser : ServiceLoader.load(TtlvDeserializer.class)) {
      registerQuietly(index.deserializers, safeHandledType(deser::handledType), deser.getClass());
    }
    for (KmipDataTypeTtlvDeserializer<?> deser : ServiceLoader.load(
        KmipDataTypeTtlvDeserializer.class)) {
      registerQuietly(index.deserializers, safeHandledType(deser::handledType), deser.getClass());
    }
    return index;
  }

  private static Index buildJsonIndex() {
    Index index = new Index();
    for (KmipDataTypeJsonSerializer<?> ser : ServiceLoader.load(KmipDataTypeJsonSerializer.class)) {
      registerQuietly(index.serializers, safeHandledType(ser::handledType), ser.getClass());
    }
    for (KmipDataTypeJsonDeserializer<?> deser : ServiceLoader.load(
        KmipDataTypeJsonDeserializer.class)) {
      registerQuietly(index.deserializers, safeHandledType(deser::handledType), deser.getClass());
    }
    return index;
  }

  private static Index buildXmlIndex() {
    Index index = new Index();
    for (KmipDataTypeXmlSerializer<?> ser : ServiceLoader.load(KmipDataTypeXmlSerializer.class)) {
      registerQuietly(index.serializers, safeHandledType(ser::handledType), ser.getClass());
    }
    for (KmipDataTypeXmlDeserializer<?> deser : ServiceLoader.load(
        KmipDataTypeXmlDeserializer.class)) {
      registerQuietly(index.deserializers, safeHandledType(deser::handledType), deser.getClass());
    }
    return index;
  }

  private static Class<?> safeHandledType(java.util.function.Supplier<Class<?>> supplier) {
    try {
      return supplier.get();
    } catch (Throwable t) {
      return null;
    }
  }

  private static void registerQuietly(Map<Class<?>, Class<?>> map, Class<?> handledType,
      Class<?> implClass) {
    if (handledType != null) {
      map.putIfAbsent(handledType, implClass);
    }
  }

  private static final class Index {
    private final Map<Class<?>, Class<?>> serializers = new HashMap<>();
    private final Map<Class<?>, Class<?>> deserializers = new HashMap<>();
  }
}
