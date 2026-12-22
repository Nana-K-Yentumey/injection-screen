# 2. Never report a failure as a clean result

- Status: Accepted
- Date: 2026-12-22
- Deciders: Nana Yentumey

## Context

Scoring can fail: the model may not load, the service may be too busy, or a message may be too long.
Detectors also miss attacks, so even a successful low score does not prove a message is harmless.

## Decision

We will return an error whenever a message was not fully scored. For a successful low score, the
label will be `NOT_DETECTED`, never "safe".

## Alternatives considered

| Option | Pros | Cons |
| --- | --- | --- |
| Treat failures as clean | Callers are never interrupted | An attacker who can cause a failure gets past the check |
| Treat failures as attacks | Cautious | Reports attacks that were never found, and hides outages |
| Return an error | Honest; outages are visible | Every caller must handle errors |

## Consequences

Callers must decide what to do when screening fails. Documentation must say that `NOT_DETECTED` is
not a guarantee.
