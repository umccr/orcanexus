# Spec Delta

## MODIFIED Requirements

### Requirement: PagedModel response envelope
A paged response SHALL be a Spring `PagedModel`: a `content` array of records and a `page`
object with `size`, `number`, `total_elements` and `total_pages`. Each record in `content` SHALL
have exactly the fields that the resource exposes, keyed by their physical column names. The
response SHALL NOT include `hasNext`, `hasPrevious`, `totalElements` or `totalPages`.

#### Scenario: Envelope shape
- **WHEN** a client requests `page=0&size=5` over 12 records
- **THEN** `content` has 5 records and `page` is `{size: 5, number: 0, total_elements: 12, total_pages: 3}`

#### Scenario: Only exposed fields
- **WHEN** the queried table has a column that the resource does not expose
- **THEN** no record in `content` contains that column
