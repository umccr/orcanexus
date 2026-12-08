# lims-records Specification

## Purpose

The LIMS list endpoint exposes an explicit, documented set of fields for each LIMS record. The
API, not the warehouse table, decides which columns clients see and in what form.

## Requirements

### Requirement: Fixed LIMS field set
Each record in the LIMS list `content` SHALL have exactly the fields of the LIMS contract. Keys
SHALL be the physical column names, in the table's column order, and every field SHALL be
present in every record, with JSON `null` when the column has no value.

#### Scenario: Keys unchanged from the pass-through response
- **WHEN** a client requests the LIMS list
- **THEN** each record has the same 19 keys, in the same order, as before this change

#### Scenario: Missing value
- **WHEN** a LIMS row for library `L2400001` has no value in `phenotype`
- **THEN** its record contains `"phenotype": null`

### Requirement: LIMS value formats
Text columns SHALL be returned as JSON strings. `sequencing_run_date` SHALL be returned as an
ISO-8601 date. `load_datetime` SHALL be returned as an ISO-8601 date-time with a UTC offset, as
described for timestamps in the shared API behaviour.

#### Scenario: Date and point in time
- **WHEN** a LIMS row has `sequencing_run_date` 2024-01-15 and a `load_datetime`
- **THEN** its record has `"sequencing_run_date": "2024-01-15"` and `load_datetime` in the form `2024-01-15T10:00:00+11:00`

### Requirement: New warehouse columns are not exposed
A column added to the warehouse LIMS table SHALL NOT appear in the response, and SHALL NOT be
accepted as a sort field, until it is added to the LIMS contract.

#### Scenario: Column added upstream
- **WHEN** the warehouse LIMS table gains a column `new_column` and the model is regenerated
- **THEN** LIMS records do not contain `new_column`
- **AND** `sort=new_column` is rejected with HTTP 400 naming the field

### Requirement: Warehouse changes to exposed columns are caught before release
Removing, renaming or changing the type of a column that the LIMS contract exposes SHALL fail
the build after the model is regenerated, rather than change the response.

#### Scenario: Exposed column retyped upstream
- **WHEN** the warehouse changes the type of `sequencing_run_date` and the model is regenerated
- **THEN** the build fails until the contract is changed deliberately

### Requirement: LIMS fields documented in OpenAPI
The OpenAPI description SHALL define the LIMS record as a schema that lists every contract field
with its type and format, and SHALL NOT describe it as an open object.

#### Scenario: OpenAPI record schema
- **WHEN** a client reads the OpenAPI description of the LIMS list
- **THEN** the record schema lists the 19 fields, `sequencing_run_date` with format `date` and `load_datetime` with format `date-time`
- **AND** it is not described as a map of arbitrary keys (no `additionalProperties` schema)
