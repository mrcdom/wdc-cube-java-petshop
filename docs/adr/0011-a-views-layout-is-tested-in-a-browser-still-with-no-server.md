# 0011. A view's layout is tested in a browser, still with no server

- **Date:** 2027-01-02
- **Status:** Accepted; complements [0005](0005-the-application-is-tested-in-its-layers-not-over-the-transport.md)

## Context

ADR 0005 tests each view over a literal state, in happy-dom. happy-dom computes no layout, so a view test cannot see
that a column is too narrow for its title: "Discount (R$)", in the cart, was cropped until an inspection by hand found
it. The fault is the view's, and depends on the language: the same column fits in one and not in another.

End-to-end tests over the server would see it, and were left out again for the reasons of ADR 0005: they need a server
and a database, and test the presenters' rules a second time.

## Decision

- **What only a browser computes of a view is tested in the view's layer, in Chromium**, by Vitest's browser mode
  (`test/layout/`, `vitest.layout.config.mts`, `pnpm test:layout`). It is the same pure component over the same kind of
  literal state (ADR 0006), with its real styles. There is no server and no database.
- **Every screen of the views is drawn there**, at 1440 px, in the three languages, in the store's shell or in its
  dialog, a dialog of several steps at each (`test/layout/screens/`). Its state shows what it can: the actions allowed,
  a change to save. A screen or a grid written in the views and not drawn there fails the test.
- **The subjects**: the grids' columns (`grids.test.tsx`), each title whole and the grid within the page (one
  with more to show puts two fields in a column, as the stock's: `GridLines`); the buttons, the links, the tabs and the labels
  (`controls.test.tsx`), each text whole, a button's and a tab's on one line. The data's own texts are not a subject: a
  long name is meant to end in an ellipsis.
- **The text itself is measured**, against its control, each box around it that hides what overflows, and the page.
  `scrollWidth` does not count a text aligned to the right, which overflows to the left.
- **The font is Inter, loaded by the test** (`@fontsource-variable/inter`, a development dependency): the first of the
  design tokens' fonts. With each system's own, the widths would differ between a Mac and the CI. Its symbols are a file
  apart, loaded too: without it "↕" was narrower on a Mac, which hid two titles cut that the CI found.
- **Everything else stays where it was**: a rule or an event is a presenter's test; what a view draws and sends, a click
  of the mouse included, is a view's test in happy-dom (`pnpm test`).

## Consequences

- The cart's column put back at its old width fails the test, in English and in Portuguese. On its first run it found
  two more titles cropped in Italian: the stock's "Mancano" and the vaccines' "Somministrazione".
- `pnpm test` still needs no browser. `pnpm test:layout` needs Playwright's Chromium, once:
  `pnpm exec playwright install chromium`. It takes about five seconds.
- The application does not ship Inter: a reader without it gets the system's font, whose widths are close, not equal.

## Alternatives considered

- **End-to-end tests over the real server.** See the context.
- **All the views' tests in the browser.** They ask nothing of a layout, and would need the browser to run at all.
