# Tasks

## 1. Spike

- [x] 1.1 Confirm the Boot 4 Jackson naming-strategy property name (or that a `JsonMapperBuilderCustomizer` is needed), and confirm that a springdoc `ModelResolver` bean on a `SNAKE_CASE` Jackson 2 mapper renames `PagedModel`'s page metadata in `/v3/api-docs`. Record the outcome in design.md. If the resolver does not apply, stop and switch the change to the fallback in design.md, Decision 2, before continuing

## 2. Decision record

- [x] 2.1 Add `docs/decisions/0013-snake-case-response-convention.md` from the template (Status: Accepted). Cover the snake_case convention for keys and API-owned values, warehouse values unchanged, and the global strategy registered in both mappers (and why both). List as rejected: camelCase, a client-selectable case, JSON-only configuration, mix-ins, and the own envelope record. Add row 0013 to the index in `docs/decisions/README.md`. Verify the file follows the template and the link resolves

## 3. Global snake_case

- [x] 3.1 Add a descriptively named configuration class in `orcanexus-rest` with a `JsonMapperBuilderCustomizer` that sets `SNAKE_CASE` on the application's Jackson 3 mapper (design.md, Decision 2). Verify with `mvn -DskipTests compile`
- [x] 3.2 Add the springdoc `ModelResolver` bean, built on a `SNAKE_CASE` copy of swagger-core's Jackson 2 mapper, to the same class. Verify with `mvn -DskipTests compile`
- [x] 3.3 Update `LimsControllerPagingTest` to assert `$.page.total_elements` and `$.page.total_pages`, and that the camelCase keys are absent. Make sure the test context applies the same naming configuration as the application. Verify with `mvn -pl orcanexus-rest test`
- [x] 3.4 Extend `LimsOpenApiSchemaTest` so the page object schema lists `size`, `number`, `total_elements` and `total_pages` and no camelCase variant. Verify with `mvn -pl orcanexus-rest test`
- [x] 3.5 Update `docs/api/README.md`: change the envelope example to snake_case, and state the convention (keys and API-owned values are snake_case, warehouse values unchanged, RFC 9457 member names as defined), linking ADR 0013. Verify that no `totalElements` or `totalPages` remains in `docs/api/`

## 4. Convention guard

- [x] 4.1 Add a test in `orcanexus-rest` that walks every `/api/v1` response schema in the generated OpenAPI document, recursing into referenced schemas, and fails on any non-snake_case property key. Verify that it passes, and that it fails when the resolver bean is temporarily removed (revert afterwards)

## 5. Verification

- [x] 5.1 Run `mvn spotless:apply`, `mvn verify` and `make check`, and verify all pass
- [x] 5.2 Start the app with the `mockdb` profile on a free `SERVER_PORT` and call `/api/v1/lims?page=0&size=5`. Verify that `page` has `total_elements` and `total_pages` and that `/v3/api-docs` shows the same keys. Also verify that `/api/v1/system/info` and `/actuator/health` are unchanged

## Workflow follow-up

- Open the implementation as a draft PR for maintainer review, because it breaks the API contract.
- Archive the change after merge. At archive time, check that `docs/api/` and `docs/decisions/` already reflect it.
