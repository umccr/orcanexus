# Proposal

## Why

The LIMS slice passes each row through as an untyped map: `LimsRepository` wraps
`record.intoMap()` in the domain `LimsRecord`, and the controller returns it as
`Map<String, Object>`. No layer knows the column names or their types, so the `mart` schema is
the API contract. [jooq-mart-schema](../archive/2026-12-08-jooq-mart-schema/design.md) showed the
cost: a column type change reached the JSON with no code change, and the only option was to
document it. A new or renamed `mart` column would reach clients the same way, and OpenAPI shows
the record as an open object with no fields.

The maintainer wants to control which columns the API exposes, and the LIMS slice is the template
for the next resources ([adding a resource](../../../docs/dev/adding-a-resource.md)), so the
typed shape should be settled before it is copied.

## What Changes

- The LIMS record becomes a typed, explicit field set in the domain, mapped from the generated
  jOOQ model so that a dropped, renamed or retyped column fails compilation after regeneration
  instead of changing the response.
- The REST layer returns a typed LIMS response DTO instead of `Map<String, Object>`. OpenAPI
  documents each LIMS field and its type.
- A column added to `mart.lims` is no longer exposed automatically. Exposing it is a deliberate
  change.
- The `/lims` JSON stays the same for current columns: the same keys (physical snake_case
  column names), key order and value formats. Changing the key naming is out of scope and
  deferred to a separate decision.
- The LIMS slice becomes the typed template, and `docs/dev/adding-a-resource.md` describes it.
- No new build dependency (no Lombok or MapStruct).

## Capabilities

### New Capabilities

- `lims-records`: the LIMS list response contract. It covers the fixed set of exposed fields,
  their JSON names and value types, their documentation in OpenAPI, and the rule that columns
  added to the warehouse table are not exposed until added to the contract.

### Modified Capabilities

- `api-pagination`: the "PagedModel response envelope" requirement says record keys are the
  physical column names "with all column values kept". That changes to the resource's exposed
  fields. The sorting requirement changes its whitelist from the table's column names to the
  exposed fields, and the deterministic ordering requirement uses the first exposed field as
  the tiebreaker instead of the table's first column (see design.md, decision 6).

## Impact

- Maintainer review: this changes the API contract (response shape is fixed and documented, and
  new columns no longer appear), so a maintainer should review it as a draft PR before apply.
  Existing clients see no change in today's JSON.
- `orcanexus-domain`: `LimsRecord` (typed, possibly renamed), the port and the service signatures.
- `orcanexus-aurora`: `LimsRepository` selects explicit fields and maps them to the domain record.
- `orcanexus-rest`: a LIMS response DTO in `rest.response`, and `LimsController`.
- Tests in `orcanexus-aurora` and `orcanexus-rest`, including a test that pins the current JSON keys.
- `docs/dev/adding-a-resource.md`, `docs/api/README.md`, and an ADR for typed response
  contracts.
- No change to module dependency rules.
