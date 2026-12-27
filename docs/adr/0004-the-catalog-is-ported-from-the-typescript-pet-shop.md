# 0004. The catalog is ported from the TypeScript pet shop

- **Date:** 2026-12-26
- **Status:** Accepted

## Context

The TypeScript pet shop's texts are ICU MessageFormat catalogs in TypeScript: one per language (pt-BR, en-US, it-IT)
and per subject, about 1,500 texts each, with nested keys. The framework's generator (`GenerateMessages`, framework
ADR 0100) reads JSON with dotted camelCase keys. It requires:
- the same placeholders, of the same types, in every language;
- `#` for the number inside a plural;
- the `format.*` keys of each language.

## Decision

- The catalog was ported once, by a script of the working environment (unversioned, `docs/development.md`), from the
  TypeScript pet shop's compiled catalogs, into `petshop.i18n/src/main/catalog/<language>/<subject>.json`: one file per top-level key, the keys
  flattened and sorted. The JSON is the source from then on.
- On the way:
  - a key segment named after a code of the domain became camelCase (see `CLAUDE.md`);
  - `{n}` inside its own plural became `#`;
  - the two pt-BR texts whose placeholders differed from the other languages' were rewritten as plurals;
  - the `format.*` keys were added.
- The default language is **en-US**, the framework's. A user who chose no language gets the browser's, when it is
  pt, en or it.

## Consequences

- The texts are the TypeScript pet shop's from the start. Each module's port adapts them: arguments typed
  (`{n,number}`, `{d,date}`), keys the presenter gives instead of finished text, texts no screen uses dropped.
