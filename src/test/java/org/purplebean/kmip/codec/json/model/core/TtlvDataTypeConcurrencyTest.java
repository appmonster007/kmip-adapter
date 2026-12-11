package org.purplebean.kmip.codec.json.model.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.purplebean.kmip.api.KmipDataType;
import org.purplebean.kmip.codec.KmipCodecManager;
import org.purplebean.kmip.model.core.TtlvDataType;

/**
 * Regression coverage for issue #132: {@link TtlvDataType}'s JSON deserializer is a singleton
 * shared across every caller of the cached {@link KmipCodecManager#getJsonMapper()}, and
 * decoding a nested STRUCTURE recurses back into that same instance's {@code deserialize()}.
 * An earlier version tracked the current tag/encoding-type/value in instance-field
 * {@code Stack}s pushed and popped across that recursion; two threads decoding different
 * payloads concurrently could interleave pushes and pops on the same Stack and read back each
 * other's nested value. This test decodes two structurally different payloads concurrently and
 * asserts neither ever sees the other's nested encoding type or value.
 */
@DisplayName("TtlvDataType JSON thread-safety")
class TtlvDataTypeConcurrencyTest {

  private static final String INTEGER_CHILD_PAYLOAD =
      "{\"tag\":\"0x540140\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"0x540141\",\"type\":\"Integer\",\"value\":42}]}";
  private static final String TEXT_STRING_CHILD_PAYLOAD =
      "{\"tag\":\"0x540140\",\"type\":\"Structure\",\"value\":["
          + "{\"tag\":\"0x540142\",\"type\":\"TextString\",\"value\":\"concurrent-test\"}]}";

  @Test
  @DisplayName("concurrent recursive decodes never cross-contaminate nested values")
  void concurrentDecodesDoNotCrossContaminateNestedValues() throws InterruptedException {
    JsonMapper mapper = KmipCodecManager.getJsonMapper();
    int threadCount = 60;
    int iterationsPerThread = 50;

    ExecutorService pool = Executors.newFixedThreadPool(threadCount);
    CountDownLatch ready = new CountDownLatch(threadCount);
    CountDownLatch go = new CountDownLatch(1);
    AtomicInteger mismatches = new AtomicInteger();
    try {
      for (int t = 0; t < threadCount; t++) {
        boolean useIntegerChild = t % 2 == 0;
        String payload = useIntegerChild ? INTEGER_CHILD_PAYLOAD : TEXT_STRING_CHILD_PAYLOAD;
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
              TtlvDataType decoded = mapper.readValue(payload, TtlvDataType.class);
              KmipDataType[] children = (KmipDataType[]) decoded.getValue();
              boolean ok = children.length == 1;
              if (ok) {
                TtlvDataType child = (TtlvDataType) children[0];
                ok = useIntegerChild
                    ? Integer.valueOf(42).equals(child.getValue())
                    : "concurrent-test".equals(child.getValue());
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
        .as("no concurrent recursive decode should see another thread's nested value")
        .isZero();
  }
}
