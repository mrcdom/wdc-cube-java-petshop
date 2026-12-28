# 0007. The views take their classes from typed selectors

- **Date:** 2026-12-28
- **Status:** Accepted

## Context

The framework's React shell (`br.com.wdc.store.view.remote/remote.shell.react`) styles its views with a pattern of its
own:

- a `GlobalSel` holds the utilities and the shared components;
- each module has a `xxx-sel.ts` beside its `xxx.scss`;
- the classes are BEM with the `wdc-` prefix;
- the views take every class from a sel, never from a string.

This pet shop is the framework's reference application, so it follows the framework's conventions. No framework ADR
records this pattern yet (FR-29 asks for one).

The pet shop's views had one plain CSS file per folder, imported by its views, and named their classes in strings:

- 433 names in about 950 places, about 25 of them put together at run time (`` `sale-${status}` ``);
- 87 selectors in the tests.

Nothing tied a name to its rule:

- a misspelled class drew an unstyled element, with no error;
- a renamed rule left its users behind;
- four classes (`notice`, `link-btn`, `kpi`, `chip`) were defined inside one module and used by others; `notice` and
  `link-btn` were defined twice. They worked only because every stylesheet ended up in one bundle.

## Decision

The views follow the framework's selector pattern.

- **The stylesheets are SCSS:** one per module, beside its views.
  - A view's module is its file (`views/restricted/pets/pets.scss`).
  - The UI kit's module is its folder (`components/ui/form/form-sel.ts` loads the form's sheets).
  - The page's own styles are `styles/index.scss`. It uses `_utilities.scss`, `_tree.scss` and `_components.scss`.
- **The names are BEM with the `ps-` prefix:**
  - a view's block is its file's name: `ps-pets__card-photo`, `ps-schedule__pill--in-progress`;
  - the kit's block is the component: `ps-btn--primary`, `ps-grid__row--click`, `ps-dialog--lg`;
  - each sheet nests its block with `&__` and `&--`;
  - the comments are Sass's silent `//`.
- **The utilities are the framework's:** its React shell's `_utilities.scss`, unprefixed (`flex-col`, `gap-12`,
  `text-secondary`), over the pet shop's custom properties.
  - The store's own components and colors are left out (its navbar, its cart's badge, its gradients).
  - The pet shop adds its four tones (`text-ok`, `text-warn`, `text-danger`, `text-info`) and `visually-hidden`.
  - The page's helpers are now compositions of utilities: `stack` is `flexCol` + `gap12`, `row` is
    `flexItemsCenter` + `gap8`, `spacer` is `flex1`, `muted` is `textSecondary`.
- **The sels are typed:**
  - `src/global-sel.ts` holds the utilities, the page's own classes and the shared components, and spreads the kit's
    sels. Its keys say their block: `btnPrimary`, `pageTitle`.
  - A module's `xxx-sel.ts` imports its sheets and spreads `GlobalSel`. Its keys are the element: `cardPhoto`. A key
    that would shadow a global one takes its block: `petsCard`.
  - A view imports its module's sel as `Sel`, another module's by its name (`PetsSel`), and writes
    `class={Sel.cardPhoto}` or `class={[Sel.flexCol, Sel.gap12]}`.
  - A class chosen at run time comes from a typed map of the sel's keys: `PILLS[status]`, `VARIANTS[variant]`.
  - Only the sels import stylesheets. `main.tsx` imports `global-sel`.
- **The order of the sheets in the bundle is kept:**
  - the kit, in the order its sheets always came;
  - then the page's styles: the tree, the utilities, the shared components, the base;
  - then each module, as its views load it.

  On a tie the later rule wins, so a utility still overrides a kit component, and a module overrides both.
- **A test guards it** (`test/selectors.test.ts`):
  - every class a sheet defines is in a sel;
  - every class a sel names is in a sheet;
  - no module's sel takes a global key for another class;
  - no source names a `ps-` class in a string, and no source but a sel imports a stylesheet.
- **The shared classes become global components** in `_components.scss`: `notice`, `link-btn`, `kpi`/`kpis` and
  `chips`/`chip`. Each is defined once; `link-btn` takes the union of its two definitions, which is what the bundle
  applied. A class used by one other module stays in its own module, and that module's views import its sel:
  `PetsSel` in the customer's pets tab, `SalesSel` in the POS's receipt.

## Consequences

- A misspelled or removed class is a type error, and a rule without a user, or a user without a rule, fails the guard.
  The guard found three responsive utilities missing from `GlobalSel`. The migration found about 30 classes that no
  sheet styled (`radio-label`, `dashboard`, `pos-left`, …), and removed them.
- A view that uses another module's class says so in an import, and that import loads the module's sheet. No
  stylesheet relies on the bundle any more to reach a view that does not import it.
- The tests find elements through the sels too: `` `.${PetsSel.cardName}` ``.
- The conversion was checked rule by rule. Each old file, with its classes renamed and compiled by Sass, against its
  new sheet: 799 rules. The only differences are the 9 helpers that are utilities now, and the shared components
  defined once. The order of the 51 old files in the bundle is the same.
- There are 550 `ps-` classes in 32 sels (one global, ten of the kit, 21 of the views) and 192 utilities. A new view
  adds its rules to its module's sheet and their names to its sel.
- The build needs Sass (`sass`, the framework shell's version).

## Alternatives considered

- **Keep the names, add only the sels and SCSS.** Less to rename, but the names would not say their module, and the
  pet shop would not look like the framework's shell.
- **Only semantic helpers in `GlobalSel`, no utilities.** Smaller, but different from the framework's shell, which
  composes its layout from utilities.
- **CSS modules.** Vite supports them, and they give typed, unique names too. The framework's shell does not use them.

## Addendum (2026-12-28): the framework's ADR 0122

FR-29 asked the framework to record the pattern. Its ADR 0122 does, and settles two points another way. The pet shop
follows it:

- **A module's key that equals a global one is a type error.** A module's sel is written with `moduleSel({ ... })`,
  from `global-sel.ts`. It types every key of `GlobalSel` as `never`, so `tsc` fails where the test did. The kit's
  sels are spread into `GlobalSel` and cannot use it, so the guard's key test now covers them alone.
- **The shared components come before the utilities** in the page's styles: `_tree`, `_components`, `_utilities`. A
  utility now adjusts a shared component in place. No element combined one with a utility, so nothing on screen
  changed. The kit still comes first, and the modules last.

