# Spec Delta

## ADDED Requirements

### Requirement: Queries render against schema mart
In every profile the application SHALL render queries against schema `mart`, the schema name
of the generated model. It SHALL provide no configuration that rewrites that name, and
`DB_SCHEMA_INPUT` and `DB_SCHEMA_OUTPUT` SHALL have no effect.

#### Scenario: Remote database with schema mart
- **WHEN** the application starts with profile `tunnel` against a database whose data mart is schema `mart`
- **THEN** a data request is answered from schema `mart`

#### Scenario: Retired schema variables set
- **WHEN** `DB_SCHEMA_OUTPUT` is set to another schema name and the application starts
- **THEN** queries still render against schema `mart`

## MODIFIED Requirements

### Requirement: Mockdb uses the generated schema name
Under the `mockdb` profile the application SHALL use schema `mart` without any schema variable
being set.

#### Scenario: No schema variables
- **WHEN** the application runs with profile `mockdb` and no schema variables
- **THEN** queries render against schema `mart`
