# jOOQ conventions

Database-first, no ORM ([ADR 0004](../decisions/0004-database-first-jooq-no-orm.md)). Do not
reshape the generated model to fit Java preferences.

## Generated model

- The generated jOOQ model lives in `orcanexus-jooq` under `dev.ccgcm.platform.orcanexus.jooq`
  and is **committed**. Treat it as generated: do not hand-edit it. It is excluded from
  Spotless and Checkstyle.
- Regenerate with the Maven profile `generate-jooq` in `orcanexus-jooq/pom.xml`. It connects to
  the database through the tunnel with IAM auth (see [Regenerating the model](#regenerating-the-model)).
- The generator reads schema `mart` (`inputSchema`) and emits the model under the same name.
  There is no rename step: the generated name is the physical name.

## Regenerating the model

Codegen connects through the AWS JDBC Wrapper with the IAM plugin, the same way the `tunnel`
profile does, so it needs an AWS session and the tunnel but no password. Connection values come
from the environment that `nexus_cred` exports.

1. Authenticate to AWS ([remote-tunnel.md](remote-tunnel.md#aws-session)).
2. Open the tunnel and load the credentials, from the repository root:

   ```
   source dx.sh
   nexus_key
   nexus_tunnel
   nexus_nc
   nexus_env
   nexus_cred
   ```

3. Regenerate: `nexus_jooq`.
4. Check the result with `git diff --stat orcanexus-jooq`, then `mvn -DskipTests compile`.
5. Close the tunnel: `nexus_stop`.

Read the diff before committing:

- **Empty:** the committed model is current. Nothing to commit.
- **Additive and compiling** (new tables or columns, type metadata): commit the generated files
  on their own. They track the upstream warehouse and change no API behaviour.
- **Breaks compilation, or adds fields to expose:** this changes code or API behaviour, so it
  needs its own OpenSpec change ([spec-driven.md](spec-driven.md)).

If the first codegen run fails with `Read timed out`, the dev Aurora Serverless v2 cluster was
probably scaled down to zero and is still resuming. Wait a moment and run `nexus_jooq` again.

Agents use the `regenerate-jooq` skill (`.agents/skills/regenerate-jooq/`), which follows this
section.

## Schema name

The generated model is bound to schema `mart`, and every profile renders queries against it.
There is no runtime schema mapping and no `DB_SCHEMA_*` setting. If the warehouse renames the
schema, change `inputSchema` in the `generate-jooq` profile and
[regenerate the model](#regenerating-the-model).

## Verifying DB-facing changes

- `mvn -DskipTests package` proves compilation and wiring only.
- To confirm runtime schema behaviour, start the app on a free `SERVER_PORT` and call a data
  endpoint such as `/api/v1/lims`. A `200` on `/api/v1/system/info` confirms startup only.
- Offline, use the `mockdb` profile with `nexus_docker_up`
  ([offline-mockdb.md](offline-mockdb.md)). Its DDL comes from the committed model, so
  regenerating the model needs no tool change.
- Through the tunnel, the `tunnel` profile needs the tunnel and an AWS session
  ([remote-tunnel.md](remote-tunnel.md)).
