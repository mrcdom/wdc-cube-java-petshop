# The development environment

What the build expects besides this repository, until the framework is published on Maven Central.

## The framework's jars

`io.github.mrcdom.wdc.java:framework-*:2.0.0` in the local Maven repository (`~/.m2`). Until it is published, build
it from the framework's checkout:

```bash
cd <wdc-cube-java>/fontes/br.com.wdc.framework
mvn clean install -DskipTests
```

The version stays at 2.0.0 while it is not published: each change of the framework is installed again.

## The framework's clone

The web client takes the bridges' TypeScript sources (`remote.bridge`, `remote.bridge.solid`) from a **read-only clone
of the framework, on `main`**, through Vite aliases and `tsconfig.json` paths. `PetshopCodegen` reads the framework's
sources there too. The build expects it at:

```
.claude/vendor/wdc-cube-java
```

The folder is the working environment's, and is not versioned (`.gitignore`).

- It is a clone, not a `git worktree` of the framework's checkout: a worktree on `main` would keep that checkout from
  opening `main`, and the clone writes nothing into the framework's repository.
- It is kept apart from the framework's own checkout, which changes branch while the framework is being worked on.
- The Java does not come from it: the jars come from `~/.m2`.
- The bridges' dependencies (`@noble/*`, `solid-js` for development) are in the `node_modules` of the clone's pnpm
  workspace.

### Making it

```bash
git clone <wdc-cube-java> .claude/vendor/wdc-cube-java
cd .claude/vendor/wdc-cube-java/fontes
pnpm install --frozen-lockfile --filter "wdc-cube-java-remote-bridge-solid..."
```

### Updating it

After a merge on the framework's `main`:

```bash
cd .claude/vendor/wdc-cube-java
git pull --ff-only
cd fontes
pnpm install --frozen-lockfile --filter "wdc-cube-java-remote-bridge-solid..."
cd br.com.wdc.framework && mvn -o clean install -DskipTests
```

Run a `clean` build after a pull. A pull keeps the files' dates, so an incremental build can leave a module's classes
behind its sources.

Then write the clone's commit (`git rev-parse HEAD`) in `.github/workflows/ci.yml`, the `ref` of the framework's
checkout, in the same commit as what the pet shop changes to adopt it. The CI builds that commit, never the tip of the
framework's `main`: a change there does not break the pet shop until it is adopted here.

To check the bridges: `pnpm run typecheck && pnpm test` in
`fontes/br.com.wdc.framework/br.com.wdc.framework.cube.remote/remote.bridge.solid`.

Once the framework is published, the jars come from Maven Central. The clone is then needed only while the bridges are
taken from sources.

## Ported once from the TypeScript pet shop

Some files were written once from the
[TypeScript pet shop](https://github.com/mrcdom/wdc-cube-typescript-petshop)'s sources, by scripts of the working
environment that are not versioned. From then on, the files below are the source:

- the text catalog, `petshop.i18n/src/main/catalog/<language>/<subject>.json` (ADR 0004);
- the seed's data tables, the vocabulary its generation draws from:
  `petshop.scripts/src/main/resources/br/com/wdc/petshop/scripts/seed/*.json`;
- the seed's golden record, `petshop.tests/src/test/resources/br/com/wdc/petshop/tests/seed-golden.json`. For a fixed
  anchor it holds each table the TypeScript seed generates: the count, a digest of the lines and the first lines.
  `SeedGoldenTest` checks that the Java seed generates the same.

## The code's analysis

`./work/bin/sonar.sh` runs SonarQube Community 26.12 in Docker (the compose profile `quality`, on `127.0.0.1:9010`; the
port 9000 is often taken). On its first run it changes the server's `admin` password to one of its own and makes an
analysis token, both in `work/config/` (`sonar.admin`, `sonar.token`, never committed). The Java is analysed by the
Maven plugin, the web client by `@sonar/scan` on the host (the scanner's Docker image has no room for the TypeScript
analysis beside the server in Docker's memory, and does not see the framework's clone). `docker compose --profile
quality down -v` drops the server's data; the next run makes it again.

The quality gate "Patas & Cia" is the server's default, rebuilt on each run from `quality/sonar-rules.json`'s `gate`
(each condition with why): it fails on any issue, a security hotspot not reviewed, or more than 3% duplicated lines,
over the whole code. There is no coverage condition: no coverage report is sent. The script prints each project's
verdict, with the conditions that failed, and puts it at the top of `work/tmp/sonar/issues.md`; a gate that failed
fails nothing else.

### In the IDE

SonarQube for IDE (once SonarLint) shows the same findings while one edits, in its connected mode: it takes the
profiles "Patas & Cia" from the local server. In Eclipse:

1. Install "SonarQube for IDE" from the Eclipse Marketplace.
2. Have the server up (`./work/bin/sonar.sh`, or `docker compose --profile quality up -d sonarqube`).
3. Make a user token of its own: `http://127.0.0.1:9010` as `admin` (the password in `work/config/sonar.admin`),
   *My Account → Security*, a *User token*.
4. *SonarQube Bindings* view → *Connect to SonarQube* → *SonarQube Server*, `http://127.0.0.1:9010` and the token.
5. Bind every `petshop.*` Maven project, and the root one, to `petshop`; `petshop.web`, when it is imported, to
   `petshop-web` (its TypeScript needs Node, in *Preferences → SonarQube → Node.js*).

The IDE reads a project's settings on the server, not the analysis' parameters, so `sonar.sh` writes the analysis'
exclusions there too: the pom's `sonar.exclusions` and `sonar.issue.ignore.multicriteria`, and the web's generated
files. A finding of a rule the profile does not have (`java:S1845`, say) is an unbound project's: the IDE's own
defaults. After `sonar.sh` rebuilds the profiles, *Update all project bindings* takes them at once.
