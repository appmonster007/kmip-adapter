package org.purplebean.kmip.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Represents a KMIP (Key Management Interoperability Protocol) Enumeration data type.
 *
 * <p>This interface extends {@link KmipDataType} and serves as the base for all KMIP
 * enumerations. An enumeration in KMIP is a set of named integer constants that
 * represent specific values for a given attribute or parameter (e.g., Result Status,
 * Cryptographic Algorithm).
 *
 * <p><b>Key Characteristics:</b></p>
 * <ul>
 *   <li><b>Fixed Encoding:</b> All KMIP enumerations have a predefined {@link EncodingType}
 *       of {@code ENUMERATION}.</li>
 *   <li><b>Integer Value:</b> Each enumeration constant has an underlying integer value
 *       that is used in the TTLV encoding.</li>
 *   <li><b>Descriptive Name:</b> Each enumeration constant also has a human-readable
 *       description or name.</li>
 * </ul>
 *
 * <p>Implementations of this interface will provide the specific set of constants for a
 * particular KMIP enumeration, along with methods to access their values and descriptions.</p>
 *
 * @see KmipDataType
 * @see EncodingType
 */
public interface KmipEnumeration extends KmipDataType {

  /**
   * The fixed encoding type for all KMIP Enumerations, which is always
   * {@link EncodingType#ENUMERATION}.
   */
  EncodingType encodingType = EncodingType.ENUMERATION;

  /**
   * A registry mapping a unique key (KMIP spec, KMIP tag) to a function that can
   * resolve an enumeration value from its name.
   */
  Map<RegistryKey, Function<String, Value<?>>> FROM_NAME_REGISTRY = new ConcurrentHashMap<>();

  /**
   * A registry mapping a unique key (KMIP spec, KMIP tag) to a function that can
   * resolve an enumeration value from its integer value.
   */
  Map<RegistryKey, Function<Integer, Value<?>>> FROM_VALUE_REGISTRY = new ConcurrentHashMap<>();

  /**
   * Registers functions to resolve enumeration values from names and integer values.
   *
   * @param spec         The {@link KmipSpec} version.
   * @param kmipTagValue The {@link KmipTag.Value} of the enumeration.
   * @param fromName     The function to resolve from name.
   * @param fromValue    The function to resolve from integer value.
   */
  static void register(
      KmipSpec spec,
      KmipTag.Value kmipTagValue,
      Function<String, Value<?>> fromName,
      Function<Integer, Value<?>> fromValue
  ) {
    FROM_NAME_REGISTRY.put(new RegistryKey(spec, kmipTagValue), fromName);
    FROM_VALUE_REGISTRY.put(new RegistryKey(spec, kmipTagValue), fromValue);
  }

  /**
   * Retrieves the registered function to resolve an enumeration value from its name.
   *
   * @param kmipTagValue The {@link KmipTag.Value} of the enumeration.
   * @return The registered function, or {@code null} if not found.
   */
  static Function<String, Value<?>> getFromName(KmipTag.Value kmipTagValue) {
    KmipSpec spec = KmipContext.getSpec();
    return FROM_NAME_REGISTRY.get(new RegistryKey(spec, kmipTagValue));
  }

  /**
   * Retrieves the registered function to resolve an enumeration value from its integer value.
   *
   * @param kmipTagValue The {@link KmipTag.Value} of the enumeration.
   * @return The registered function, or {@code null} if not found.
   */
  static Function<Integer, Value<?>> getFromValue(KmipTag.Value kmipTagValue) {
    KmipSpec spec = KmipContext.getSpec();
    return FROM_VALUE_REGISTRY.get(new RegistryKey(spec, kmipTagValue));
  }

  /**
   * Gets the integer value of the enumeration constant.
   *
   * <p>This is the value that is used in the TTLV encoding of the KMIP message.
   *
   * @return The integer value of the enumeration.
   */
  int getIntValue();

  /**
   * Gets the human-readable description of the enumeration constant.
   *
   * @return The string description of the enumeration.
   */
  String getDescription();

  /**
   * Represents a specific value of a KMIP enumeration.
   *
   * @param <T> the type of the enumeration implementation.
   */
  interface Value<T> {
    /**
     * Returns the integer value of the enumeration.
     *
     * @return the integer value of the enumeration.
     */
    int getValue();

    /**
     * Returns the description of the enumeration.
     *
     * @return the description of the enumeration.
     */
    String getDescription();

    /**
     * Returns whether the enumeration is supported in the current KMIP context.
     *
     * @return true if the enumeration is supported in the current KMIP context, false otherwise.
     */
    boolean isSupported();

    /**
     * Returns whether the enumeration is a custom extension.
     *
     * @return true if the enumeration is a custom extension, false otherwise.
     */
    boolean isCustom();

    /**
     * Returns a new instance of the {@link T} with the current value.
     *
     * @return a new instance of the {@link T} with the current value.
     */
    T inst();
  }

  /**
   * A {@link Value} for an enumeration constant that cannot be resolved to any registered
   * {@link KmipEnumeration} implementation class. This happens when the attribute carrying the
   * value has a custom/vendor name that isn't itself a registered {@link KmipTag} — there's then
   * no way to know which enumeration class's registry to consult, whether the wire form was a
   * hex string (a genuinely out-of-registry/extension value, so only the integer is known) or a
   * plain name string (a registered enum constant's name, serialized the normal way, but reached
   * through an attribute name the reader can't map back to that enum class, so only the
   * description is known). Preserves whichever of the two is known instead of throwing, at the
   * cost of losing the specific enumeration type.
   */
  final class UnknownValue implements Value<UnknownValue> {
    private final int value;
    private final String description;

    private UnknownValue(int value, String description) {
      this.value = value;
      this.description = description;
    }

    /**
     * Creates an {@link UnknownValue} for a wire value read as a raw integer (e.g. an
     * out-of-registry/extension value written as a hex string).
     */
    public static UnknownValue ofValue(int value) {
      return new UnknownValue(value, String.format("0x%08X", value));
    }

    /**
     * Creates an {@link UnknownValue} for a wire value read as a name string whose owning
     * enumeration class could not be determined.
     */
    public static UnknownValue ofDescription(String description) {
      return new UnknownValue(0, description);
    }

    @Override
    public int getValue() {
      return value;
    }

    @Override
    public String getDescription() {
      return description;
    }

    @Override
    public boolean isSupported() {
      return true;
    }

    @Override
    public boolean isCustom() {
      return true;
    }

    @Override
    public UnknownValue inst() {
      return this;
    }
  }

  /**
   * A composite key for the enumeration registries.
   *
   * @param spec         The KMIP specification version.
   * @param kmipTagValue The KMIP tag.
   */
  record RegistryKey(KmipSpec spec, KmipTag.Value kmipTagValue) {
  }
}
