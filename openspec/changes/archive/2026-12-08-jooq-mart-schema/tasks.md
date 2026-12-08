# Tasks

## 1. Regenerate the model from `mart`

- [x] 1.1 Set `inputSchema` to `mart` and remove `outputSchema` in the `generate-jooq` profile of `orcanexus-jooq/pom.xml`; verify `mvn -DskipTests compile` still reads the pom.
- [x] 1.2 Regenerate with the `regenerate-jooq` procedure (ask before reading `.env`, close the tunnel after); verify `git diff --stat orcanexus-jooq` shows the three new tables, and list the changed columns by name only, including any `lims` column whose type changed.
- [x] 1.3 Run `mvn -DskipTests compile` and record which modules fail; verify the failures are limited to the areas named in the design, or report any others before editing.

## 2. Remove the runtime schema mapping

- [x] 2.1 Delete `JooqSchemaMappingConfiguration`, the `schema-mappings` entry in `application.yaml`, and the `SchemaMapping` and `schemaMappings` members of `DatasourceProperties` (remove the class if nothing remains); verify `mvn -DskipTests compile` passes.
- [x] 2.2 Remove or reduce `DatasourcePropertiesBindingTest` to match; verify `mvn -pl orcanexus-aurora test` passes.
- [x] 2.3 Rewrite the schema name mapping section of `docs/dev/jooq.md` and the reference in `docs/dev/spring.md`; verify no remaining mention of `schema-mappings`, `DB_SCHEMA_INPUT` or `DB_SCHEMA_OUTPUT` with `grep` outside `openspec/changes/archive/`.

## 3. Update mockdb to the new model

- [x] 3.1 Make the seeders, `Boundaries`, `GenericValues`, `ArtifactColumns` and `SeedPlan` produce offset timestamps; verify `mvn -DskipTests compile` passes for `orcanexus-mockdb`.
- [x] 3.2 Update the mockdb tests that use `LocalDateTime` and cover the three new tables in the seed plan checks; verify `mvn -pl orcanexus-mockdb test` passes without weakening assertions.
- [x] 3.3 Run `nexus_docker_up` and verify the seed reaches every model relation, with `schema` DDL fitting the new `VARCHAR(n)` lengths and the warning for tables without a relationship spec printed once per table.

## 4. API effect and verification

- [x] 4.1 Compare the `lims` response under the `mockdb` profile before and after for any column that changed type; verify the difference is recorded in `docs/api/` by column name, with synthetic values only.
- [x] 4.2 Run `mvn spotless:apply`, `mvn verify` and `make check`; verify all pass.
- [x] 4.3 Run the application with profile `tunnel` against the remote database once and request a LIMS page; verify a `200` with data, which proves the remote `mart` schema is live. Ask before reading `.env`.
- [x] 4.4 Review the final diff for accidental changes and confirm the PR is opened as a draft for maintainer review (opened as ready for review at the maintainer's request, after a local review).

## Workflow follow-up

- Unset `DB_SCHEMA_INPUT` and `DB_SCHEMA_OUTPUT` in deployed environments and local `.env` files.
- Archive the change after review, promoting the API note to `docs/api/` and the structural outcome to `docs/architecture/`, and fix relative links in the archived `proposal.md` and `design.md`.
