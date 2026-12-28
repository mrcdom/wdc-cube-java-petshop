# 0009. A code is an enum, named on the wire and coded in the address

- **Date:** 2026-12-28
- **Status:** Accepted

## Context

The port carried every closed vocabulary as a text:

- the domain's codes in the actions' contract: a sale's status, a payment's method, a pet's size, a profile...;
- the screens' codes in the presentation: a record's tab, the schedule's view, the dashboard's cards, a report's
  metric, the theme;
- the periods (`7d`) and the reports' trees (`top-products`) in both.

Each layer compared them again, and a list of the values (`TABS`, `VIEWS`, `PERIODS`, `SIZES`...) stood beside each
vocabulary, sometimes twice: in the contract, in the keys, in the view. A misspelt code was no error anywhere. The
compiler, once they were enums, found comparisons that had never held: a session's roles looked up in sets of
profiles, `"CANCELLED".equals` against a status, a size against a text.

The framework types an enum in the view contract and reads one from an event (its ADR 0123, asked for in FR-30).
Two places still carry a code outside the wire, and must keep reading what they wrote before:

- the address, which the user types and keeps (`?cf-tab=pets`, `?re-period=7d`);
- the browser's store, which an older page wrote (the theme `dark`, the categories' graph `all`).

## Decision

- **Every closed vocabulary is an enum.** Its list of values is `values()` (`Object.values(X)` in a view), never a
  list kept beside it. An "every one" choice is `null`.
- **The actions' contract has its own enums**, in its subject's `XxxStructs` (`SaleStructs.PaymentMethod`,
  `ReportStructs.ReportPeriod`), with `CODEC` and `PARAM`. An implementation translates the domain's by name
  (`Codes.as`). The REST API says the names: `period=DAYS7`, `/reports/trees/TOP_PRODUCTS`.
  - A name the contract does not have is refused by its decoding, before the implementation; the errors that said
    so in the implementation went (`TREE_NOT_FOUND`).
  - What a constant means travels with it: `ReportPeriod.firstDay(today)` in place of two switches over the codes,
    `VisitStatus.next()`, `ScheduleSpan.days()`.
- **The presentation's codes are its enums**, beside the presenter that owns them (`CustomerDetailTab`,
  `ReportTab`), or nested in the scope when only it holds them (`CustomerHistoryTabScope.HistoryKind`).
- **An enum the address or the store writes is `Coded`:** each constant has its code, which is what the address
  and the store hold (`PetTab.MEDICAL_NOTES("medical_notes")`, `Period.DAYS7("7d")`). The wire, as every enum's,
  carries the name.
  - A key reads one with `Coded.of(Type.class, text, byDefault)` (none or an unknown code: the default, since an
    address is the user's to type) and writes `Coded.inAddress(value, byDefault)` (nothing for the default).
  - The page reads the store before the host answers, so `appearance.ts` holds the codes of the theme, the density
    and the font.
  - `CodedTest` checks that each `Coded` enum's codes are its own, one per constant, none blank.
- **The presentation's period is the actions' by name:** `Period.report()` and `Period.sale()`; `CodedTest` checks
  that the three have the same constants.
- **A view builds a catalog key from the constant's name** by the pet shop's rule (`segmentOf`, in `i18n.ts`:
  `MEDICAL_NOTES` → `medicalNotes`, `DAYS7` → `days7`), so the catalog did not change.

## Consequences

- A misspelt or removed constant is a compile error in the presentation and in the views; `ECJ`'s unlikely-argument
  check finds a text compared with an enum, which the Java compiler accepts.
- The addresses and the stored appearance of before keep working: their codes did not change.
- The REST API changed: the periods and the trees by their names, an unknown tree a `400` and no more a `404`. The
  pet shop has no other client of it.
- What stays a text is not a closed vocabulary of the code: a species (a row of the database), a sort term
  (`name:asc`), a language tag, an id (`s:12`, `root`), an icon's name, a filter chip that carries its value
  (`tag:<name>`).

## Alternatives considered

- **The name in the address too** (`?cf-tab=PETS`, `?re-period=DAYS7`). One rule and no codes, but the addresses
  in capitals, and the ones already kept would no longer open.
- **The name lowered in the address, read regardless of case.** No table of codes either, but `7d` would become
  `days7`, and `medical_notes`, written by the rule, only by chance stays the same.
- **One enum for the domain and the contract.** Fewer types, but the contract's vocabulary already differs from the
  domain's (the stock filter's `ALERT`), and the contract would depend on the domain.

## Addendum (2026-12-28): the framework settles the address, and the orders (its ADRs 0124, 0125)

The pet shop asked the framework for what this record answered locally (FR-31, FR-32), and follows what it settled:

- **An enum in the address goes by its code, the name in lower camel case** (`PET_COUNT` → `petCount`), the
  contract's enums included. The framework's `Coded` (`br.com.wdc.framework.commons.lang.Coded`, `code()` alone)
  gives other codes. The pet shop's `Coded` went, and with it `Coded.inAddress` and `RootKeys.codeOf`: a key reads
  with `intent().getParameterAsEnum(name, Type.class, byDefault)` and writes `intent().setParameter(name, constant)`,
  `null` for the default. Only `PetTab` (`medical_notes`) and `Period` (`7d`) keep codes of their own; the others'
  were the rule's already.
  - A contract's enum was written by its name (`?cl-situation=DEBTOR`); it is now `debtor`. An address kept from
    before reads that parameter as none.
- **A list's order is typed terms** (`SortTerm<F>`, the framework's, in place of the pet shop's own):
  - an enum of the fields per list in the contract (`CustomerStructs.CustomerSort`...), of the same names as the
    criteria's `Field`, read by `sortList` (an unknown field is refused before the implementation), and mapped with
    `SortTerm.as`, with no `switch`; `SortFieldsTest` maps each constant of each list;
  - the scopes and the events carry the terms (`FormParam.asSort`), and the views' grid takes and hands back the
    contract's `{ field, descending }`, each column naming the field it orders by (`sortBy`);
  - the address holds them by code (`balance:desc,name`), as before: `getParameterAsSort`, `setSortParameter`;
  - the stock's order, the screen's own, is the presentation's `StockSort`.
- **The languages are the catalog's enum,** `PetshopMessages.Language`: the ambient's, and the switches over the
  translated columns and the collations.

