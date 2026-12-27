# 0002. A gap of the framework is closed in the framework

- **Date:** 2026-12-26
- **Status:** Accepted

## Context

The pet shop has two aims: to evolve wdc-cube-java, and to be its reference implementation. A workaround in the
application would hide the gap it works around, and teach the wrong way to whoever reads the reference.

## Decision

- A need the framework does not meet becomes a **request** to the framework (`FR-NN`, kept in the working
  environment, not in this repository). The request says what is needed and why, the behavior expected and how to accept it. The framework's own sessions implement it, each with
  an ADR, tests and, when the wire changes, conformance fixtures. This repository never edits the framework's.
- The framework stays at **2.0.0** until it is published: each change is installed again in `~/.m2`.
- The web build takes the bridges' TypeScript sources from a read-only clone of the framework fixed on `main`
  (`.opencode/vendor/wdc-cube-java`, unversioned; see `docs/development.md`), not from the framework's own checkout,
  which changes branch while its sessions work.

## Consequences

- Requests FR-01 to FR-08 closed what the plan foresaw (framework ADRs 0098–0104). A new gap found while porting
  pauses the work it blocks until its request is done.
- The pet shop follows the framework's conventions without exceptions.
