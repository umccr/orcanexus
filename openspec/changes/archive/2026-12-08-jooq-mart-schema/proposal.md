# Proposal

## Why

Codegen reads the physical schema `mnt` and emits the model as `mart`. At runtime a jOOQ
`RenderMapping` (`schema-mappings`) rewrites `mart` back to the configured physical name. The
rename layer exists only because the generated and physical names differ. The warehouse now
publishes the data mart as schema `mart`, so codegen should read `mart` directly and the rename
layer can go.

[jooq-codegen-workflow](../2026-12-04-jooq-codegen-workflow/design.md) (decision 5) tried
this and deferred it: `mart` differs from the current source and breaks `orcanexus-mockdb`
compilation. This change finishes that work, and the removal of the mapping layer was that
change's stated later step.

## What Changes

- Codegen reads schema `mart` (`inputSchema`) and no longer sets `outputSchema`.
- The regenerated model gains the three new `mart` tables, as generated classes only. No REST
  endpoint is added for them.
- **BREAKING** (generated types, possibly the API): timestamp columns that generate
  `OffsetDateTime` instead of `LocalDateTime` are accepted as the new model. Code that uses the
  old type is updated, which today is `orcanexus-mockdb`. If a timestamp column is part of the
  LIMS response, its serialized form gains an offset.
- The runtime schema mapping layer is removed: `JooqSchemaMappingConfiguration`, the
  `schema-mappings` list and `SchemaMapping` in `DatasourceProperties`, the `schema-mappings`
  entry in `application.yaml`, and the `DB_SCHEMA_INPUT` and `DB_SCHEMA_OUTPUT` variables.
  Queries render against schema `mart` as generated.
- `orcanexus-mockdb` is updated to compile and seed against the regenerated model, including the
  three new tables and offset timestamps.
- `docs/dev/jooq.md` (schema name mapping section) and `docs/dev/spring.md` stop describing the
  mapping layer.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dev-profiles`: the `mockdb` requirement that mentions an identity schema mapping and
  `DB_SCHEMA_*` variables changes, and a requirement states that the application renders against
  schema `mart` in every profile with no schema mapping setting.

`mockdb` needs no delta. It already requires every model relation to be created and seeded, and
a relation with no relationship spec to be seeded with type-valid values and a warning.

## Impact

- Maintainer review: this may alter the API contract, so a maintainer should review it as a
  draft PR before apply. The LIMS repository passes column values through to the response
  without a mapping step, so a timestamp column that becomes `OffsetDateTime` can change its
  JSON format (an offset appears). The design says how this is checked and documented.
- `orcanexus-jooq`: `pom.xml` (`generate-jooq` schema configuration) and the regenerated model.
- `orcanexus-aurora`: `JooqSchemaMappingConfiguration`, `DatasourceProperties` and
  `DatasourcePropertiesBindingTest` are removed or reduced.
- `orcanexus-application`: `application.yaml`.
- `orcanexus-mockdb`: seeders, boundaries and tests that use `LocalDateTime`.
- Deployed environments that set `DB_SCHEMA_OUTPUT` must stop doing so, and their physical schema
  must be `mart`.
- `docs/dev/jooq.md`, `docs/dev/spring.md`.
- No change to module dependency rules.
