# 1. Keep the service stateless

- Status: Accepted
- Date: 2026-12-22
- Deciders: Nana Yentumey

## Context

The service scores one message at a time. A score depends only on the message, the detector and the
threshold, so nothing from earlier requests is needed. The messages may contain private information.

## Decision

We will not use a database or store messages. Message text will never be written to logs either.

## Alternatives considered

| Option | Pros | Cons |
| --- | --- | --- |
| Store every message and score | Allows auditing and later analysis | Keeps private text that must then be protected and deleted; more to run |
| Store only scores | Allows trends over time | Needs a database for something metrics can show |
| Store nothing | Simple; no private data to leak | Past decisions cannot be looked up |

## Consequences

The service is easy to run, restart and copy. A caller that needs a history must keep its own.
