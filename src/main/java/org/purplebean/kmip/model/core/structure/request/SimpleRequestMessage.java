package org.purplebean.kmip.model.core.structure.request;

import static org.purplebean.kmip.api.KmipTag.Standard.BATCH_ITEM;
import static org.purplebean.kmip.api.KmipTag.Standard.REQUEST_HEADER;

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
 * KMIP SimpleRequestMessage structure.
 */
@Data
@Builder(toBuilder = true)
public class SimpleRequestMessage implements RequestMessageStructure {

  private static final Set<KmipSpec> supportedVersions = Set.of(KmipSpec.UnknownVersion);

  static {
    KmipDataType.register(KmipSpec.UnknownVersion, kmipTag.getValue(), encodingType,
        SimpleRequestMessage.class);
    RequestMessageStructure.register(KmipSpec.UnknownVersion, SimpleRequestMessage.class,
        SimpleRequestMessage::of);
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
  private SimpleRequestMessage(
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
   * Returns the {@link SimpleRequestMessage} instance wrapping the given value.
   */
  public static SimpleRequestMessage of(KmipDataType... values) {
    return of(List.of(values), List.of());
  }

  /**
   * Returns the {@link SimpleRequestMessage} instance wrapping the given value.
   */
  public static SimpleRequestMessage of(List<KmipDataType> values,
      List<BatchItemDecodeError> errors) {
    var builder = SimpleRequestMessage.builder();
    builder.requestBatchItemErrors(errors);
    Map<KmipTag, List<KmipDataType>> map = values
        .stream()
        .collect(Collectors.groupingBy(KmipDataType::getKmipTag));
    if (map.containsKey(REQUEST_HEADER.inst())) {
      builder.requestHeader((SimpleRequestHeader) map
          .get(REQUEST_HEADER.inst())
          .get(0));
    }
    if (map.containsKey(BATCH_ITEM.inst())) {
      builder.requestBatchItems(
          map
              .get(BATCH_ITEM.inst())
              .stream()
              .map(e -> (SimpleRequestBatchItem) e)
              .collect(Collectors.toList())
      );
    }
    return builder.build();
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
  public KmipDataType[] getValue() {
    return Stream
        .of(requestHeader, requestBatchItems)
        .filter(Objects::nonNull)
        .flatMap(val -> val instanceof List ? ((List<?>) val).stream() : Stream.of(val))
        .map(KmipDataType.class::cast)
        .toArray(KmipDataType[]::new);
  }

  @Override
  public boolean isSupported() {
    return supportedVersions.contains(KmipContext.getSpec());
  }
}
