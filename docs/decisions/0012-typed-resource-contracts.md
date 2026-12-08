# 12. Typed resource contracts mapped from the generated model

- Status: Accepted
- Date: 2026-12-08

## Context

The LIMS slice passed each table row through as an untyped map, from the repository to the
JSON response. No layer knew the column names or types, so the warehouse schema was the API
contract: when `load_datetime` changed type in the warehouse, its JSON form changed with no code
change, and OpenAPI described the record as an open object. A new or renamed column would have
reached clients the same way. Sorting accepted any column of the queried table
([ADR 0009](0009-sort-fields-are-whitelisted-column-names.md)).

The LIMS slice is the template for further resources, and the maintainers want to decide which
columns the API exposes.

## Decision

Each resource exposes an explicit, typed contract:

- The repository selects the exposed columns by name and maps them with jOOQ
  `Records.mapping` into a plain domain record. The compiler checks the mapping's arity and every
  type position against the generated model, so a dropped or retyped exposed column fails the
  build after regeneration. The select list is the exposure list.
- The REST layer returns a response record whose components carry their physical column names
  with `@JsonProperty`, read by both the serialiser and the OpenAPI generator.
- A table column not in the select list is neither returned nor sortable. Sort fields stay
  physical column names, matched exactly, with the first exposed field as the tiebreaker.
- Tests guard the positional mappings against swapped same-type columns, in each layer.

This supersedes ADR 0009, whose sort rule applied to every column of the table.

Rejected: keeping the pass-through map (the schema stays the contract); a Lombok `@Builder` for
named construction (a new annotation processor in the domain for a gap the swap tests close);
jOOQ's reflective `record.into(Class)` (no compile-time link); `@JsonNaming` for key names
(Jackson 3's annotation is not read by springdoc's Jackson 2 model resolver, so OpenAPI showed
other names than the JSON).

## Consequences

- Warehouse changes to exposed columns surface as compile errors after regeneration, which the
  [regeneration procedure](../dev/jooq.md#regenerating-the-model) already routes to a change.
- New warehouse columns stay hidden until a change adds them.
- OpenAPI documents every field and type.
- Each exposed column is listed in three places (select, domain record, response record).
- jOOQ's typed select and `Records.mapping` stop at 22 columns; wider resources map field by
  field.
