# Architecture decision records

Why the pet shop is the way it is. They cover only what is the pet shop's own; for the rest, the framework's ADRs
(`wdc-cube-java/docs/adr`) apply. A record is not edited once accepted, except to fix a mistake or a link. A
decision that changes one supersedes it with a new record.

| ADR | Decision | Status |
|---|---|---|
| [0001](0001-the-presentation-runs-on-the-server-and-the-views-stay-in-solid.md) | The presentation runs on the server, and the views stay in Solid | Accepted |
| [0002](0002-a-gap-of-the-framework-is-closed-in-the-framework.md) | A gap of the framework is closed in the framework | Accepted |
| [0003](0003-postgresql-only.md) | PostgreSQL only | Accepted |
| [0004](0004-the-catalog-is-ported-from-the-typescript-pet-shop.md) | The catalog is ported from the TypeScript pet shop | Accepted |
| [0005](0005-the-application-is-tested-in-its-layers-not-over-the-transport.md) | The application is tested in its layers, not over the transport | Accepted; complemented by 0011 |
| [0006](0006-a-view-is-a-pure-component-bound-in-one-line.md) | A view is a pure component, bound in one line | Accepted; amended by 0010 |
| [0007](0007-the-views-take-their-classes-from-typed-selectors.md) | The views take their classes from typed selectors | Accepted |
| [0008](0008-a-campaigns-audience-is-a-criterion-over-the-customers.md) | A campaign's audience is a criterion over the customers | Accepted |
| [0009](0009-a-code-is-an-enum-named-on-the-wire-coded-in-the-address.md) | A code is an enum, named on the wire and coded in the address | Accepted |
| [0010](0010-a-modules-views-come-the-first-time-one-is-drawn.md) | A module's views come the first time one is drawn | Accepted; amends 0006 |
| [0011](0011-a-views-layout-is-tested-in-a-browser-still-with-no-server.md) | A view's layout is tested in a browser, still with no server | Accepted; complements 0005 |

New record: copy the shape of an existing one (`# NNNN. <decision as a sentence>`, Date, Status, Context, Decision,
Consequences, and Alternatives considered when there were real ones), take the next number, and add it here.
