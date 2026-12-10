package org.purplebean.kmip.model.v1x2.structure.request;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;
import lombok.Singular;
import org.purplebean.kmip.api.BatchItemDecodeError;
import org.purplebean.kmip.api.EncodingType;
import org.purplebean.kmip.api.KmipContext;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.api.KmipSpec;
import org.purplebean.kmip.api.KmipTag;
import org.purplebean.kmip.api.request.RequestBatchItemStructure;
import org.purplebean.kmip.api.request.RequestHeaderStructure;
import org.purplebean.kmip.api.request.RequestMessageStructure;

/**
 * KMIP RequestMessage request structure.
 */
@Data
@Builder(toBuilder = true)
public class RequestMessage implements RequestMessageStructure {
  public static final KmipTag kmipTag = KmipTag.Standard.REQUEST_MESSAGE.inst();
  private static final Set<KmipSpec> supportedVersions =
      Set.of(KmipSpec.UnknownVersion, KmipSpec.V1_2);

  static {
    for (KmipSpec spec : supportedVersions) {
      if (spec == KmipSpec.UnknownVersion || spec == KmipSpec.UnsupportedVersion) {
        continue;
      }
      KmipDataType.register(spec, kmipTag.getValue(), encodingType, RequestMessage.class);
      RequestMessageStructure.register(spec, RequestMessage.class, RequestMessage::of);
    }
  }

  @NonNull
  private final RequestHeaderStructure requestHeader;
  @NonNull
  @Singular
  private final List<RequestBatchItemStructure> requestBatchItems;
  @NonNull
  @Singular
  private final List<BatchItemDecodeError> requestBatchItemErrors;

  @Builder
  private RequestMessage(
      @NonNull RequestHeaderStructure requestHeader,
      List<RequestBatchItemStructure> requestBatchItems,
      List<BatchItemDecodeError> requestBatchItemErrors
  ) {
    this.requestHeader = requestHeader;
    this.requestBatchItems =
        (requestBatchItems == null) ? Collections.emptyList() : requestBatchItems;
    this.requestBatchItemErrors =
        (requestBatchItemErrors == null) ? Collections.emptyList() : requestBatchItemErrors;
    validate();
  }

  /**
   * Returns the {@link RequestMessage} instance wrapping the given value.
   */
  public static RequestMessage of(List<KmipDataType> values, List<BatchItemDecodeError> errors) {
    var builder = RequestMessage.builder();
    builder.requestBatchItemErrors(errors);
    Map<KmipTag, List<KmipDataType>> map = values
        .stream()
        .collect(Collectors.groupingBy(KmipDataType::getKmipTag));
    if (map.containsKey(RequestHeaderStructure.kmipTag)) {
      builder.requestHeader((RequestHeaderStructure) map
          .get(RequestHeaderStructure.kmipTag)
          .get(0));
    }
    if (map.containsKey(RequestBatchItemStructure.kmipTag)) {
      builder.requestBatchItems(map
          .get(RequestBatchItemStructure.kmipTag)
          .stream()
          .map(e -> (RequestBatchItemStructure) e)
          .collect(Collectors.toList()));
    }
    return builder.build();
  }

  /**
   * Returns the {@link RequestMessage} instance wrapping the given value.
   */
  public static RequestMessage of(
      @NonNull RequestHeaderStructure requestHeader,
      @NonNull List<RequestBatchItemStructure> requestBatchItems,
      @NonNull List<BatchItemDecodeError> requestBatchItemErrors
  ) {
    return RequestMessage
        .builder()
        .requestHeader(requestHeader)
        .requestBatchItems(requestBatchItems)
        .requestBatchItemErrors(requestBatchItemErrors)
        .build();
  }

  private void validate() {
    if (!isSupported()) {
      throw new IllegalArgumentException(
          String.format("Unsupported object type for %s: %s", KmipContext.getSpec(), getKmipTag()));
    }
    for (BatchItemDecodeError error : requestBatchItemErrors) {
      if (error.batchItemIndex() >= requestBatchItems.size()) {
        throw new IllegalArgumentException(String.format(
            "requestBatchItemErrors contains batchItemIndex %d out of range for %d batch item(s)",
            error.batchItemIndex(), requestBatchItems.size()));
      }
    }
    long distinctIndices = requestBatchItemErrors.stream()
        .map(BatchItemDecodeError::batchItemIndex)
        .distinct()
        .count();
    if (distinctIndices != requestBatchItemErrors.size()) {
      throw new IllegalArgumentException(
          "requestBatchItemErrors contains a duplicate batchItemIndex");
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
            requestHeader,
            requestBatchItems)
        .filter(Objects::nonNull)
        .flatMap(val -> val instanceof List ? ((List<?>) val).stream() : Stream.of(val))
        .filter(Objects::nonNull)
        .map(KmipDataType.class::cast)
        .toArray(KmipDataType[]::new);
  }
}
