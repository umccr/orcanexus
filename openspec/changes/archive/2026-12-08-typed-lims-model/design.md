# Design

## Context

See proposal.md (Why). The LIMS slice today:

```
LimsRepository   dsl.selectFrom(LIMS) ... fetch(r -> new LimsRecord(r.intoMap()))
LimsRecord       record LimsRecord(Map<String, Object> columns)      (domain)
LimsController   PagedModel<Map<String, Object>> via LimsRecord::columns
```

`mart.lims` has 19 columns in the generated model: 17 `String`, `sequencing_run_date`
(`LocalDate`) and `load_datetime` (`OffsetDateTime`). jOOQ is 3.21. The generated model already
has a `LimsRecord` (`jooq.tables.records`) and a table class `Lims`. The sort whitelist
(`LimsRepository.orderBy`) uses `table.fields()`.

Affected Maven modules: `orcanexus-domain`, `orcanexus-aurora`, `orcanexus-rest`. The module
dependency rules in [AGENTS.md](../../../../AGENTS.md) still hold: the domain record stays plain
Java, jOOQ types stay in `orcanexus-aurora`, and `orcanexus-rest` reads only the domain record.

## Goals / Non-Goals

**Goals:**
- A dropped, renamed or retyped exposed column fails compilation after regeneration.
- One explicit list per resource decides what is exposed.
- Today's `/lims` JSON is unchanged.
- No new build dependency.

**Non-Goals:**
- Changing JSON key naming (for example to camelCase). Deferred to a separate decision.
- Changing timestamp serialisation (the server time-zone offset in `docs/api/README.md`).
- Typed slices for other resources. This change sets the template only.

## Decisions

1. **Explicit select mapped with `Records.mapping`.** The repository selects the exposed
   `Lims.LIMS` fields by name and fetches with `Records.mapping(<DomainRecord>::new)`. jOOQ
   checks arity and each type position against the record constructor at compile time, so
   regeneration that drops or retypes a mapped column breaks the build, which
   [jooq.md](../../../../docs/dev/jooq.md#regenerating-the-model) already routes to an OpenSpec
   change. The select list is the exposure list. The mapper is extracted as a package-visible
   static so tests can apply it without a database.
   Alternatives: per-field `r.get(LIMS.X)`. Same safety, more code; kept as the fallback for
   wide tables (see Risks). `record.into(Class)` (jOOQ `DefaultRecordMapper`). Rejected: it
   matches by name via reflection at runtime, which loses the compile-time link. Lombok
   `@Builder`. Rejected: named construction, but a new annotation processor, a SpotBugs
   configuration and a change to the domain's "depends on nothing" rule, for a gap the test in
   decision 4 closes.

2. **Plain Java records in both layers.** The domain record has one component per exposed
   column, in column order, with the generated Java types. The REST DTO `LimsResponse` lives in
   `rest.response`, has the same components and a static `from(<DomainRecord>)`. Each argument
   names its source accessor, so a swap is visible in review. Alternative: serialise the domain
   record directly. Rejected: JSON naming annotations would enter the domain.

3. **JSON stays identical.** Each `LimsResponse` component carries `@JsonProperty` with its
   physical column name (`com.fasterxml.jackson.annotation`). Spring Boot 4 serialises with
   Jackson 3, but springdoc's model resolver (swagger-core) still reads Jackson 2. Both read the
   shared `jackson-annotations`, so the JSON and the OpenAPI schema use the same names.
   Alternatives: `@JsonNaming` with the snake-case strategy. Rejected during apply: the Jackson 3
   annotation is invisible to swagger-core, so OpenAPI documented camelCase names; adding the
   Jackson 2 one as well ties the DTO to two Jackson generations. The global
   `spring.jackson.property-naming-strategy`. Rejected: it would also rename the paging envelope
   (`totalElements` to `total_elements`). Value types are unchanged, so formats are unchanged.
   Key order follows component order; if Jackson's order differs, `@JsonPropertyOrder` pins it.
   A REST test pins the exact key set and order of a `/lims` item, so the move to a DTO is
   proven non-breaking.

4. **Generic swap test.** The compiler cannot tell 17 `String` columns apart. A test builds
   values in which every field's value is its own column name (dates and timestamps get
   distinct known values) and asserts, for each record component, that its value equals the
   snake-case form of its name. It runs once per layer, because `orcanexus-aurora` and
   `orcanexus-rest` cannot see each other: in `orcanexus-aurora` on the repository mapper
   (jOOQ record to `LimsRow`), and in `orcanexus-rest` on `LimsResponse.from` (`LimsRow` to
   DTO). Neither needs a database, and both work for every future resource.

5. **Domain record name: `LimsRow`.** It avoids clashing with the generated `LimsRecord`
   and `Lims` in the repository, where both are imported. The DTO is `LimsResponse`.
   Chosen by the maintainer. Alternatives: keep `LimsRecord` (fully qualified jOOQ names in the
   repository), `LimsEntry`.

6. **Sort whitelist is the exposed fields.** `orderBy` takes the selected field list instead of
   `table.fields()`. Sorting by a hidden column would leak information about it through the
   order. Today all 19 columns are exposed, so behaviour is unchanged. The tiebreaker stays the
   first exposed column, which is the table's first column today.

7. **Record the decision.** An ADR records that resources expose a typed, explicit contract
   mapped from the generated model, rather than passing table rows through.
   `docs/dev/adding-a-resource.md` describes the typed template, and `docs/api/README.md` states
   that new warehouse columns are not exposed automatically.

## Risks / Trade-offs

- [jOOQ typed `select` and `Records.mapping` stop at 22 columns] → LIMS has 19. A wider
  resource maps with per-field `r.get(...)` and keeps the swap test.
- [Same-type column swaps compile] → Decision 4.
- [Every exposed column is now listed in three places (select, domain record, DTO)] →
  Accepted; this is the explicit contract. Compilation and the swap test keep them in step.
- [Jackson output differs subtly from the map (null handling, order)] → The key-pinning test
  runs against the current behaviour before the switch and must pass unchanged after it.
- [A useful new `mart` column goes unnoticed] → Regeneration diffs are already reviewed
  ([jooq.md](../../../../docs/dev/jooq.md#regenerating-the-model)); exposing it is a new change.

## Migration Plan

No data or deployment step. The JSON does not change, so clients need nothing. Rollback is a
revert.
