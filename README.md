# Patas & Cia, a pet shop with wdc-cube-java

This is the internal system of a fictional chain of four pet shops, and the **reference application of
[wdc-cube-java](https://github.com/mrcdom/wdc-cube-java)**.

- The presentation (places, presenters, scopes) runs **on the server, in Java**.
- The views run in the browser, in **Solid 2 + Kobalte**.
- The two talk over the framework's bridge/skeleton protocol (WebSocket).

The application is ported from the
[TypeScript pet shop](https://github.com/mrcdom/wdc-cube-typescript-petshop), which runs the same screens with the
presentation in the browser.

> **Status: foundation (phase 0).** Already in place:
> - the Maven build over the framework;
> - the text catalog in pt-BR, en-US and it-IT;
> - the design tokens, with the dark theme and the compact density;
> - the server, with its health checks and its schema migrations over PostgreSQL.
>
> The screens come next.

## Prerequisites

- Java 25 and Maven 3.9 or newer.
- Docker (or Colima), for PostgreSQL 19.
- The framework `io.github.mrcdom.wdc.java:framework-*:2.0.0` in the local Maven repository, and its read-only clone
  in `.opencode/vendor/wdc-cube-java` for the web build. Until the framework is published, both are made as
  [docs/development.md](docs/development.md) says.

## Run

```bash
docker compose up -d db                     # PostgreSQL on 127.0.0.1:5433
cd sources && mvn clean install             # build and tests (the tests use the same server)
cd .. && ./work/bin/start-server.sh         # http://localhost:8080/health/ready
```

The server reads `work/config/application.toml`. Without a configured `security.jwt.secret`, it makes one on its
first start and keeps it in `work/config/jwt.secret`.

## Structure

| Path | What it holds |
|---|---|
| `sources/petshop.design` | Design tokens (W3C format) and their generated Java and CSS |
| `sources/petshop.i18n` | The text catalog (`<language>/<subject>.json`) and the generated `Messages` |
| `sources/petshop.domain` | The work directory and configuration (`PetshopConfig`); later the entities and rules |
| `sources/petshop.scripts` | The generators' configuration (`PetshopCodegen`) and the schema (`DBCreate`) |
| `sources/petshop.backend` | The server (Javalin), as a fat JAR |
| `sources/petshop.tests` | Tests |
| `sources/petshop.web` | The web client (Solid); for now its generated texts and tokens |
| `work/` | Runtime folder: configuration, start script, data, logs |
| `docs/` | Architecture notes and decision records |

## License

MIT, see [LICENSE](LICENSE).
