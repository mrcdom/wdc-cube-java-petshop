# Patas & Cia, a pet shop with wdc-cube-java

This is the internal system of a fictional chain of four pet shops, and the **reference application of
[wdc-cube-java](https://github.com/mrcdom/wdc-cube-java)**.

- The presentation (places, presenters, scopes) runs **on the server, in Java**.
- The views run in the browser, in **Solid 2 + Kobalte**.
- The two talk over the framework's bridge/skeleton protocol (WebSocket).

The application is ported from the
[TypeScript pet shop](https://github.com/mrcdom/wdc-cube-typescript-petshop), which runs the same screens with the
presentation in the browser.

> **Status: the database is ported (phase 2 done); the screens come next.** Already in place:
> - the foundation: the Maven build over the framework, the text catalog in pt-BR, en-US and it-IT, the design tokens
>   (with the dark theme and the compact density), the server with its health checks and schema migrations;
> - the shell: the presentation on the server and the Solid views in the browser, with sign-in, the menu of each
>   profile, the unit switch, the tour, and the session surviving a reload, the Back button and a reconnection;
> - the database: species and breeds; customers, pets, vaccines and medical notes; services and the schedule; the
>   catalog (categories, suppliers, products) and the stock; purchase orders; sales and the cash registers;
>   campaigns; stored files. The TypeScript pet shop's demonstration data is generated again, record for record.
>
> Next: the screens, section by section.

## Prerequisites

- Java 25 and Maven 3.9 or newer.
- Node.js and pnpm, for the web client.
- Docker (or Colima), for PostgreSQL 19.
- The framework `io.github.mrcdom.wdc.java:framework-*:2.0.0` in the local Maven repository, and its read-only clone
  in `.opencode/vendor/wdc-cube-java` for the web build. Until the framework is published, both are made as
  [docs/development.md](docs/development.md) says.

## Run

```bash
docker compose up -d db                                  # PostgreSQL on 127.0.0.1:5433
cd sources && mvn clean install                          # build and tests (the tests use the same server)
cd petshop.web && pnpm install && pnpm build && cd ../..  # the web client, into work/frontend/remote.web
./work/bin/start-server.sh                               # http://localhost:8080
```

On its first start the server creates the schema and loads the demonstration data into the empty database. Every
user signs in with the password `petshop`: `ana` manages every unit, `bruno` is at the front desk, `carla` is a
veterinarian, `davi` a groomer, `elisa` a cashier. A database seeded by an earlier version gets the new tables but
not their data: start it again empty with `docker compose down -v && docker compose up -d db`.

The server reads `work/config/application.toml`. Without a configured `security.jwt.secret`, it makes one on its
first start and keeps it in `work/config/jwt.secret`.

## Structure

| Path | What it holds |
|---|---|
| `sources/petshop.design` | Design tokens (W3C format) and their generated Java and CSS |
| `sources/petshop.i18n` | The text catalog (`<language>/<subject>.json`) and the generated `Messages` |
| `sources/petshop.domain` | The entities, their criteria and repository contracts, one package per entity |
| `sources/petshop.persistence` | The repositories over jOOQ and PostgreSQL, and the generated schema classes |
| `sources/petshop.api` | The actions' contract, a package per subject |
| `sources/petshop.api.impl` | The actions' implementations |
| `sources/petshop.presentation` | The application: places, presenters, keys and scopes, running on the server |
| `sources/petshop.remote` | The remote host: one application per page in the browser, over WebSocket |
| `sources/petshop.scripts` | The generators' configuration (`PetshopCodegen`), the schema (`DBCreate`) and the seed |
| `sources/petshop.backend` | The server (Javalin), as a fat JAR |
| `sources/petshop.tests` | Tests: generated files, presenters, repositories, the seed, the server |
| `sources/petshop.web` | The web client: Solid 2 + Kobalte views of the remote presentation |
| `work/` | Runtime folder: configuration, start script, data, logs, the web builds |
| `docs/` | Architecture notes, decision records and the development environment |

## License

MIT, see [LICENSE](LICENSE).
