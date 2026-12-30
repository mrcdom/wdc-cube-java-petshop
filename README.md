# Patas & Cia

**A complete business system on [wdc-cube-java](https://github.com/mrcdom/wdc-cube-java), and a blueprint for
yours.**

![The dashboard of Patas & Cia](docs/images/dashboard.png)

Patas & Cia runs a fictional chain of four pet shops: the schedule, the owners and their pets, the point of sale and
the cash register, the stock and the purchasing, the campaigns and the reports. Five kinds of users work in it (manager,
front desk, veterinarian, groomer, cashier), each seeing their own sections, in Portuguese, English and Italian. It is
the reference application of wdc-cube-java, an open-source Java architecture for business systems.

## What the architecture gives a business

- **One language, one place for the rules.** The screens' logic, the business rules and the data access are Java, on
  the server. The browser only draws what the server says: no rule written twice, none exposed, none out of step.
- **A user interface that can change without a rewrite.** The screens' logic does not know how it is drawn. The
  framework's own example drives the same logic from React, Flutter, Vaadin, SWT and TeaVM; Patas & Cia draws it with
  Solid.
- **Every screen tested without a browser.** The tests open each screen, click and type as a user does, and check what
  it shows and what it stored, inside the build, on every change.
- **An API with no extra work.** Each of the 96 operations behind the screens is also a documented REST endpoint
  (OpenAPI), ready for integrations, mobile apps and partners.
- **Quality that is measured.** Zero issues on the static analysis' quality gate; the database work of each screen held
  to its number by the tests; the accessibility of every view checked against WCAG 2.1 AA.
- **Secure by construction.** Nothing the browser holds decides anything; each operation checks who may do it; the
  sign-in proves the password without sending it (SCRAM); each connection agrees on its own key, and the sensitive
  values travel encrypted with it.
- **Lean to run.** One Java process and a PostgreSQL database. The framework measured about 1.1 MB per active user, so
  thousands of users fit on one server ([the analysis](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/throughput-and-memory-analysis.md)).

## Start a new system, or renew an old one

**New.** Start from what Patas & Cia already has in place: the modules, the conventions, the sign-in and the roles,
the three languages, the design tokens, the tests at every layer, the continuous integration and the quality gate.
Your team writes the screens and the rules of your business.

**Renewal.** The model fits the systems of forms, lists and workflows that companies built in Swing, JSF, Struts,
Delphi or Oracle Forms. Each old screen becomes a presenter with the state it shows; the data stays in a relational
database, read through jOOQ; the screens move one at a time. Patas & Cia itself was ported from a TypeScript single-page application, slice by
slice, keeping its views.

## Where it fits

| It fits | It does not |
|---|---|
| Back-office and line-of-business systems: many screens, many roles, real rules | Public content sites that need search engines to index each page |
| Teams that know Java and want one stack from the database to the screen | Applications that must work offline |
| Systems that also need an API for integrations | Users on links so slow that a round trip to the server is felt on each click |

## In numbers

| | |
|---|---|
| Sections | 15, for 5 profiles, in 3 languages (1,784 texts) |
| Operations | 96, each a REST endpoint |
| Screens' logic | 75 presenters, 46 navigable places, all in Java on the server |
| Database | 41 tables on PostgreSQL; no screen reads row by row |
| Tests | 289 on the server (screens, operations, data), 215 on the views (with accessibility) |
| Static analysis | 0 issues, quality gate passed (SonarQube) |

<p>
  <img src="docs/images/schedule.png" alt="The schedule" width="32%">
  <img src="docs/images/reports.png" alt="The reports" width="32%">
  <img src="docs/images/stock.png" alt="The stock" width="32%">
</p>

## Next steps

- **See it running:** [docs/running.md](docs/running.md), a handful of commands once the framework is installed.
  Every demonstration user signs in with the password `petshop`.
- **For developers:** the architecture, a feature followed end to end and the practices behind the code, in
  [docs/](docs/README.md).
- **The framework:** [wdc-cube-java](https://github.com/mrcdom/wdc-cube-java), its guides and its decision records.

MIT licensed ([LICENSE](LICENSE)), by WeDoCode.
