# api-naming Specification

## Purpose

Fixes one casing convention for REST responses, so that clients see consistent keys across
every endpoint, and separates the names the API owns from warehouse data, which passes through
unchanged.

## Requirements

### Requirement: Response keys are snake_case
Every JSON object key in an `/api/v1` response body SHALL be snake_case: lowercase letters,
digits and underscores, with words separated by a single underscore. This applies to resource
fields, envelopes and nested objects alike.

#### Scenario: Paged list response
- **WHEN** a client requests a paged list endpoint
- **THEN** every key in the response, including those in `content` records and in `page`, is snake_case

#### Scenario: Non-paged response
- **WHEN** a client requests `/api/v1/system/info`
- **THEN** every key in the response is snake_case

### Requirement: Error responses keep RFC 9457 member names
An error response SHALL use the RFC 9457 standard member names (`type`, `title`, `status`,
`detail`, `instance`) as defined. Any extension member that the API adds SHALL be snake_case.

#### Scenario: Invalid paging input
- **WHEN** a client requests `size=0`
- **THEN** the 400 problem detail uses the standard member names, and any other key is snake_case

### Requirement: API-owned values are snake_case
A value whose set of allowed strings the API defines, such as a field name that the API accepts
or an enumeration the API introduces, SHALL be snake_case.

#### Scenario: Field names as parameter values
- **WHEN** a client passes a field name as a `sort` value
- **THEN** the name is the snake_case key that appears in the response, for example `library_id`

### Requirement: Warehouse data values are unchanged
A value read from the warehouse SHALL be returned as stored, with no change of case or
separators.

#### Scenario: Mixed-case data value
- **WHEN** a LIMS row for library `L2400001` has `phenotype` stored as `Tumor-Normal`
- **THEN** its record contains `"phenotype": "Tumor-Normal"`

### Requirement: OpenAPI keys match the JSON
The OpenAPI description SHALL name every response property with the same key that the response
body uses.

#### Scenario: Envelope documented in snake_case
- **WHEN** a client reads the OpenAPI schema of a paged list response
- **THEN** the page object lists `size`, `number`, `total_elements` and `total_pages`, and no camelCase variant
