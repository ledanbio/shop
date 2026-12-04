# Platform hardening and operations

## Internal service authentication

`api-gateway` publishes the public signing key at `/.well-known/jwks.json`. Internal
REST callers put a short-lived (60 second) RS256 token in `X-Internal-Token`;
catalog, cart, order, and media services validate its signature against that JWKS,
then enforce issuer `https://shop.internal` and an audience matching the receiving service.
The end-user `Authorization` token and gateway identity headers are separate and
are not reused as machine credentials.

Generate a development key pair into two ignored env files before starting Compose.
Compose injects the private key only into order/cart/review callers and the public
key only into the gateway:

```bash
node scripts/generate-internal-jwt-keys.mjs
```

Run these commands once before `docker compose up`. Do not commit key material. Production deployments should provision
the private key only to approved service callers through a secret manager, use
separate keys per caller, and rotate by publishing overlapping `kid` entries in
the JWKS during rollout (the development configuration currently has one key).

## Health, metrics, tracing, and database migrations

Each Spring service exposes health/readiness/liveness, Micrometer metrics, and
Prometheus metrics at `/actuator/prometheus`; the gateway's management listener is
on port 8088. Liquibase remains enabled on startup by default and has an Actuator
health contributor. Set `LIQUIBASE_ENABLED=false` only for controlled operations
where schema changes are managed separately. Prometheus runs with the Compose
stack and scrapes all services plus `kafka-exporter`; Jaeger accepts OTLP/HTTP
traces on 4318 and provides its UI on `${JAEGER_UI_PORT:-16686}`.

## Kafka operations and event contracts

Consumers retry transient failures three times with a one-second backoff, then
publish the original record plus exception headers to `<source-topic>.dlq` and
commit the recovered offset. DLQs retain records for 14 days. Alert on the
`kafka_consumergroup_lag` series exported by `kafka-exporter` (for example, any
positive lag sustained for several minutes, with a higher critical threshold for
checkout groups). Monitor DLQ record counts and outbox age alongside consumer lag.

New event envelopes carry `schemaVersion: 1`; the JSON Schema contract is
[`integration-event-v1.schema.json`](../schemas/integration-event-v1.schema.json).
Consumers route unknown schema versions to the DLQ. Schema Registry/Avro is
intentionally not introduced while the event volume and compatibility needs are
small; adopt a registry before introducing incompatible payload changes or new
independent consumer teams.
