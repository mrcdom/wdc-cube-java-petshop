# 0010. A module's views come the first time one is drawn

- **Date:** 2027-01-02
- **Status:** Accepted; amends [0006](0006-a-view-is-a-pure-component-bound-in-one-line.md)

## Context

`views/registry.ts` imported all the views, so the page's first script held every screen: one who only opens the
schedule fetched the reports too. The framework asks for no such thing. The server says which view to draw, by its
scope's id, and the bridge draws whatever component is registered under that id. The pet shop is the framework's
reference, and should show that an application with many screens fetches only those opened.

## Decision

- **Each module of the views has two files of its own:**
  - `registry.ts`, light, comes with the page: the ids of the module's scopes and, for each, its view by name,
    `{ id: PetListId, view: view("PetListView") }`. The id comes from the contract's `PetListScope.id.ts`, which imports
    nothing (framework ADR 0171), so the scope's emitter comes with the view;
  - `views.ts` re-exports the module's views. Only `registry.ts` names it, in `onDemand(() => import("./views"))`, so
    Vite makes it a script (and a stylesheet) of its own, under the module's name (`assets/pets-<hash>.js`).
- **`onDemand`** (`views/on-demand.tsx`) gives the bridge a component like any other. It fetches the module the first
  time one of its views is drawn, and shows the page's progress bar meanwhile. What several modules share, Vite puts in
  scripts of its own, fetched once.
- **The page's frame comes with the page** (`FRAME` in `views/registry.ts`): the browser's view, the root, the shell, its
  menu and the confirmations.
- **A script that does not come** (the connection, or a new version of the page took it away) is told in a dialog whose
  button reloads the page. The address is in the fragment, so the same screen opens again.

## Consequences

- The page's first scripts and styles went from 980 kB to 616 kB (280 to 195 kB compressed). What is left is the
  framework's bridge, Solid, the UI kit, the texts and the frame. A module adds 3 to 61 kB when it is opened.
- A screen costs the page its line in the registry: its id and its view's name, less than 0.1 kB. With the emitters in
  the registries, as they were before the framework's ADR 0171, the page had 651 kB, about 0.5 kB a screen.
- The first visit to a module takes one more trip to the server.
- A static import of a module's view or emitter from the frame or from a registry would bring it back to the first script without
  a sign. `test/onDemand.test.tsx` follows the first script's imports and fails.

## Alternatives considered

- **A script for each view.** A section, its dialogs and its tabs are used together: more trips for the same screens.
- **Fetching the other modules while the page is idle.** It would hide the first visit's trip, and fetch what the user may
  never open.
