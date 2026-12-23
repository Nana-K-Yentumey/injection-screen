# injection-screen

A Java service that will score how likely a message is to contain a prompt injection: hidden
instructions aimed at an AI agent.

**Status:** early development. The service can only spot known attack phrases so far.

## Build and test

You need JDK 25, with `JAVA_HOME` pointing to it. The Maven wrapper downloads the right Maven version.

```powershell
.\mvnw.cmd verify
```

This also checks formatting and looks for likely bugs. To fix formatting:

```powershell
.\mvnw.cmd spotless:apply
```

On macOS or Linux, use `./mvnw` instead of `.\mvnw.cmd`.

## Commit hooks

The hooks reject commits that contain secrets or whose message does not follow
[Conventional Commits](https://www.conventionalcommits.org). Set them up once per clone, using
[uv](https://docs.astral.sh/uv/):

```powershell
uv tool install pre-commit
```

```powershell
pre-commit install
```

## Design decisions

- [Keep the service stateless](docs/adr/0001-keep-the-service-stateless.md)
- [Never report a failure as a clean result](docs/adr/0002-never-report-a-failure-as-clean.md)
- [Let the caller decide what to do with a score](docs/adr/0003-let-the-caller-decide.md)

## Licence

[Apache License 2.0](LICENSE)
