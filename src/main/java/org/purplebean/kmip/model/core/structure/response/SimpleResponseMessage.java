package org.purplebean.kmip.model.core.structure.response;

import static org.purplebean.kmip.api.KmipTag.Standard.BATCH_ITEM;
import static org.purplebean.kmip.api.KmipTag.Standard.RESPONSE_HEADER;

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
import org.purplebean.kmip.api.response.ResponseBatchItemStructure;
import org.purplebean.kmip.api.response.ResponseHeaderStructure;
import org.purplebean.kmip.api.response.ResponseMessageStructure;

/**
 * KMIP SimpleResponseMessage structure.
 */
@Data
@Builder(toBuilder = true)
public class SimpleResponseMessage implements ResponseMessageStructure {

  private static final Set<KmipSpec> supportedVersions = Set.of(KmipSpec.UnknownVersion);

  static {
    KmipDataType.register(KmipSpec.UnknownVersion, kmipTag.getValue(), encodingType,
        SimpleResponseMessage.class);
    ResponseMessageStructure.register(KmipSpec.UnknownVersion, SimpleResponseMessage.class,
        SimpleResponseMessage::of);
  }

  @NonNull
  private final ResponseHeaderStructure responseHeader;
  @NonNull
  @Singular
  private final List<ResponseBatchItemStructure> responseBatchItems;
  @NonNull
  @Singular
  private final List<BatchItemDecodeError> responseBatchItemErrors;

  @Builder
  private SimpleResponseMessage(
      @NonNull ResponseHeaderStructure responseHeader,
      List<ResponseBatchItemStructure> responseBatchItems,
      List<BatchItemDecodeError> responseBatchItemErrors
  ) {
    this.responseHeader = responseHeader;
    this.responseBatchItems =
        (responseBatchItems == null) ? Collections.emptyList() : responseBatchItems;
    this.responseBatchItemErrors =
        (responseBatchItemErrors == null) ? Collections.emptyList() : responseBatchItemErrors;
    validate();
  }

  /**
   * Returns the {@link SimpleResponseMessage} instance wrapping the given value.
   */
  public static SimpleResponseMessage of(KmipDataType... values) {
    return of(List.of(values), List.of());
  }

  /**
   * Returns the {@link SimpleResponseMessage} instance wrapping the given value.
   */
  public static SimpleResponseMessage of(List<KmipDataType> values,
      List<BatchItemDecodeError> errors) {
    var builder = SimpleResponseMessage.builder();
    builder.responseBatchItemErrors(errors);
    Map<KmipTag, List<KmipDataType>> map = values
        .stream()
        .collect(Collectors.groupingBy(KmipDataType::getKmipTag));
    if (map.containsKey(RESPONSE_HEADER.inst())) {
      builder.responseHeader((SimpleResponseHeader) map
          .get(RESPONSE_HEADER.inst())
          .get(0));
    }
    if (map.containsKey(BATCH_ITEM.inst())) {
      builder.responseBatchItems(
          map
              .get(BATCH_ITEM.inst())
              .stream()
              .map(e -> (SimpleResponseBatchItem) e)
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
    for (BatchItemDecodeError error : responseBatchItemErrors) {
      if (error.batchItemIndex() >= responseBatchItems.size()) {
        throw new IllegalArgumentException(String.format(
            "responseBatchItemErrors contains batchItemIndex %d out of range for %d batch item(s)",
            error.batchItemIndex(), responseBatchItems.size()));
      }
    }
    long distinctIndices = responseBatchItemErrors.stream()
        .map(BatchItemDecodeError::batchItemIndex)
        .distinct()
        .count();
    if (distinctIndices != responseBatchItemErrors.size()) {
      throw new IllegalArgumentException(
          "responseBatchItemErrors contains a duplicate batchItemIndex");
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
        .of(responseHeader, responseBatchItems)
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
