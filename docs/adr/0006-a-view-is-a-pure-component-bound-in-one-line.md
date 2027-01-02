# 0006. A view is a pure component, bound in one line

- **Date:** 2026-12-27
- **Status:** Accepted; amended by [0010](0010-a-modules-views-come-the-first-time-one-is-drawn.md)

## Context

ADR 0005 tests each view over scopes its test writes. The views first bound themselves:
`bridge.bindView(props, XxxEmitter)` inside the component. That tied every view to the bridge's module singleton,
which has no way to take a test's scopes or show what a view sends. Framework request FR-16 asked for support to do
that.

A view needs two things, and the view contract generates both: the scope's state (`XxxState`, plain data) and its
events (the methods of `XxxEmitter`).

## Decision

- Each view has two parts:
  - **the pure component** (`XxxScreen`). It takes `scope: XxxState` and `send: XxxEvents` as props, and draws only
    from them. `XxxEvents` is a `Pick` of the generated emitter's public methods. The emitter itself does not fit: its
    `private` member makes it nominal to TypeScript.
  - **the binding** (`XxxView`), one line: `<XxxScreen {...bridge.bindView(props, XxxEmitter)} />`. This is what the
    shell registers.
- A view that draws child views (the page, the root, the shell) also takes `draw: Draw` (`views/draw.ts`). In the page,
  this is the bridge's `createView`. The page's view also takes what it asks of the bridge (`connect`, `isStopped`).
  Its binding keeps the bridge's start and stop.
- The registrations are a list (`views/registry.ts`). `main.tsx` registers it.
- The views' tests (`petshop.web/test`, Vitest over happy-dom, `pnpm test`):
  - draw the pure component over a literal state, or over a Solid store when the state changes during the test;
  - read the document by labels, roles and texts;
  - record what the view sends;
  - check that every emitter of the generated contract has exactly one registered view.
- FR-16 is withdrawn: the framework needs nothing for this.

## Consequences

- A view's tests need no bridge, no server and no browser. The 32 tests of phase 1 run in under a second.
- The binding line and the bridge's store are not under the views' tests. The binding line is one line per view. The
  registry test catches a scope with no view, or with two. The store's reactivity is the framework's, tested there.
- A new view follows the same shape: the screen, the events type, the binding, a row in the registry and its test.

## Alternatives considered

- **Test support in the framework (FR-16): a test bridge over no socket.** It would test the views together with the
  bridge's store, which the framework already tests. It also needs framework work that the split makes unnecessary.
