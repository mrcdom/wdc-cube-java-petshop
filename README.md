# Patas & Cia, a pet shop with wdc-cube-java

This is the internal system of a fictional chain of four pet shops, and the **reference application of
[wdc-cube-java](https://github.com/mrcdom/wdc-cube-java)**.

- The presentation (places, presenters, scopes) runs **on the server, in Java**.
- The views run in the browser, in **Solid 2 + Kobalte**.
- The two talk over the framework's bridge/skeleton protocol (WebSocket).

The application is ported from the
[TypeScript pet shop](https://github.com/mrcdom/wdc-cube-typescript-petshop), which runs the same screens with the
presentation in the browser.

## What it does

Fifteen sections, each offered to the profiles that use it:

- **Dashboard:** today's visits and occupancy, the sales, the month's goal, the campaigns on air, the stock's alerts.
- **Schedule:** a day or a week by professional; drag a visit to move it, or book a new one in five steps.
- **Owners and Pets:** the records, with their pets, vaccines, medical notes, photos and attachments.
- **POS, Sales and Cash register:** the sale with its payments and receipt, the day's sales, a register's opening,
  withdrawals and closing.
- **Services, Products, Stock and Suppliers:**
  - the price table by size;
  - the catalog, with its facets, a CSV import and a category editor drawn as a graph;
  - the stock by store, its movements and counts;
  - the purchase orders.
- **Campaigns:** the e-mail in a rich editor, the audience with its total and sample, the scheduling.
- **Reports and Breeds:** nine reports (maps, treemaps, sunbursts, a referrals network, the basket), and the species
  and breeds as a tree.
- **Settings:**
  - a store's details, hours and holidays;
  - the users and profiles;
  - the reader's appearance: theme, density, font and language.

The interface speaks **Portuguese (Brazil), English and Italian**; money is always BRL.

## Prerequisites

- Java 25 and Maven 3.9 or newer.
- Node.js 24 and pnpm 12, for the web client.
- Docker (or Colima), for the development database, PostgreSQL 19 (the tests bring their own).
- The framework `io.github.mrcdom.wdc.java:framework-*:2.0.0` in the local Maven repository. Its read-only clone must
  also be in `.opencode/vendor/wdc-cube-java`, for the web build. Until the framework is published, make both as
  [docs/development.md](docs/development.md) says.

## Run

```bash
docker compose up -d db                                  # PostgreSQL on 127.0.0.1:5433
cd sources && mvn clean install                          # build and tests (on a PostgreSQL of their own)
cd petshop.web && pnpm install && pnpm build && cd ../..  # the web client, into work/frontend/remote.web
./work/bin/start-server.sh                               # http://localhost:8080
```

On its first start the server creates the schema and loads the demonstration data into the empty database. The data
is generated for that day.

Every user signs in with the password `petshop`:

| User | Profile |
|---|---|
| `ana` | manager of every store |
| `bruno` | front desk |
| `carla` | veterinarian |
| `davi` | groomer |
| `elisa` | cashier |

The server reads `work/config/application.toml`; `application.local.toml`, next to it and never committed, overrides
it. Without a configured `security.jwt.secret`, the server makes one on its first start and keeps it in
`work/config/jwt.secret`.

### In a container

The image packs the server and the web client as built above, because the framework is not published yet:

```bash
docker compose --profile server up -d --build            # http://localhost:8080 (PETSHOP_PORT to change it)
```

### Back to the demonstration's data

Restoring the data is the server's operation, not a screen's. Every change goes, and everyone signs in again. Stop
the server first, then:

```bash
./work/bin/restore-data.sh                                # asks first; --yes for a scheduled restore
docker compose --profile server run --rm server --restore-data   # the same, in the container
```

A public demonstration can run it every night from a scheduler, between stopping and starting the server. The same is
done by `java -jar petshop.backend-1.0.0-server.jar --workdir=<folder> --restore-data`.

### In production

In `[server]` of the configuration:

- **`requireTls = true`:** a page's socket is refused unless it came over HTTPS. A proxy that ends TLS goes in
  `trustedProxies`, and its `X-Forwarded-Proto` is believed.
- **`sessionsPerAddress` and `sessionInitsPerMinute`:** the limits per client address, 50 and 60 by default. They
  count per instance; behind several instances, limit `/api/session/init` at the proxy.
- **`allowedOrigins`:** the other sites whose pages may open a socket. A page of the server's own origin always may.

## The API

Every action is also an HTTP endpoint under `/api`. Their OpenAPI document is served at `/openapi.json` and committed
in [docs/openapi.json](docs/openapi.json). A client signs in through the session's endpoints (`POST /api/auth/challenge`,
then `POST /api/auth/login`), and sends the access token as `Authorization: Bearer`.

## Tests

The pet shop is tested in its layers ([ADR 0005](docs/adr/0005-the-application-is-tested-in-its-layers-not-over-the-transport.md)):

| What | How | Where |
|---|---|---|
| The presentation: the presenters on the framework's test host, the actions, the repositories, the server's composition | `cd sources && mvn install` | `petshop.tests` |
| The views, each over states the test writes, with their accessibility (axe) and the design tokens' contrast | `cd sources/petshop.web && pnpm test` | `petshop.web/test` |

Nothing else runs over the bridge: carrying a scope to its view and an event to its scope is the framework's, and the
framework tests it. The Java tests bring their own PostgreSQL: an embedded one, of the compose's version, started for the run with no
Docker. The demonstration's data is made once, and each test gets a copy of it, dropped at its end; they never touch
the development database. `PETSHOP_TEST_PG_URL`, `PETSHOP_TEST_PG_USER` and `PETSHOP_TEST_PG_PASSWORD` use an
external server instead.

The CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)) runs both, after building the framework from its `main`.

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
| `sources/petshop.scripts` | The generators' configuration (`PetshopCodegen`), the schema (`DBCreate`, `DBRestore`) and the seed |
| `sources/petshop.backend` | The server (Javalin), as a fat JAR (`petshop.backend-1.0.0-server.jar`) |
| `sources/petshop.tests` | Tests: generated files, repositories, actions, presenters, the seed, the server |
| `sources/petshop.web` | The web client: Solid 2 + Kobalte views of the remote presentation |
| `work/` | Runtime folder: configuration, start and restore scripts, data, logs, the web builds |
| `deploy/docker/` | The container image and its configuration |
| `docs/` | Architecture notes, decision records, the OpenAPI document and the development environment |

## License

MIT, see [LICENSE](LICENSE).
