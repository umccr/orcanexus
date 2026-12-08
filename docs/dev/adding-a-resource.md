# Adding a resource

Follow the LIMS slice. Pagination parsing, validation and the response envelope are shared;
only the resource-specific parts are new. Module rules are in the
[architecture overview](../architecture/README.md).

## Steps

1. `orcanexus-domain`: add a use-case interface, a service, a query port and a model. The model
   is a plain record, `<Resource>Row`, with one component per exposed column in column order,
   using the generated Java types. The port takes `PageRequest` (which carries the requested
   `SortOrder`s) and returns `PageResult<<Resource>Row>`. Keep it plain Java.
2. `orcanexus-aurora`: add a jOOQ repository implementing the port. Select the exposed fields
   by name, not `selectFrom(table)`, and fetch with `Records.mapping(<Resource>Row::new)` through
   a package-visible static mapper; the compiler then checks the mapping against the generated
   model. The select list is the exposure contract. Apply `limit`/`offset` and a count query, and
   build the ordering from the requested sort orders over the selected fields only, with the
   first selected field ascending as the tiebreaker. Unknown fields must throw
   `InvalidSortFieldException`, which the REST layer already maps to HTTP 400.
3. `orcanexus-rest`: add a controller and a response record, `<Resource>Response`, in
   `rest.response`, with a static `from(<Resource>Row)`. Give every component
   `@JsonProperty("<column_name>")` (from `com.fasterxml.jackson.annotation`): springdoc reads
   Jackson 2 annotations, so `@JsonNaming` from Jackson 3 would leave OpenAPI with other names
   than the JSON. A paged method takes `@ParameterObject Pageable`, maps it with
   `PageRequestMapper`, and returns through `PagedModels.from(result, <Resource>Response::from)`.
   `@ParameterObject` is required for Swagger UI to show `page`, `size` and `sort` as separate
   parameters. Validation of `page` and `size` is applied automatically to any `Pageable`
   argument.
4. `orcanexus-application`: wire the new domain service as a bean in `DomainConfiguration`.
5. Tests: the compiler cannot tell two `String` columns apart, so add a swap test for each
   positional mapping. Give every source value its own column name and assert each component
   carries the value of its same-named column: `LimsRepositoryMappingTest` (aurora) and
   `LimsResponseMappingTest` (rest) are the templates. Also pin the response keys
   (`LimsResponseJsonTest`) and the OpenAPI schema (`LimsOpenApiSchemaTest`).

Why the contract is explicit: [ADR 0012](../decisions/0012-typed-resource-contracts.md).

## Notes

- Limits and defaults come from `spring.data.web.pageable.*`; do not add custom settings
  ([ADR 0007](../decisions/0007-prefer-framework-configuration.md)).
- Offset pagination was chosen on purpose
  ([ADR 0006](../decisions/0006-offset-pagination-via-spring-data-web.md)). Revisit keyset (cursor)
  pagination for a resource only if its row counts make deep pages or the count query slow.
- jOOQ's typed `select` and `Records.mapping` stop at 22 columns. For a wider resource, map each
  field with `record.get(TABLE.COLUMN)` in the repository and keep the swap test.
- Exposing a new warehouse column is a deliberate change: add it to the select, the row and the
  response record.
- Shared API behaviour is in [api/README.md](../api/README.md).
