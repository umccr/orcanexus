# Design

## Context

Codegen runs from the `generate-jooq` profile in `orcanexus-jooq/pom.xml` through the SSM
tunnel on `127.0.0.1`. It uses the plain PostgreSQL driver with `-Ddb.user` and
`-Ddb.password`, passed by `dx.sh` `nexus_jooq`. The password is a 15-minute IAM token from
`nexus_pass`. The application instead uses the AWS JDBC Wrapper with the IAM plugin and a
tunnel URL that signs for the cluster endpoint (`iamHost`) while connecting to `127.0.0.1`
(`application-tunnel.yaml`). See [jOOQ conventions](../../../../docs/dev/jooq.md) and
[remote tunnel](../../../../docs/dev/remote-tunnel.md). Motivation: see proposal.md.

Affected Maven modules: `orcanexus-jooq` (build config only) and, if versions are shared, the
parent `pom.xml`. No module dependency rule changes: `orcanexus-jooq` still depends on nothing
internal, and no Java code changes.

## Goals / Non-Goals

**Goals:**
- Codegen authenticates the same way the application does, with no `DB_PASS`.
- One documented, repeatable procedure for humans and agents.

**Non-Goals:**
- The runtime schema mapping (`schema-mappings`, `JooqSchemaMappingConfiguration`,
  `DatasourceProperties`) stays as is. It may be removed in a later change.
- No change to what is generated, and no change to mockdb. The switch to `mart` is deferred
  (see decision 5).
- `nexus_pass` and `nexus_psql` are unchanged.

## Decisions

1. **Wrapper with the IAM plugin for codegen.** Use the driver `software.amazon.jdbc.Driver`
   and a `jdbc:aws-wrapper:postgresql://127.0.0.1:...` URL with `wrapperPlugins=iam`,
   `iamHost`, `iamRegion`, `iamUsername` and `sslmode=require`, mirroring the `tunnel`
   profile. The signing host must be the cluster endpoint, not the tunnel address.
   Alternative: keep the plain driver and `DB_PASS`. Rejected: it keeps a second auth path and a
   token that expires mid-session.

2. **Plugin dependencies.** Add the wrapper, `sso` and `ssooidc` to the codegen plugin
   dependencies, alongside the PostgreSQL driver. `sso` and `ssooidc` are needed so SSO
   profiles resolve. Whether the RDS SDK arrives transitively with the wrapper is unverified
   and is checked during the spike (task 1).

3. **Shared versions in the parent pom.** `aws.jdbc.wrapper.version` and `aws.sdk.version`
   currently live in `orcanexus-aurora/pom.xml`. Move them to the parent `pom.xml` so both
   modules use one value. Alternative: duplicate them in `orcanexus-jooq`. Rejected: the two
   would drift.

4. **Connection values from the environment.** Read `${env.DB_HOST}`, `${env.DB_USER}`,
   `${env.DB_PORT}`, `${env.DB_NAME}` and `${env.AWS_REGION}` in the profile, so
   `nexus_jooq` becomes `mvn -pl orcanexus-jooq generate-sources -Pgenerate-jooq` after
   `nexus_cred`. This follows ADR 0007 (prefer framework configuration), since no custom
   property is added. Alternative: keep `-D` flags. Rejected: they duplicate what `nexus_cred`
   already exports.

5. **Schema name switch deferred.** The plan was to set `inputSchema` to `mart` and drop
   `outputSchema`. Trying it (task 1.3) showed the `mart` schema differs from the current
   source: three new tables, six timestamp columns that generate `OffsetDateTime` instead of
   `LocalDateTime`, and `VARCHAR(n)` instead of text in the SQL type metadata. The timestamp
   change breaks `orcanexus-mockdb` compilation and may change the API's timestamp format.
   Per decision 7, that needs its own OpenSpec change, so this change keeps the existing
   `mnt` to `mart` schema configuration and the generated model unchanged.

6. **Docs first, thin skill second.** The full procedure goes in `docs/dev/jooq.md`, the
   single source of truth per AGENTS.md. The skill `regenerate-jooq` lives in
   `.agents/skills/`, linked from `.claude/skills/` and `.kiro/skills/` like the OpenSpec
   skills. It links to the doc and adds only agent guardrails: stop for the interactive AWS
   login, ask before reading `.env`, never echo `DB_*` values, check `git diff --stat
   orcanexus-jooq`, and close the tunnel afterwards.

7. **Regeneration does not imply a spec change.** The skill triages the diff: an empty diff
   means stop; an additive diff that compiles is a generated-files-only change that tracks the
   upstream warehouse; a diff that breaks `mvn -DskipTests compile`, or new fields the user
   wants exposed, needs its own OpenSpec change, because API behaviour changes. After
   regenerating, the skill runs `mvn -DskipTests compile`, summarises the diff by table and
   column names only (no data values), never edits application code on its own, and proposes
   an OpenSpec change when the triage says so. Alternative: always require a change for any
   model diff. Rejected: it adds ceremony to mechanical updates that change no consumer-facing
   behaviour.

## Risks / Trade-offs

- [jOOQ codegen may not work through the wrapper driver in the Maven plugin classloader] →
  Spike first (task 1). If it fails, keep the plain driver and fix the docs only, and record
  the outcome here.
- [The first connection can time out] → The dev Aurora Serverless v2 cluster scales down to
  zero, and the first connection waits for it to resume. Not fixed here; `jooq.md` documents a
  retry.
- [Regeneration may show a diff beyond the schema name] → It did when reading `mart`; the switch
  is deferred to its own change (decision 5).
- [`openspec update` may regenerate or remove the skills folder content] → Verify it leaves an
  unknown skill folder alone; otherwise move the skill outside the generated set.

## Migration Plan

Apply in one branch. Rollback is a revert of the pom, `dx.sh`, docs and skill. The generated
model is expected to be unchanged, so there is no data or runtime migration.

## Open Questions

None. `docs/dev/spec-driven.md` is not edited; `jooq.md` notes that the `regenerate-jooq` skill
exists.
