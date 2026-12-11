# Testing

JUnit 5 + AssertJ. `mvn test` runs the whole suite. `-Pwith-integration` clears surefire's
`excludedGroups`, so tests tagged `integration` (if any) are included.

## Layout (`src/test/java/org/purplebean/kmip/`)

| Path | Contents |
|---|---|
| `model/<v>/<kind>/<Name>Test` | Domain tests for one type |
| `codec/{json,xml,ttlv}/model/<v>/<kind>/<Name>{Json,Xml,Ttlv}Test` | Per-format round-trip tests |
| `test/suite/` | Reusable base suites (below) |
| `benchmark/` | JMH benchmarks, `subjects/` (one subject per type), `util/BenchmarkSubjects`, report generator |
| `spi/` | `SpiRegistrationAuditTest`: every concrete type and codec class is listed in its `META-INF/services` file and every entry resolves |
| `verification/` | `KmipV12/V21/V30VerificationTest` run the official KMIP test-case vectors |
| `documentation/` | `DocumentationExamplesTest` (executes doc samples), `AllFormatsSerializationTest` (writes `build/reports/kmip/serialization*.md`) |

## Suite hierarchy

- `AbstractKmipDataTypeTestSuite<T>`, `AbstractKmipEnumerationTestSuite<T>`,
  `AbstractKmipStructureTestSuite<T>`, `KmipAttributeTestSuite`: domain behavior.
- `KmipSerializationTestSuite<T, Mapper, Output>`: interface with default round-trip and error
  tests. `AbstractJsonSerializationTestSuite`, `AbstractXmlSerializationTestSuite`,
  `AbstractTtlvSerializationTestSuite` implement it.

A per-format test supplies `type()`, `createDefault()`, optional `createVariant()`, the mapper and
(de)serialize methods; the generator scaffolds all of that. Your job is real values in
`createDefault()`.

## SPI audit

`SpiRegistrationAuditTest` fails when a concrete `KmipDataType` or codec class is missing from its
SPI file, or when a line names a class that does not exist or does not implement the service. It
reports all gaps in one message. After a hand edit or merge, run
`mvn test -Dtest=SpiRegistrationAuditTest`.

## Commands

```bash
mvn test                                   # all unit tests
mvn test -Dtest=ProtocolVersionTest        # one class
mvn test -Dtest='*Ttlv*'                   # one format
mvn test -Dtest=KmipV21VerificationTest    # official test-case vectors
mvn clean test jacoco:report               # report: target/site/jacoco/index.html
mvn -Pcoverage-strict verify               # fails below 60% line / 50% branch
```

## Benchmarks

```bash
mvn -Pperf verify          # full JMH run
mvn -Pperf-fast verify     # short run
```

Profiles take JMH arguments through `-Dbench.args="-wi 3 -i 5 -f 1"`. The in-process
`JmhBenchmarkRunner` (`make perf-runner`) is configured with `-Dbench.include`, `bench.threads`,
`bench.wi`, `bench.mi`, `bench.forks`, `bench.result` (default `target/jmh-results.json`) and
`bench.report` (default `target/jmh-report.md`).

### Incremental benchmarking ("skip unchanged")

`JmhBenchmarkRunner` only (re-)benchmarks a subject when something that can affect its
serialization/deserialization behavior or performance has actually changed since it was last
measured. Everything else is reused from a persistent, git-committed cache instead of being
re-run on every `perf`/`perf-fast` invocation.

- **Cache file**: `.benchmark-cache/subjects.json`, pretty-printed and key-sorted so PR diffs stay
  small. One entry per subject:

  ```json
  "AlternativeNameType" : {
    "contentHash" : "652e4fac...",
    "lastMeasuredAt" : "2026-12-10T21:04:36.951639Z",
    "lastMeasuredCommit" : "e2624fa68fa25d4e0e431ec73ace49a1a0b2eeed",
    "results" : {
      "jsonSerialize" : { "score" : 10.11, "error" : "NaN", "unit" : "ops/us", "mode" : "thrpt" },
      ...
    }
  }
  ```

  A sibling file, `.benchmark-cache/shared-infra.hash`, holds a single hash for the shared codec
  machinery (see below).

- **Per-subject hash** (`org.purplebean.kmip.benchmark.cache.SubjectContentHasher`): SHA-256 over
  the source of the benchmark subject class itself, the KMIP model class, and whichever TTLV/
  JSON/XML serializer and deserializer classes are *actually resolved* for that model class at
  runtime (`CodecResolver`, mirroring the real `ServiceLoader` + `handledType()` wiring used by
  `KmipTtlvModule`/`KmipJsonModule`/`KmipXmlModule` — not a naming-convention guess). Changing any
  of those files changes the hash and triggers a rerun for that subject only.

- **Shared-infrastructure hash** (`SharedInfraHasher`): a separate hash over the common codec
  machinery every subject depends on (`TtlvMapper`, `KmipCodecManager`, the base
  serializer/deserializer classes, `KmipContext`, etc. — see the file list in
  `SharedInfraHasher.FILES`). When this hash changes, every subject is re-benchmarked regardless
  of its own hash, since a shared-logic change can silently affect every type.

- **Escape hatches** (`-Dbench.*`, same convention as the existing flags):
  - `-Dbench.force=true` — ignore the cache, benchmark everything (`make perf FORCE=1`,
    `task perf FORCE=1`, `FORCE=1 just perf`).
  - `-Dbench.dryrun=true` — print which subjects would run and why (`new`/`hash-changed`/
    `shared-infra-changed`/`unchanged`), without invoking JMH (`make perf-plan`, `task perf-plan`,
    `just perf-plan`).
  - `-Dbench.subject=Foo,Bar` (existing flag) — explicitly named subjects always run, bypassing
    the cache for those subjects.
  - A forced run also prunes cache entries for subjects no longer in the ServiceLoader registry.

The Markdown report (`target/jmh-report.md`) is always regenerated from the full merged cache, so
it keeps showing every subject's latest known numbers even when a given run only re-measured a
handful of them.

### Failure collection

`JmhBenchmarkRunner` runs with `shouldFailOnError(false)`, so one failing benchmark method
doesn't abort the rest of the run. Each subject's missing benchmark methods (`jsonSerialize`,
`jsonDeserialize`, `xmlSerialize`, `xmlDeserialize`, `ttlvSerialize`, `ttlvDeserialize`) are
collected into `target/benchmark-failures.txt`, written incrementally after every subject so a
killed job still leaves a partial list. An empty/absent file means no failures.

### CI forced refresh (`benchmark-refresh.yml`)

A shared-infra change invalidates every subject's cache entry at once, which can take hours to
re-measure in CI. `.github/workflows/benchmark-refresh.yml` is a manual (`workflow_dispatch`)
workflow for driving that refresh safely:

- **`force`** (boolean, default `false`) — runs `make perf FORCE=1`, re-benchmarking every
  subject regardless of its cached hash.
- **`subjects`** (string, default empty) — comma-separated subject names passed straight to
  `-Dbench.subject=...`, bypassing the cache/force logic entirely for exactly those subjects.
  Used to resume a forced refresh against only the subjects a previous hour-capped run didn't
  reach, since the shared-infra invalidation itself has no partial-resume concept.
- **`timeout_minutes`** (number, default `60`) — the job's `timeout-minutes` (coerced with
  `fromJSON`, since dispatch "number" inputs still arrive as strings). Because the runner saves
  `.benchmark-cache/` after every single subject, a job hitting this timeout loses nothing
  already measured — re-dispatch to pick up the rest.

Each run uploads three artifacts regardless of outcome (`if: always()`): `benchmark-cache`
(the refreshed `.benchmark-cache/`, which must be downloaded and committed back to persist
progress — `include-hidden-files: true` is required since dotfiles are excluded by default),
`jmh-results` (raw JMH output + Markdown report), and `benchmark-failures`
(`target/benchmark-failures.txt`, also summarized in the job's step summary).

## Conventions

- Tests are subject to checkstyle (Javadoc on classes/public methods, import order).
- State is global: clear `KmipContext` in `@AfterEach` and initialize types in `@BeforeAll` before
  setting a spec ([Versioning](versioning.md)).
- Do not assert counts of tests or percentages in docs; they go stale. Read the JaCoCo report.
