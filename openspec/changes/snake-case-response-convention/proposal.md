# Proposal

## Why

Resource fields are returned in snake_case (physical column names, ADR 0012), but the paging
envelope uses Spring `PagedModel`'s camelCase keys (`totalElements`, `totalPages`). One response
therefore mixes two conventions. The maintainers have decided that snake_case is the REST API
convention, for keys and API-owned values, so that the rule is explicit and holds for every
future resource.

## What Changes

- Record snake_case as the REST response convention in a new ADR. The ADR also records the
  alternatives that were considered: camelCase, a client-selectable case option, and leaving
  casing to a future GraphQL endpoint.
- Apply snake_case globally through framework configuration, both in the JSON serialiser and in
  the model resolver that builds the OpenAPI document, so the two stay consistent.
- **BREAKING**: the paging envelope's `page` object returns `total_elements` and `total_pages`
  instead of `totalElements` and `totalPages`. `content`, `page`, `size` and `number` are
  unchanged. The envelope remains a Spring `PagedModel`.
- Values that the API itself defines (none exist today) are snake_case. Warehouse data values
  are returned unchanged.
- Resource field keys, sort parameters and `/api/v1/system/info` already follow the convention
  and do not change.

This changes the API contract, so a maintainer should review it as a draft PR before apply.

## Capabilities

### New Capabilities

- `api-naming`: casing convention for JSON keys and API-owned values in REST responses, and its
  boundary with warehouse data values.

### Modified Capabilities

- `api-pagination`: the `PagedModel` envelope's page keys change from camelCase to snake_case.

## Impact

- `orcanexus-rest`: Jackson naming configuration, a springdoc model resolver bean, and the
  paging and OpenAPI tests. Controllers and response records are unchanged.
- `orcanexus-application`: the naming strategy property in `application.yaml`, if that is where
  the Jackson setting lives (see design.md).
- Clients reading `page.totalElements` or `page.totalPages` must switch to `total_elements` and
  `total_pages`. Spring clients that deserialise into `PagedModel` need the same naming strategy.
- Docs: `docs/api/README.md` (envelope example and the convention), a new ADR 0013, and an
  update to the ADR index.
