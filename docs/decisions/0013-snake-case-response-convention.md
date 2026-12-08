# 13. snake_case for REST response keys and API-owned values

- Status: Accepted
- Date: 2026-12-08

## Context

Resource fields were already returned in snake_case, because they carry the physical column
names ([ADR 0012](0012-typed-resource-contracts.md)), and `sort` takes those same names. The
paging envelope, a Spring `PagedModel` ([ADR 0006](0006-offset-pagination-via-spring-data-web.md)),
used camelCase (`totalElements`, `totalPages`), so one response mixed two conventions and no rule
said which one a new resource should follow.

The main consumers are Python, R and SQL users. A frontend can convert keys at its fetch boundary,
or consume a future GraphQL endpoint, which would follow GraphQL's own camelCase idiom.

The application serialises JSON with Jackson 3, while springdoc builds the OpenAPI schemas through
swagger-core's Jackson 2 mapper. Neither sees the other's configuration.

## Decision

- Every JSON key in an `/api/v1` response is snake_case. Values whose allowed strings the API
  defines, such as sort field names or a future enumeration, are snake_case too.
- Values read from the warehouse are returned as stored, with no change of case.
- RFC 9457 problem details keep their standard member names; any extension member is snake_case.
- The rule is applied globally: one configuration class in `orcanexus-rest` sets Jackson's
  `SNAKE_CASE` naming strategy on both the application's Jackson 3 mapper and springdoc's Jackson 2
  model resolver, so the OpenAPI document shows the keys the JSON returns. It is a customizer
  rather than the `spring.jackson.property-naming-strategy` property, so that tests use the real
  configuration and the two registrations cannot drift apart
  ([ADR 0007](0007-prefer-framework-configuration.md) is set aside here on purpose).
- Response records keep explicit `@JsonProperty` names (ADR 0012). `PagedModel` remains the
  envelope, so ADR 0006 still holds.

Rejected:

- camelCase: needs a mapping layer and breaks the symmetry between response keys and sort values.
- A client-selectable case (media type or query parameter): it doubles the contract, OpenAPI can
  describe only one variant, and sort names would stay snake_case.
- JSON-only configuration: OpenAPI would keep documenting camelCase.
- Jackson mix-ins on Spring Data's page type: they fix a single type and need the same two
  registrations.
- An own envelope record with annotated keys: it replaces `PagedModel`, supersedes ADR 0006 and
  leaves snake_case as a per-resource opt-in.

## Consequences

- Breaking for existing clients: `page.totalElements` and `page.totalPages` become
  `page.total_elements` and `page.total_pages`.
- New response types are snake_case by default. Explicit names are still used for resource
  fields, which also guards against Jackson splitting digits differently from the column name.
- A test fails on any non-snake_case key in the OpenAPI response schemas, which catches a
  springdoc upgrade that stops honouring the resolver.
- Spring clients that deserialise into `PagedModel` need the same naming strategy.

Behaviour is described in [api/README.md](../api/README.md).
