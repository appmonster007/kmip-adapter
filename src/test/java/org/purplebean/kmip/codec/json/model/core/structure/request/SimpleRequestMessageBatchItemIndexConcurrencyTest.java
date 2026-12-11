package org.purplebean.kmip.codec.json.model.core.structure.request;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.model.core.structure.request.SimpleRequestMessage;

/**
 * Regression coverage for the {@code nextBatchItemIndex} race flagged by independent review of
 * PR #130: the deserializer is a singleton shared across all callers of the cached
 * {@link KmipCodecManager#getJsonMapper()}, so concurrent {@code readValue} calls on two
 * different payloads must not let one call's batch-item index counter leak into another's.
 */
@DisplayName("SimpleRequestMessage batch-item index thread-safety")
class SimpleRequestMessageBatchItemIndexConcurrencyTest {

  private static final String HEADER =
      "{\"tag\":\"RequestHeader\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"ProtocolVersion\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"ProtocolVersionMajor\",\"type\":\"Integer\",\"value\":1},"
          + "{\"tag\":\"ProtocolVersionMinor\",\"type\":\"Integer\",\"value\":2}]}]}";
  private static final String GOOD_ITEM =
      "{\"tag\":\"BatchItem\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"RequestPayload\",\"type\":\"Structure\",\"value\":[]}]}";
  private static final String BAD_ITEM =
      "{\"tag\":\"BatchItem\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"BogusPayload\",\"type\":\"Structure\",\"value\":[]}]}";

  // Three batch items; the failing one is at a different position in each payload, so a leaked
  // or corrupted counter between concurrent calls would show up as the wrong index in errors().
  private static final String PAYLOAD_FAILS_AT_0 =
      message(BAD_ITEM, GOOD_ITEM, GOOD_ITEM);
  private static final String PAYLOAD_FAILS_AT_1 =
      message(GOOD_ITEM, BAD_ITEM, GOOD_ITEM);
  private static final String PAYLOAD_FAILS_AT_2 =
      message(GOOD_ITEM, GOOD_ITEM, BAD_ITEM);

  private static String message(String item0, String item1, String item2) {
    return "{\"tag\":\"RequestMessage\",\"type\":\"Structure\",\"value\":["
        + HEADER + "," + item0 + "," + item1 + "," + item2 + "]}";
  }

  @Test
  @DisplayName("concurrent decodes of different payloads never cross-contaminate indices")
  void concurrentDecodesDoNotCrossContaminateIndices() throws InterruptedException {
    JsonMapper mapper = KmipCodecManager.getJsonMapper();
    String[] payloads = {PAYLOAD_FAILS_AT_0, PAYLOAD_FAILS_AT_1, PAYLOAD_FAILS_AT_2};
    int threadCount = 60;
    int iterationsPerThread = 50;

    ExecutorService pool = Executors.newFixedThreadPool(threadCount);
    CountDownLatch ready = new CountDownLatch(threadCount);
    CountDownLatch go = new CountDownLatch(1);
    AtomicInteger mismatches = new AtomicInteger();
    try {
      for (int t = 0; t < threadCount; t++) {
        int expectedFailIndex = t % 3;
        String payload = payloads[expectedFailIndex];
        pool.submit(() -> {
          ready.countDown();
          try {
            go.await();
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
          }
          for (int i = 0; i < iterationsPerThread; i++) {
            try {
              SimpleRequestMessage decoded = mapper.readValue(payload, SimpleRequestMessage.class);
              Map<Integer, String> errors = decoded.getRequestBatchItemErrors();
              List<?> items = decoded.getRequestBatchItems();
              boolean ok = errors.size() == 1
                  && errors.containsKey(expectedFailIndex)
                  && items.size() == 3
                  && items.get(expectedFailIndex) == null;
              for (int idx = 0; idx < 3; idx++) {
                if (idx != expectedFailIndex && items.get(idx) == null) {
                  ok = false;
                }
              }
              if (!ok) {
                mismatches.incrementAndGet();
              }
            } catch (Exception e) {
              mismatches.incrementAndGet();
            }
          }
        });
      }
      ready.await();
      go.countDown();
    } finally {
      pool.shutdown();
      pool.awaitTermination(30, TimeUnit.SECONDS);
    }

    assertThat(mismatches.get())
        .as("no concurrent decode should see a cross-contaminated batch-item index")
        .isZero();
  }
}
