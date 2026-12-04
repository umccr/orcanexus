---
name: regenerate-jooq
description: Regenerate the committed jOOQ model in orcanexus-jooq from the remote dev database through the SSM tunnel, then triage the diff. Use when the user asks to update, refresh or regenerate the jOOQ model or generated classes from the database.
---

The procedure is in [docs/dev/jooq.md](../../../docs/dev/jooq.md#regenerating-the-model). Read
it and follow it. This skill adds only the rules an agent must keep while doing so.

## Guardrails

- **AWS login is interactive.** If `aws sts get-caller-identity` fails, stop and ask the user
  to log in and name the profile. Do not try to log in yourself.
- **Ask before reading `.env`.** `nexus_env` writes it and `nexus_cred` sources it. Get the
  user's permission first.
- **Never echo secrets.** Do not print `DB_*` values or IAM tokens, and do not paste them into
  files, commits or messages.
- **Bound every long command.** Wrap tunnel and codegen commands in a timeout, so a hung
  connection fails fast. `timeout` cannot run a shell function: wrap the whole shell, for example
  `timeout 150 zsh -c 'source ./dx.sh; nexus_cred >/dev/null && nexus_jooq'`.
- **Close the tunnel** with `nexus_stop` when done, unless the user wants it kept open.

## Triage the diff

After regenerating, run `git diff --stat orcanexus-jooq` and `mvn -DskipTests compile`, then
report:

- **Empty diff:** the model is current. Stop.
- **Additive and compiling:** list the changed tables and columns by name only, never data
  values. Offer to commit the generated files on their own.
- **Breaks compilation, or the user wants new fields exposed:** do not edit application,
  mockdb or test code on your own. Report what breaks and propose an OpenSpec change for the
  migration.
