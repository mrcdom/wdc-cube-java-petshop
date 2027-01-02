# 0005. The application is tested in its layers, not over the transport

- **Date:** 2026-12-27
- **Status:** Accepted; complemented by [0011](0011-a-views-layout-is-tested-in-a-browser-still-with-no-server.md)

## Context

In the TypeScript pet shop, the presentation runs in the browser. Its end-to-end tests (Playwright over the built
application) are where the presenters and the views meet.

Here, the presentation runs on the server. The framework carries each scope's changes to the view and each view's
event to its scope (framework ADRs 0098–0110, the protocol's conformance fixtures). An event a view sends over the
WebSocket is the same event a test fires on the scope. A view only draws the state it is given.

Phase 1 first tried two other ways. A Playwright port of the TypeScript sign-in spec ran over the real server and its
own database. A JUnit test drove the real host over the WebSocket with the framework's `HostClient`. Each exercised
mostly the framework: the handshake, the ciphered password, the signed address, the client storage, the
reconnection. Each also needed a server, a database, ports and waits.

## Decision

The pet shop is tested in its layers:

- **The presentation, on the framework's test host** (`framework-cube-test`, framework ADR 0107). Every rule of
  control lives here: the guard, the sign-in and its failures, the next address, the menu by profile, the unit, the
  tour, the session kept by the client, the sign-out. The actions run in-process over a database of the test's own
  (`ShellTest`).
- **Each view, over scopes the test writes** (Vitest, no server). It covers the variations of state the view can
  receive, and the events it sends. The scopes have the shape of the generated contract, which `GeneratedFilesTest`
  keeps fresh. How the views are written for this: ADR 0006.
- **The server's composition, with one test over the WebSocket** (`RemoteHostTest`). The composition is application
  code: the remote host configured before the API, started on its scheduler, the signing key, the web builds. The
  test checks that a page reaches the first screen.
- The actions over REST and the repositories have their own tests (`SignInTest`, `BackendServerTest`).

Nothing else runs over the transport. What the transport does is the framework's, and the framework tests it.

## Consequences

- The application's tests are fast and need no browser.
- Together, the presenter tests and the view tests are the end-to-end tests. Without the view tests, what a view
  draws of a scope is unchecked (ADR 0006).
- Converting the scopes to the wire (a `Long` becoming a number, a `Message` becoming `{key, args}`, `transient`
  props left out) is the framework's job. The contract's types bind the views' test scopes to it.
- A failure that only shows with the real pieces together belongs to the framework. Examples: FR-14, the missing
  scheduler; FR-15, a Solid page that never reconnected. It becomes a request, with a test there.

## Alternatives considered

- **The TypeScript pet shop's end-to-end tests, ported to Playwright over the real server.** They test the same rules
  as the presenter tests, through a browser, a built client, a server and a database. What they add is the transport
  and the bridge, which are the framework's.
- **Driving the real host over the WebSocket with the framework's `HostClient`, with no browser.** This is faster,
  but it is still the transport. It was written in phase 1 and removed. Its one case that was the application's, the
  session kept by the client, moved to the test host.

## Addendum (2026-12-28): accessibility, in the same layers

Phase 4 ported the TypeScript pet shop's end-to-end and accessibility tests to Playwright over the real server,
against this record, and they were taken out again. What they found was no fault of the transport:

- a view's fault: the campaign editor's title after a new campaign's save. It is now a view test.
- two differences from the TypeScript pet shop: the pets' size filter, and the services' order. The order is now an
  action's test; matching the TypeScript pet shop is the port's review, not a test layer's.

Accessibility is a view's correctness too, and needs no server either:

- **Every view test ends with axe** over what it drew (`test/support.tsx`), with the WCAG 2.1 AA rules a view drawn on
  its own can be held to. The page's own rules (its landmarks, title and language) are the shell's. The contrast is
  left out, since no colors are computed there. It found what the real screens had not shown: a grid's failure row
  outside a row, a file input with no name.
- **The contrast is the design tokens'** (`test/tokens.test.ts`): each text color on each background the views put it
  on, in both themes, at 4.5:1 at least. Since the colors are the tokens', this holds for every screen, including
  those no test draws.

