# Tasks

## 1. Baseline

- [x] 1.1 Under the `mockdb` profile (`nexus_docker_up`, app on a free `SERVER_PORT`), request a LIMS page and record, in the session scratchpad only, the item keys in order, how an empty column appears, and the format of `sequencing_run_date` and `load_datetime`; verify the record exists before any code changes and contains no values beyond the synthetic data.

## 2. Typed records

- [x] 2.1 Add `LimsRow` in `domain.model`: a plain record with one component per `lims` column, in column order, using the generated Java types; verify `mvn -DskipTests compile` passes and `orcanexus-domain` gains no dependency.
- [x] 2.2 Add `LimsResponse` in `rest.response`: a record with the same components, `@JsonProperty` with the column name on each component (design decision 3; `@JsonNaming` was replaced during 4.1), and a static `from(LimsRow)`; verify `mvn -DskipTests compile` passes.
- [x] 2.3 Add a `LimsResponse` serialisation test that pins the 19 keys and their order (against the baseline from 1.1), `null` for an empty column, `YYYY-MM-DD` for the date and an offset date-time for `load_datetime`, and that the paging envelope still uses `totalElements`; verify `mvn -pl orcanexus-rest test` passes, adding `@JsonPropertyOrder` only if order differs.
- [x] 2.4 Add the swap test for `LimsResponse.from` in `orcanexus-rest` (each value equals the snake-case name of its component); verify it passes, and fails when two `String` arguments are swapped locally.

## 3. Switch the LIMS slice

- [x] 3.1 Change `LimsQueryPort`, `FindLimsRecordsUseCase` and `FindLimsRecordsService` to `PageResult<LimsRow>`, rewrite `LimsRepository` to select the exposed `LIMS` fields explicitly and fetch with `Records.mapping(LimsRow::new)` through a package-visible static mapper, return `PagedModel<LimsResponse>` from `LimsController`, and delete the domain `LimsRecord`; verify `mvn -DskipTests compile` passes and no `intoMap` or `Map<String, Object>` remains in the LIMS slice.
- [x] 3.2 Make `orderBy` whitelist the selected fields instead of `table.fields()`, with the first selected field as tiebreaker; extend `LimsRepositoryOrderByTest` with a table column that is not exposed being rejected with `InvalidSortFieldException`; verify `mvn -pl orcanexus-aurora test` passes.
- [x] 3.3 Add the swap test for the repository mapper in `orcanexus-aurora` (a jOOQ record whose values are their column names, mapped to `LimsRow`); verify it passes, and fails when two `String` fields are swapped locally in the select.
- [x] 3.4 Update the existing LIMS controller tests to the typed use case; verify `mvn -pl orcanexus-rest test` passes with paging and sort assertions unchanged.

## 4. OpenAPI

- [x] 4.1 Add a test that reads the OpenAPI description and checks the LIMS item schema lists the 19 fields, `sequencing_run_date` with format `date`, `load_datetime` with format `date-time`, and no `additionalProperties` schema; verify `mvn -pl orcanexus-rest test` passes.

## 5. Docs and decision

- [x] 5.1 Add ADR 0012 for typed, explicit resource contracts mapped from the generated model (pass-through and Lombok as rejected options), following `docs/decisions/README.md`, and add it to the index; verify the index links resolve.
- [x] 5.2 Update `docs/dev/adding-a-resource.md` to the typed template (domain record, explicit select with `Records.mapping`, `<Resource>Response` in `rest.response`, both swap tests, the 22-column fallback, `@JsonProperty` column names per DTO component); verify it names no endpoint paths or schemas.
- [x] 5.3 Update `docs/api/README.md`: records hold the resource's exposed fields, new warehouse columns are not exposed automatically, and sort fields are exposed fields only; verify no endpoint field list is copied into markdown.

## 6. Verification

- [x] 6.1 Repeat 1.1 under `mockdb`; verify keys, order, empty-column form and value formats match the baseline, `sort` on every exposed field returns `200`, and `sort=no_such_column` returns `400`.
- [x] 6.2 Run `mvn spotless:apply`, `mvn verify` and `make check`; verify all pass.
- [x] 6.3 Review the final diff for accidental changes and open the PR as a draft for maintainer review.

## Workflow follow-up

- Archive the change after review, promoting the API behaviour to `docs/api/`, the typed slice to `docs/architecture/` (request flow), and fix relative links in the archived `proposal.md` and `design.md`.
