# 3. Let the caller decide what to do with a score

- Status: Accepted
- Date: 2026-12-22
- Deciders: Nana Yentumey

## Context

The right response to a suspicious message depends on what the AI agent can do. A chat assistant
might show a warning, while a bank assistant might refuse to move money. The service cannot see that
context.

## Decision

We will return a score, a label and the threshold used. The service will not block, change or forward
messages.

## Alternatives considered

| Option | Pros | Cons |
| --- | --- | --- |
| Block messages inside the service | Protection without work by the caller | One rule for every use; the service must sit in the message path |
| Remove the suspicious part | The rest of the message can be used | Can change the meaning; gives false confidence |
| Return the result only | Simple; fits many kinds of caller | A caller can ignore the result |

## Consequences

The service is one layer of protection, not a complete defence. Callers still need other controls,
such as human approval before money moves.
