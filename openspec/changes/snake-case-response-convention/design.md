# Design

## Context

See proposal.md for why. Current state:

- `LimsResponse` names every key with `@JsonProperty` (snake_case column names, ADR 0012).
- `SystemController.InfoResponse` has single-word keys, which are already compliant.
- `PagedModels.from` wraps the domain `PageResult` in a Spring `PagedModel`. Its `page` metadata
  is serialised from Spring Data's own type, which we cannot annotate.
- Errors are Spring `ProblemDetail`. Today they carry only the RFC 9457 standard members.
- **Two Jackson stacks.** The app serialises with Jackson 3 (`tools.jackson`, through Boot 4),
  while springdoc builds schemas through swagger-core, which uses its own Jackson 2 mapper
  (`com.fasterxml.jackson`). Both read `com.fasterxml.jackson.annotation.@JsonProperty`, but
  neither sees the other's mapper configuration. ADR 0012 hit this with `@JsonNaming`.

## Goals / Non-Goals

**Goals:**

- Every `/api/v1` response key is snake_case, and OpenAPI shows the same keys.
- snake_case is the default for future resources, not something each resource opts into.
- The convention is enforced by a test, so the two mappers cannot drift apart unnoticed.

**Non-Goals:**

- Changing request parameter names (`page`, `size`, `sort` are already compliant).
- Actuator endpoints and the OpenAPI document itself. These are framework output, not the
  resource contract.
- Removing `@JsonProperty` from response records. ADR 0012 keeps explicit names as the exposure
  contract, and they also pin names that an automatic transform could get wrong (see Risks).
- Offering a camelCase variant (see Decisions).
- GraphQL naming. A future GraphQL endpoint follows GraphQL's own camelCase idiom and gets its
  own decision.

## Decisions

### 1. snake_case for keys and API-owned values

snake_case keeps keys identical to warehouse column names and to `sort` values, and it suits the
main consumers (Python, R, SQL). It is also what clients already see for every resource field.

Alternatives:

- camelCase: needs a mapping layer and breaks the key = sort value symmetry, or forces sort
  input to be translated on a path that leads to SQL.
- A client-selectable case (an `Accept` media type or `?case=camel`): this doubles the contract
  surface, OpenAPI can describe only one variant, and sort names would still be snake_case.
  Clients can convert keys in one line.

### 2. Global naming strategy, registered in both mappers

A single, descriptively named configuration class in `orcanexus-rest` registers `SNAKE_CASE` on
both mappers:

- **JSON:** a Boot `JsonMapperBuilderCustomizer` sets the strategy on the application's Jackson 3
  mapper.
- **OpenAPI:** a swagger-core `ModelResolver` bean, built on a copy of swagger-core's Jackson 2
  mapper with the same strategy. springdoc registers `ModelConverter` beans automatically.

`PagedModel`, `PagedModels.from` and the controllers are unchanged. Explicit `@JsonProperty`
names are not renamed by a naming strategy, so `LimsResponse` keeps its exact keys.

**Spike outcome (task 1.1):** Boot 4 has `spring.jackson.property-naming-strategy`, and with it
the envelope serialises as `total_elements` and `total_pages`. With the `ModelResolver` bean,
`PageMetadata` in `/v3/api-docs` lists `size`, `number`, `total_elements` and `total_pages`.
Without the bean it lists `totalElements` and `totalPages`, so the bean is required. Query
parameter names (`page`, `size`, `sort`) are unaffected. Actuator serialises with an isolated
mapper by default (`management.endpoints.jackson.isolated-json-mapper=true`), so the strategy does
not reach it.

**Why a customizer rather than the Boot property:** the property would sit in
`orcanexus-application`'s `application.yaml`, while the resolver must sit in `orcanexus-rest`.
The rest tests cannot load that file, so they would restate the property, and the guard test would
check a test-only copy. Keeping both registrations in one class lets tests import the real
configuration and keeps the two mappers in step. This departs from ADR 0007's preference for a
Boot property, deliberately, because the drift risk between the two mappers outweighs it.

Alternatives:

- Boot property plus the resolver bean: see above. The two settings would live in different
  modules, and only a runtime check would catch a dropped YAML line.

- Own envelope record (`PageResponse` with `@JsonProperty` page keys): explicit, but it replaces
  `PagedModel`, supersedes ADR 0006, and leaves snake_case as a per-resource opt-in. It is the
  **fallback** if the spike shows that springdoc does not apply the resolver to `PagedModel`'s
  page metadata.
- JSON-side configuration only: OpenAPI would document `totalElements` while the JSON returns
  `total_elements`.
- Jackson mix-ins on Spring Data's page metadata: they fix only that one type and need the same
  two registrations.

### 3. ADR 0013 records the convention

ADR 0013 records the snake_case convention, the two-mapper registration and the rejected options.
ADR 0006 stays accepted: `PagedModel` remains the envelope, and only its key casing changes. If
the fallback is taken, ADR 0013 supersedes ADR 0006 instead.

### 4. Convention guarded by tests

- A test in `orcanexus-rest` walks the OpenAPI response schemas of the `/api/v1` paths and fails
  on any property key that is not snake_case. RFC 9457 standard members are all single lowercase
  words, so they pass without an exception list.
- The paging test asserts the JSON envelope keys. Together these catch the two mappers drifting
  apart.

### Modules

Only `orcanexus-rest` changes: the naming configuration class and the tests. Web configuration
belongs to `orcanexus-rest` (docs/dev/spring.md), and `orcanexus-application` picks the class up
through component scanning. `domain`, `aurora` and `jooq` are untouched, and the dependency rules
in AGENTS.md still hold.

## Risks / Trade-offs

- [Breaking change for clients reading `totalElements` or `totalPages`] -> Called out in the
  proposal and in `docs/api/README.md`. The draft PR review gives known consumers a window to
  adapt. The API is at an early stage, so no dual-key transition period is planned.
- [The two mappers drift, for example after a springdoc upgrade] -> Covered by the OpenAPI guard
  test and the JSON envelope assertions (Decision 4).
- [Implicit naming: an unannotated component is renamed automatically, and Jackson's snake_case
  transform may not split at digits the way the column name does, e.g. `r1Count`] -> Resource
  records keep explicit `@JsonProperty` names (ADR 0012), so the transform only touches
  framework and non-resource types.
- [The global strategy reaches actuator output] -> Boot gives actuator an isolated mapper by
  default (confirmed in the spike). Verified at runtime in the tasks.
