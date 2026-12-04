# Tasks

## 1. Spike: codegen through the wrapper

- [x] 1.1 Move `aws.jdbc.wrapper.version` and `aws.sdk.version` to the parent `pom.xml`, keep `orcanexus-aurora` using them, and verify `mvn -DskipTests compile` passes.
- [x] 1.2 Switch the `generate-jooq` profile in `orcanexus-jooq/pom.xml` to the wrapper driver and IAM URL, add the plugin dependencies, and read connection values from `${env.*}`. Verify with an authenticated session, the tunnel and `nexus_cred`: `mvn -pl orcanexus-jooq generate-sources -Pgenerate-jooq` succeeds with `DB_PASS` unset. If it fails, stop and record the outcome in design.md before continuing.
- [x] 1.3 Try `inputSchema` `mart` without `outputSchema`, and verify the regenerated diff. Outcome: the diff showed schema drift that breaks `orcanexus-mockdb` compilation, so the switch is deferred to its own change (design decision 5); the schema configuration and the generated model are restored to the committed state, confirmed by `git status` showing no change under `orcanexus-jooq/src`.

## 2. Script and docs

- [x] 2.1 Simplify `nexus_jooq` in `dx.sh` to the flag-free command and keep `nexus_pass` for `nexus_psql`. Verify by running `nexus_jooq` in a fresh shell after `nexus_cred` only.
- [x] 2.2 Document the end-to-end procedure in `docs/dev/jooq.md` (AWS session, tunnel, `nexus_env`, `nexus_cred`, `nexus_jooq`, diff check, `nexus_stop`, retry on a first-connection timeout) and adjust the schema-mapping section to match the single-name codegen. Verify every documented command runs as written and links resolve (`make check`).
- [x] 2.3 Note in `docs/dev/jooq.md` that the `regenerate-jooq` skill exists, and fix any stale `DB_PASS` wording in `docs/dev/remote-tunnel.md` and `docs/dev/jooq.md`. Verify with `grep -rn "nexus_pass\|DB_PASS" docs` that no stale reference remains.

## 3. Agent skill

- [x] 3.1 Create `.agents/skills/regenerate-jooq/SKILL.md` that links to `docs/dev/jooq.md` and states the guardrails (stop for interactive AWS login, ask before reading `.env`, never echo `DB_*` values, check the diff, close the tunnel) and the diff triage from design decision 7 (empty: stop; additive and compiling: generated files only; breaks compile or new fields to expose: propose an OpenSpec change; run `mvn -DskipTests compile` after regeneration, summarise by table and column names only, never edit application code unasked). Verify the file has valid skill front matter and holds no step-by-step duplicate of the docs.
- [x] 3.2 Add symlinks `.claude/skills/regenerate-jooq` and `.kiro/skills/regenerate-jooq` to `../../.agents/skills/regenerate-jooq`, and verify both resolve with `ls -L`.
- [x] 3.3 Run `openspec update` on a scratch copy or check its behaviour, and verify it leaves the new skill folder and links untouched. If it does not, record the workaround in design.md.

## 4. Final checks

- [x] 4.1 Run `mvn -DskipTests compile`, `mvn spotless:apply`, `mvn verify` and `make check`, and verify all pass. No DB-facing runtime change is made, so a `mockdb` run is not needed beyond `mvn verify`.
- [x] 4.2 Review the final diff for accidental changes, and verify the generated model files under `orcanexus-jooq/src` are unchanged.

## Workflow follow-up

- Archive the change after review, promoting the regeneration procedure to `docs/dev/jooq.md` if it is not already there.
