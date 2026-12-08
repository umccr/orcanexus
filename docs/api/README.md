# API conventions

Behaviour shared by all list endpoints. Endpoint paths and schemas are in Swagger UI
(`/swagger-ui/index.html`), not here.

This page is the guide for API consumers. The normative behaviour is the
[api-pagination spec](../../openspec/specs/api-pagination/spec.md), changed only through an
OpenSpec change; keep this page in step when a change is archived.

## Naming

* Every key in a response body is snake_case, including the paging envelope.
* Values that the API defines, such as `sort` field names, are snake_case.
* Values from the warehouse are returned as stored; their case is not changed.
* Error responses keep the RFC 9457 member names (`type`, `title`, `status`, `detail`,
  `instance`).

The normative behaviour is the [api-naming spec](../../openspec/specs/api-naming/spec.md). See
[ADR 0013](../decisions/0013-snake-case-response-convention.md).

## Pagination and sorting

List endpoints are paged (offset based) and sortable:

| Parameter | Meaning                                                              |
|-----------|----------------------------------------------------------------------|
| `page`    | Zero-based page number. Default `0`.                                 |
| `size`    | Page size, at least `1` and at most the configured maximum.          |
| `sort`    | `column` or `column,asc` / `column,desc`. Repeat for multiple sorts. |

```bash
curl -s 'http://localhost:8080/api/v1/lims?page=1&size=5&sort=library_id,desc' | jq
```

The response is a Spring `PagedModel`:

```json
{
  "content": [ { "<column>": "<value>" } ],
  "page": { "size": 5, "number": 1, "total_elements": 1234, "total_pages": 247 }
}
```

* Each record in `content` has a fixed set of fields, keyed by their physical column names and
  listed with their types in Swagger UI. Every field is present in every record, as `null` when
  the column has no value. A column added to the warehouse is not returned until the API adds
  it to the resource.
* `sort` fields are the same column names that appear as keys in `content`. They are matched
  exactly (case-sensitive); any other field, including a warehouse column the API does not
  return, is rejected. A trailing token other than `asc` or `desc` is treated as another field
  name and is rejected the same way.
* Ordering always ends with a stable tiebreaker (the first field of the record), so paging is
  deterministic.
* Defaults and the maximum size are configured through the Spring property namespace
  `spring.data.web.pageable.default-page-size` and `spring.data.web.pageable.max-page-size`
  (environment overrides `PAGE_DEFAULT_SIZE` and `PAGE_MAX_SIZE`).

See [ADR 0006](../decisions/0006-offset-pagination-via-spring-data-web.md) and
[ADR 0012](../decisions/0012-typed-resource-contracts.md).

## Errors

Invalid input returns HTTP 400 as an RFC 9457 problem detail, for example
`{"status": 400, "detail": "size must not exceed 1000", ...}`.

| Condition                                        | Result                           |
|--------------------------------------------------|----------------------------------|
| `page` negative                                  | 400, `page must not be negative` |
| `size` below 1                                   | 400, `size must be at least 1`   |
| `size` above the configured maximum              | 400, `size must not exceed <max>`|
| Non-integer `page` or `size`                     | 400                              |
| Unknown `sort` field                             | 400, message names the field     |

See [ADR 0008](../decisions/0008-rfc-9457-problem-details-for-errors.md).

## Timestamps

Columns that hold a point in time (for example `load_datetime` in the LIMS records) are returned
as ISO-8601 with a UTC offset, for example `2022-01-01T11:00:00+11:00`. Before the model moved to
schema `mart` they were returned without an offset (`2022-01-01T11:00:00`). The offset is that of
the server's default time zone, so the same instant can appear with a different offset on a
differently configured host. Parse the offset rather than assuming one. Plain date columns such as
`sequencing_run_date` are unchanged (`2022-01-01`).
