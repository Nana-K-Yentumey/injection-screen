# Changelog

This file lists the notable changes in each release. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and version numbers follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- The project is now called Six-Eyes. Version 0.1.0 was released as injection-screen.

## [0.1.0] - 2026-12-24

First usable version.

### Added

- `POST /v1/screenings` scores how likely a message is to contain a prompt injection.
- Two detectors: a list of known attack phrases, and ProtectAI's machine-learning model, which only
  supports English.
- Messages of up to 10,000 characters are read in overlapping windows.
- A test compares the Java scores with Python on 200 messages, to within 0.001. It runs weekly.
- Messages are refused with a 503 when the service is busy. A failure is never reported as a clean
  result.
- Health checks, metrics and request ids. The text of a message is never logged.
- A Docker image and a Compose file.

### Known limits

- The model makes many mistakes on longer text. Its accuracy has not been measured on real datasets
  yet.
- There is no login, so the service should only be reachable from the same computer.

[Unreleased]: https://github.com/Nana-K-Yentumey/six-eyes/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/Nana-K-Yentumey/six-eyes/releases/tag/v0.1.0
