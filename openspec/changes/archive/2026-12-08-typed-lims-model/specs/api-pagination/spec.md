# Spec Delta

## MODIFIED Requirements

### Requirement: PagedModel response envelope
A paged response SHALL be a Spring `PagedModel`: a `content` array of records and a `page`
object with `size`, `number`, `totalElements` and `totalPages`. Each record in `content` SHALL
have exactly the fields that the resource exposes, keyed by their physical column names. The
response SHALL NOT include `hasNext` or `hasPrevious`.

#### Scenario: Envelope shape
- **WHEN** a client requests `page=0&size=5` over 12 records
- **THEN** `content` has 5 records and `page` is `{size: 5, number: 0, totalElements: 12, totalPages: 3}`

#### Scenario: Only exposed fields
- **WHEN** the queried table has a column that the resource does not expose
- **THEN** no record in `content` contains that column

### Requirement: Sorting by whitelisted column names
A list endpoint SHALL accept repeatable `sort=<column>` or `sort=<column>,asc|desc` parameters
and apply them in the order given. A sort field SHALL be the column name of a field the resource
exposes, matched exactly and case-sensitively; these are the same names as the keys in
`content`. Any other field, including a column of the table that the resource does not expose,
SHALL be rejected with HTTP 400, whose detail names the field, before any SQL is built.

#### Scenario: Descending sort
- **WHEN** a client requests `sort=library_id,desc`
- **THEN** records are ordered by `library_id` from highest to lowest

#### Scenario: Multiple sorts
- **WHEN** a client requests `sort=sequencing_run_id,asc&sort=library_id,desc`
- **THEN** records are ordered by `sequencing_run_id` ascending, then `library_id` descending

#### Scenario: Unknown field
- **WHEN** a client requests `sort=no_such_column`
- **THEN** the response is 400 with detail `Unknown sort field: no_such_column`, and no query is run

#### Scenario: Column not exposed
- **WHEN** the queried table has a column `hidden_column` that the resource does not expose, and a client requests `sort=hidden_column`
- **THEN** the response is 400 with detail `Unknown sort field: hidden_column`, and no query is run

### Requirement: Deterministic ordering
Every paged query SHALL end its ordering with the resource's first exposed field ascending,
unless that field is already part of the requested sort. With no `sort` parameter the result
SHALL be ordered by the first exposed field ascending.

#### Scenario: Tiebreaker appended
- **WHEN** a client sorts by a field that is not the first exposed field
- **THEN** the first exposed field ascending is added as the last ordering term

#### Scenario: Tiebreaker not duplicated
- **WHEN** a client sorts by the first exposed field descending
- **THEN** the ordering has the first exposed field once, descending
