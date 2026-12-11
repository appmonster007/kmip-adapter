# Building request and response messages

A KMIP message is `RequestMessage` -> `RequestHeader` + one or more `BatchItem`s -> each carries an
`Operation` and a `RequestPayload`. The version-specific classes live in
`model/v1x2/structure/request` and `model/v2x1/structure/request` (KMIP 2.1; 3.0 has its own
`v3x0` header and batch item). Responses mirror them under `.../response`.

## Create request (KMIP 2.1)

```java
KmipInitializer.initialize();
KmipContext.setSpec(KmipSpec.V2_1);

CreateOpRequestPayload payload = CreateOpRequestPayload.builder()
    .objectType(ObjectType.Standard.SYMMETRIC_KEY.inst())
    .attributes(Attributes.builder().build())          // add KmipAttribute values here
    .build();

RequestBatchItem item = RequestBatchItem.builder()
    .operation(Operation.Standard.CREATE.inst())
    .requestPayloadStructure(payload)
    .build();

RequestHeader header = RequestHeader.builder()
    .protocolVersion(ProtocolVersion.of(2, 1))
    .batchCount(BatchCount.of(1))
    .build();

RequestMessage message = RequestMessage.builder()
    .requestHeader(header)
    .requestBatchItem(item)
    .build();

byte[] wire = KmipCodecManager.createTtlvMapper().writeValueAsBytes(message);
```

JSON output (shortened):

```json
{"tag":"RequestMessage","type":"Structure","value":[
  {"tag":"RequestHeader","type":"Structure","value":[
    {"tag":"ProtocolVersion", ...2.1...},
    {"tag":"BatchCount","type":"Integer","value":1}]},
  {"tag":"BatchItem","type":"Structure","value":[
    {"tag":"Operation","type":"Enumeration","value":"Create"},
    {"tag":"RequestPayload","type":"Structure","value":[
      {"tag":"ObjectType","type":"Enumeration","value":"SymmetricKey"},
      {"tag":"Attributes","type":"Structure","value":[]}]}]}]}
```

Executed by `DocumentationExamplesTest#createRequestMessageForKmip21`, which also reads the
message back in all three formats.

## Reading messages

Read into the **concrete** class for the negotiated version:

```java
RequestMessage back = ttlv.readValue(wire, RequestMessage.class);
```

## Quirks to know

- **Batch item decode errors.** `RequestMessage` keeps a `Map<Integer, String>` (batch item index
  to a human-readable failure message) describing batch items that failed to decode. It is never
  serialized to the wire and does not need to match the batch item list's size (it defaults to
  empty, so there is no placeholder to supply when building by hand). Being a `Map`, a duplicate
  index is structurally impossible — a second entry at the same index just overwrites the first,
  the same as any `Map`. The internal deserializers assign the index from a running loop counter,
  so it is always correct there; a caller hand-building a message has no such loop, so use
  `org.purplebean.kmip.api.BatchItemAccumulator` instead of computing the index by hand. It supports
  two calling patterns: `.add(item)`/`.add(cause)` derive the index from append order, for simple
  sequential building; `.set(index, item)`/`.set(index, cause)` take a caller-supplied index, for
  when each batch item is processed concurrently (e.g. dispatched to a thread pool) and results
  come back in whatever order the workers finish — the caller already knows which index a task
  belongs to from where it was dispatched, so it passes that index directly instead of letting
  completion order decide it. Both styles, and any mix, are safe to call concurrently on the same
  instance. `validate()` still rejects an out-of-range index regardless of how the map was built. The *previous* design kept a raw `List<Exception>` that had to be exactly as long as
  the batch item list (one placeholder per item) and broke `equals()` because `Exception` compares
  by identity; that design is gone, as is the `BatchItemDecodeError` record that briefly replaced
  it — a plain `Map<Integer, String>` carries the same information with no extra type to learn.
- **Do not read through the interface in TTLV.** `ttlv.readValue(bytes, RequestMessageStructure.class)`
  resolves the header with the generic `SimpleRequestHeaderTtlvDeserializer`, which does not know
  `BatchCount`, and fails with `No class registered for tag 4325389`. JSON and XML resolve
  correctly; use the concrete class everywhere.
- **`Simple*` classes** (`SimpleRequestMessage`, ...) are generic scaffolding registered for
  `UnknownVersion` only, with a header that carries just a `ProtocolVersion`. Use the versioned
  classes above for real messages.
- **Version limits.** `BatchCount` is tagged for 1.2 and 2.1 only (not 3.0); `v3x0` has its own
  header and batch item.

## Operation payloads

Payload classes are named `<Operation>Op{Request,Response}Payload` and register against
`(spec, Operation)` via `RequestPayloadStructure.register`. Find the one for your operation:

```bash
ls src/main/java/org/purplebean/kmip/model/v2x1/structure/request/payload
```

Operations added in 1.2 live in `model/v1x2/.../payload`, those added in 3.0 in `model/v3x0/...`.
Known gap: the Query response does not yet include capability, profile and validation information
(see the [roadmap](../roadmap.md)).
