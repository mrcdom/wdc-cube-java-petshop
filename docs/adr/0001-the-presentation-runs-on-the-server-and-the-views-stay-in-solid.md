# 0001. The presentation runs on the server, and the views stay in Solid

- **Date:** 2026-12-26
- **Status:** Accepted

## Context

The TypeScript pet shop runs its presentation (wdc-cube TS) in the browser, under views in Solid 2 + Kobalte. This
port exists to show wdc-cube-java. With it, the same presentation can run behind any view technology, and the view
technology is a choice independent of where the presentation runs.

## Decision

- The places, presenters and scopes are Java (`framework-cube`) and run on the server, one application per remote
  session.
- The views are the TypeScript pet shop's, in **Solid 2 + Kobalte**. They reach their scopes through the framework's
  bridge/skeleton protocol: `wdc-cube-java-remote-bridge` and its Solid side, `wdc-cube-java-remote-bridge-solid`
  (framework ADR 0099).
- The views read each scope through its generated state type and send its events through its generated emitter
  (framework ADR 0051). The texts come from the generated `messages.ts`, and the tokens from the generated CSS.
- The self-contained distribution of the TypeScript pet shop, with PGlite in the browser, is not ported: this one is
  client-server.

## Consequences

- A view holds no presentation logic. The labels, options and counts that the TypeScript scopes computed in getters
  become props: a `Message`, or raw values that the presenter computes.
- Files, the history's replace, the client's language and time zone, and a load's progress go through the framework's
  mechanisms (framework ADRs 0101–0104).
