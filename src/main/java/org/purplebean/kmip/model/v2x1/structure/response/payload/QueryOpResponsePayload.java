package org.purplebean.kmip.model.v2x1.structure.response.payload;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Builder;
import lombok.Data;
import lombok.Singular;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipContext;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.response.ResponsePayloadStructure;
import org.purplebean.kmip.model.core.enumeration.AttestationType;
import org.purplebean.kmip.model.core.enumeration.ClientRegistrationMethod;
import org.purplebean.kmip.model.core.enumeration.ObjectType;
import org.purplebean.kmip.model.core.enumeration.Operation;
import org.purplebean.kmip.model.core.structure.ExtensionInformation;
import org.purplebean.kmip.model.core.structure.ServerInformation;
import org.purplebean.kmip.model.core.type.ApplicationNamespace;
import org.purplebean.kmip.model.core.type.VendorIdentification;
import org.purplebean.kmip.model.v2x1.structure.CapabilityInformation;
import org.purplebean.kmip.model.v2x1.structure.DefaultsInformation;
import org.purplebean.kmip.model.v2x1.structure.ProfileInformation;
import org.purplebean.kmip.model.v2x1.structure.ProtectionStorageMasks;
import org.purplebean.kmip.model.v2x1.structure.RngParameters;
import org.purplebean.kmip.model.v2x1.structure.ValidationInformation;

/**
 * KMIP Query operation response payload (v2.1+, tag {@code 0x42007C}).
 *
 * <p>All fields are optional; server returns those matching the queried functions.
 */
@Data
@Builder(toBuilder = true)
public class QueryOpResponsePayload implements ResponsePayloadStructure {

  private static final Operation.Value operation = Operation.Standard.QUERY;
  private static final Set<KmipSpec> supportedVersions =
      Set.of(KmipSpec.UnknownVersion, KmipSpec.V2_0, KmipSpec.V2_1, KmipSpec.V3_0);

  static {
    for (KmipSpec spec : supportedVersions) {
      if (spec == KmipSpec.UnknownVersion || spec == KmipSpec.UnsupportedVersion) {
        continue;
      }
      KmipDataType.register(spec, kmipTag.getValue(), encodingType, QueryOpResponsePayload.class);
      ResponsePayloadStructure.register(spec, operation, QueryOpResponsePayload.class,
          QueryOpResponsePayload::of);
    }
  }

  @Singular
  private final List<Operation> operations;

  @Singular
  private final List<ObjectType> objectTypes;

  private final VendorIdentification vendorIdentification;

  private final ServerInformation serverInformation;

  @Singular
  private final List<ApplicationNamespace> applicationNamespaces;

  @Singular
  private final List<ExtensionInformation> extensionInformations;

  @Singular
  private final List<AttestationType> attestationTypes;

  @Singular
  private final List<RngParameters> rngParameters;

  @Singular
  private final List<ProfileInformation> profileInformations;

  @Singular
  private final List<ValidationInformation> validationInformations;

  private final CapabilityInformation capabilityInformation;

  @Singular
  private final List<ClientRegistrationMethod> clientRegistrationMethods;

  private final DefaultsInformation defaultsInformation;

  private final ProtectionStorageMasks protectionStorageMasks;

  @Builder
  private QueryOpResponsePayload(
      List<Operation> operations,
      List<ObjectType> objectTypes,
      VendorIdentification vendorIdentification,
      ServerInformation serverInformation,
      List<ApplicationNamespace> applicationNamespaces,
      List<ExtensionInformation> extensionInformations,
      List<AttestationType> attestationTypes,
      List<RngParameters> rngParameters,
      List<ProfileInformation> profileInformations,
      List<ValidationInformation> validationInformations,
      CapabilityInformation capabilityInformation,
      List<ClientRegistrationMethod> clientRegistrationMethods,
      DefaultsInformation defaultsInformation,
      ProtectionStorageMasks protectionStorageMasks
  ) {
    this.operations = operations;
    this.objectTypes = objectTypes;
    this.vendorIdentification = vendorIdentification;
    this.serverInformation = serverInformation;
    this.applicationNamespaces = applicationNamespaces;
    this.extensionInformations = extensionInformations;
    this.attestationTypes = attestationTypes;
    this.rngParameters = rngParameters;
    this.profileInformations = profileInformations;
    this.validationInformations = validationInformations;
    this.capabilityInformation = capabilityInformation;
    this.clientRegistrationMethods = clientRegistrationMethods;
    this.defaultsInformation = defaultsInformation;
    this.protectionStorageMasks = protectionStorageMasks;
    validate();
  }

  /**
   * Returns the {@link QueryOpResponsePayload} instance wrapping the given value.
   */
  public static QueryOpResponsePayload of(List<KmipDataType> values) {
    var builder = QueryOpResponsePayload.builder();
    Map<KmipTag, List<KmipDataType>> map = values
        .stream()
        .collect(Collectors.groupingBy(KmipDataType::getKmipTag));
    if (map.containsKey(Operation.kmipTag)) {
      map
          .get(Operation.kmipTag)
          .forEach(item -> builder.operation((Operation) item));
    }
    if (map.containsKey(ObjectType.kmipTag)) {
      map
          .get(ObjectType.kmipTag)
          .forEach(item -> builder.objectType((ObjectType) item));
    }
    if (map.containsKey(VendorIdentification.kmipTag)) {
      builder.vendorIdentification((VendorIdentification) map
          .get(VendorIdentification.kmipTag)
          .getFirst());
    }
    if (map.containsKey(ServerInformation.kmipTag)) {
      builder.serverInformation((ServerInformation) map
          .get(ServerInformation.kmipTag)
          .getFirst());
    }
    if (map.containsKey(ApplicationNamespace.kmipTag)) {
      map
          .get(ApplicationNamespace.kmipTag)
          .forEach(item -> builder.applicationNamespace((ApplicationNamespace) item));
    }
    if (map.containsKey(ExtensionInformation.kmipTag)) {
      map
          .get(ExtensionInformation.kmipTag)
          .forEach(item -> builder.extensionInformation((ExtensionInformation) item));
    }
    if (map.containsKey(AttestationType.kmipTag)) {
      map
          .get(AttestationType.kmipTag)
          .forEach(item -> builder.attestationType((AttestationType) item));
    }
    if (map.containsKey(RngParameters.kmipTag)) {
      map
          .get(RngParameters.kmipTag)
          .forEach(item -> builder.rngParameter((RngParameters) item));
    }
    if (map.containsKey(ProfileInformation.kmipTag)) {
      map
          .get(ProfileInformation.kmipTag)
          .forEach(item -> builder.profileInformation((ProfileInformation) item));
    }
    if (map.containsKey(ValidationInformation.kmipTag)) {
      map
          .get(ValidationInformation.kmipTag)
          .forEach(item -> builder.validationInformation((ValidationInformation) item));
    }
    if (map.containsKey(CapabilityInformation.kmipTag)) {
      builder.capabilityInformation((CapabilityInformation) map
          .get(CapabilityInformation.kmipTag)
          .getFirst());
    }
    if (map.containsKey(ClientRegistrationMethod.kmipTag)) {
      map
          .get(ClientRegistrationMethod.kmipTag)
          .forEach(item -> builder.clientRegistrationMethod((ClientRegistrationMethod) item));
    }
    if (map.containsKey(DefaultsInformation.kmipTag)) {
      builder.defaultsInformation((DefaultsInformation) map
          .get(DefaultsInformation.kmipTag)
          .getFirst());
    }
    if (map.containsKey(ProtectionStorageMasks.kmipTag)) {
      builder.protectionStorageMasks((ProtectionStorageMasks) map
          .get(ProtectionStorageMasks.kmipTag)
          .getFirst());
    }
    return builder.build();
  }

  private void validate() {
    if (!isSupported()) {
      throw new IllegalArgumentException(
          String.format("Unsupported object type for %s: %s", KmipContext.getSpec(), getKmipTag()));
    }
  }

  @Override
  public KmipTag getKmipTag() {
    return kmipTag;
  }

  @Override
  public EncodingType getEncodingType() {
    return encodingType;
  }

  @Override
  public boolean isSupported() {
    KmipSpec spec = KmipContext.getSpec();
    return supportedVersions.contains(spec) && Stream
        .of(getValue())
        .allMatch(KmipDataType::isSupported);
  }

  @Override
  public KmipDataType[] getValue() {
    return Stream
        .of(
            operations,
            objectTypes,
            vendorIdentification,
            serverInformation,
            applicationNamespaces,
            extensionInformations,
            attestationTypes,
            rngParameters,
            profileInformations,
            validationInformations,
            capabilityInformation,
            clientRegistrationMethods,
            defaultsInformation,
            protectionStorageMasks)
        .filter(Objects::nonNull)
        .flatMap(val -> val instanceof List ? ((List<?>) val).stream() : Stream.of(val))
        .map(KmipDataType.class::cast)
        .toArray(KmipDataType[]::new);
  }

  @Override
  public Operation getCorrespondingOperation() {
    return operation.inst();
  }
}
