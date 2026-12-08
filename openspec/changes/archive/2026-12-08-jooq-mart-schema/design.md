# Design

## Context

Codegen runs from the `generate-jooq` profile in `orcanexus-jooq/pom.xml`. It reads `mnt` and
emits `mart` (`inputSchema` and `outputSchema`). At runtime `JooqSchemaMappingConfiguration`
applies `orcanexus.datasource.schema-mappings` (`DB_SCHEMA_INPUT` to `DB_SCHEMA_OUTPUT`, both
defaulting to `mart`) as a jOOQ `RenderMapping`. See [jOOQ conventions](../../../../docs/dev/jooq.md)
and the earlier [design](../2026-12-04-jooq-codegen-workflow/design.md), decision 5.
Motivation: see proposal.md.

Only `LimsRepository` in `orcanexus-aurora` reads the generated model outside `orcanexus-mockdb`.
It returns `record.intoMap()` wrapped in the domain `LimsRecord`, so column values reach the
REST layer, and Jackson, with their jOOQ Java types. There is no DTO mapping step to absorb a
type change.

Affected Maven modules: `orcanexus-jooq`, `orcanexus-aurora`, `orcanexus-application`
(configuration only) and `orcanexus-mockdb`. No dependency rule changes: `orcanexus-jooq` still
depends on nothing internal, and removing code from `orcanexus-aurora` adds no dependency.

## Goals / Non-Goals

**Goals:**
- Codegen reads the schema it emits, with no rename layer at build or run time.
- The model covers every table in `mart`, and mockdb seeds all of them.

**Non-Goals:**
- No REST endpoint, domain model or repository for the three new tables.
- No other change to the `lims` endpoint beyond what the new column types force.
- No change to the IAM authentication or the regeneration procedure.

## Decisions

1. **Read `mart` and drop `outputSchema`.** Set `inputSchema` to `mart` only. Alternative: keep
   reading `mnt`. Rejected: it keeps the rename layer alive for a name difference that no longer
   exists.

2. **Accept `OffsetDateTime`.** The model is regenerated as `mart` defines it, with no forced
   type. Alternative: a jOOQ forced type to keep `LocalDateTime`. Rejected: it hides the
   column's real semantics. This was chosen by the maintainer during exploration.

3. **Remove the mapping layer completely.** Delete `JooqSchemaMappingConfiguration`, the
   `schema-mappings` list and `SchemaMapping` in `DatasourceProperties`, the `application.yaml`
   entry and `DatasourcePropertiesBindingTest` cases that bind them. If `DatasourceProperties`
   has no other content afterwards, remove the class too. Update `docs/dev/jooq.md` (the schema
   name mapping section) and `docs/dev/spring.md`. Alternative: keep the layer, unused.
   Rejected: dead configuration invites misuse and `DB_SCHEMA_*` would still look meaningful.

4. **API effect of the type change is checked, then documented.** After regenerating, list the
   `lims` columns whose type changed. If `load_datetime` (the only date-time column known in
   `lims` today) is among them, the JSON value gains an offset. Verify the actual output against
   `mockdb` before and after, and record the change in `docs/api/`. The REST layer does not
   change. If the output form is unacceptable, serializing it uniformly is a follow-up decision,
   not part of this change.

5. **Mockdb follows the model; no spec delta.** The `mockdb` spec already requires every model
   relation to be created and seeded, and a relation with no relationship spec to be seeded with
   type-valid values and a warning. The three new tables fall under that. The work is code and
   tests: offset-aware timestamp values and boundaries, and the new tables in the seed plan. A
   repository test (`RelationshipSpecTest`) additionally requires every `mart` table to have a
   relationship-spec entry, so the three new tables get entries that map `library_id` (and, for
   the table that mirrors `lims`, the subject and sample columns) to the existing key pools.

6. **Deployed environments.** The remote database must expose its data mart as schema `mart`, and
   `DB_SCHEMA_OUTPUT` must be unset wherever it is set to another name. This is an operational
   precondition, listed in the migration plan.

## Risks / Trade-offs

- [The remote `mart` schema is not what the running service reads today] → Confirm with the
  warehouse owners before merging that `mart` is the live data mart, and run the application
  through the `tunnel` profile once to prove a data request works.
- [Offset timestamps change the `/lims` JSON] → Decision 4: compare before and after, document
  it, and flag the PR for maintainer review as a draft.
- [Three new tables enlarge the model and mockdb seed time] → Accepted. Check the `up` time at
  the default scale.
- [Regeneration shows more drift than the three tables and the type change] → Triage per
  [jooq.md](../../../../docs/dev/jooq.md#regenerating-the-model) and report it before editing code.
- [`VARCHAR(n)` replaces text in the SQL type metadata] → Generated metadata only. Mockdb DDL is
  derived from the model, so seeded values must fit the lengths.

## Migration Plan

1. Merge to `main` only after the remote `mart` schema is confirmed live.
2. Unset `DB_SCHEMA_INPUT` and `DB_SCHEMA_OUTPUT` in every deployed environment and local `.env`
   (they are ignored afterwards, so this can follow the merge).
3. Rollback is a revert of the pom, the regenerated model, the removed classes and the mockdb
   changes.

## Open Questions

- Which `lims` columns change type is known only after regeneration (tasks 1.2). It changes the
  size of the documentation work, not the approach.
