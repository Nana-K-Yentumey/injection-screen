# injection-screen

A Java service that will score how likely a message is to contain a prompt injection: hidden
instructions aimed at an AI agent.

**Status:** early development. The service starts, but has no endpoints yet.

## Build and test

You need JDK 25, with `JAVA_HOME` pointing to it. The Maven wrapper downloads the right Maven version.

```powershell
.\mvnw.cmd verify
```

On macOS or Linux, use `./mvnw verify`.

## Licence

[Apache License 2.0](LICENSE)
