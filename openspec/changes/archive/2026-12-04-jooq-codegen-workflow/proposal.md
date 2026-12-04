# Proposal

## Why

Regenerating the jOOQ model from the remote dev database works, but the procedure is
scattered and has avoidable friction. The codegen step needs a separate short-lived IAM token
(`DB_PASS` from `nexus_pass`) even though the application already authenticates through the AWS
JDBC Wrapper. No single document gives the end-to-end steps.

This is dev tooling and documentation. No runtime behaviour or API contract changes, so there
are no spec deltas.

## What Changes

- Codegen connects through the AWS JDBC Wrapper with the IAM plugin, the same way the `tunnel`
  profile does, so `DB_PASS` is no longer needed for codegen.
- Codegen connection values come from the environment variables `nexus_cred` already exports,
  so `nexus_jooq` no longer passes `-D` flags.
- The codegen schema configuration is unchanged. Switching codegen to read `mart` was tried and
  deferred: the `mart` schema differs from the current source (new tables, timestamp columns
  that map to `OffsetDateTime` instead of `LocalDateTime`) and breaks the build. It needs its
  own change. The runtime schema mapping is also out of scope and unchanged.
- `docs/dev/jooq.md` gains the end-to-end regeneration procedure, including prerequisites,
  verifying the result and closing the tunnel.
- A thin agent skill, `regenerate-jooq`, points to that procedure and adds agent guardrails.
- `nexus_pass` stays, because `nexus_psql` uses it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. Dev tooling and docs only; `skip_specs: true` is set in `.openspec.yaml`.

## Impact

- `orcanexus-jooq/pom.xml`: `generate-jooq` profile (JDBC URL, driver, plugin dependencies,
  schema configuration). Shared dependency versions may move to the parent `pom.xml`.
- `dx.sh`: `nexus_jooq`.
- `docs/dev/jooq.md`, and `docs/dev/remote-tunnel.md` if cross-references change.
- `.agents/skills/regenerate-jooq/` with symlinks from `.claude/skills/` and `.kiro/skills/`.
- No change to module boundaries, the API contract or the generated model, unless regeneration
  reveals real schema drift, which would then be reviewed as a separate diff.
