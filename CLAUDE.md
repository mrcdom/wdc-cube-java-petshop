# CLAUDE.md

Guide for working in this repository.

## What it is

**Patas & Cia**, the pet shop of a chain of four branches. It is the **reference application of wdc-cube-java**
(`/Users/mrcdom/Works/WeDoCode/wdc-cube-java`), ported from the TypeScript pet shop
(`/Users/mrcdom/Works/WeDoCode/wdc-cube-typescript-petshop`):

- the presentation (places, presenters, scopes) runs **on the server, in Java**;
- the views are **Solid 2 + Kobalte** in the browser;
- the two talk over the framework's **bridge/skeleton protocol** (WebSocket).

The project has two aims: **evolving the framework** (a gap is solved in the framework, with an ADR, never worked
around here) and **being its reference implementation** (the framework's conventions, without exceptions).

Language of the repository: **English** (code, identifiers, comments, docs, commits). On-screen text lives in the
catalog, in **pt-BR, en-US and it-IT**; money is always BRL.

**Follow the framework's `CLAUDE.md` and ADRs** for everything they cover: presenters, scopes, events, keys, actions,
entities, criteria, repositories, transactions, security, and the generated contract, texts and tokens. This file adds
only what is the pet shop's own.

## Layout

- `sources/`: the Maven build (`br.com.wdc.petshop:*`, Java 25, framework `io.github.mrcdom.wdc.java:framework-*:2.0.0`
  from `~/.m2`). **Build from here.** The modules:

  | Module | Holds |
  |---|---|
  | `petshop.design` | `src/main/tokens/tokens.json` (+ `tokens.dark.json`, `tokens.compact.json`) and the generated `PetshopTokens` |
  | `petshop.i18n` | `src/main/catalog/<language>/<subject>.json`, `Message`, and the generated `PetshopMessages` and `Messages` |
  | `petshop.domain` | `PetshopConfig` (the work directory), `PetshopTransactions`, `Profile`, and one package per entity (`unit`, `user`: `Xxx`, `XxxCriteria`, `XxxRepository`) |
  | `petshop.persistence` | the repositories over jOOQ (`*RepositoryImpl`, the generated `scheme`), `PetshopDSLContext`, `PetshopRepositoryBootstrap`, the users the sign-in reads (`PetshopAuthUsers`) |
  | `petshop.api` | the actions' contract, a package per subject (`profile.ProfileQuery`), and `PetshopApi.ALL` (with the framework's session actions) |
  | `petshop.api.impl` | one implementation per action, `XxxApiImpls` per subject, `PetshopApiImpls` (the registry, the local runner) |
  | `petshop.presentation` | `PetshopApplication` (places, the page's scope, dialogs, the session), the presenters, keys and scopes under `presenter/` (`account`, `restricted` with one package per section), and the components several screens host under `component/` (child presenters: the period, customer and product pickers, the address form) |
  | `petshop.remote` | the remote host: `PetshopRemoteApplication` (one per page in the browser), `PetshopRemoteHost` (the WebSocket, `/api/session/init`, following the users' sessions) |
  | `petshop.scripts` | `PetshopCodegen` (the generators' configuration, jOOQ from a scratch PostgreSQL), `DBCreate` (the schema by recorded migrations: `Migration0001Baseline`, then the framework's `AuthTables`), `Seed` |
  | `petshop.backend` | the server: Javalin, the connection pool, the sign-in, the remote host, the web builds of `work/deployment/<folder>` at `/<folder>/` (`/` goes to `remote.web`), the actions at `/api` and `/openapi.json`, the health checks (fat JAR) |
  | `petshop.tests` | the guards of the generated files, the presenters on the test host, the REST actions, the server's composition |
  | `petshop.web/` | the web client: Solid 2 + Kobalte views of the remote presentation (`src/views`, the UI kit in `src/components/ui`, the styles' selectors in `global-sel.ts` and each module's `xxx-sel.ts`), the bridges from the vendor clone's sources (Vite aliases), the generated contract (`src/generated/contract`), texts and tokens; built into `work/deployment/remote.web` |

  The rule `no-server-code` (enforcer) keeps the server's code out of a module that sets
  `petshop.serverCodeAllowed` to `false` (`petshop.design`, `petshop.i18n`, the actions' contract `petshop.api` and
  `petshop.presentation`).
- **An action's members** follow the framework's ADR 0119.
- **An action's records are `@JsonRecord`** (framework ADR 0134): their `CODEC` is the generated one
  (`<EnclosingTypes><Name>Codec.INSTANCE`, written into `target/generated-sources` while `petshop.api` compiles), its
  components boxed; none is by hand. A change's list that a client may leave out to keep it is
  `@JsonField(nullable = true)`: absent or `null` reads as `null` ("the same"), `[]` as none (`SaleChanges.items`,
  `OrderChanges.items`).
- **An action's implementation** follows the framework's ADR 0120: what several of a subject's implementations share
  is in package-private support classes prefixed `Aux`, one role each; what every subject needs is in `api.impl`
  itself (`Blocks`, `UserUnits`). Every one is made for each call (framework ADRs 0137, 0139): an
  `ApiCall`, registered by its factory (`register(Xxx.CONTRACT, XxxImpl::new)`), its `repos`, and its `context` when `run`
  reads it, final fields set in its constructor, which reads nothing from the database (the call's transaction is not open yet) and
  decides who may first (framework ADR 0158): `context.requireRole(Xxx.ROLES)` or `context.requireUser()` on its first
  line, the caller kept in a final field when `run` reads it (`user`, `caller`), so a refusal opens no transaction;
  its steps instance methods that read them, with no parameter to hand them on. One that needs nothing of the context is made by
  `_ -> new XxxImpl()` (`PasswordRecoverImpl`). Its `run` reads as the action's steps (check, read, decide, write, answer): a part with
  a purpose of its own is a method named for what it gives (`todaysVisits`, `paidSales`, `draftOf`, `customerOf`), its
  comment become its Javadoc; what `run` reads from the database (a report's scope) goes to them as a parameter, never
  a field set after the constructor. The checks keep their order: the first failure is the answer.
- **A fluent bean reads as a list** (a projection, a criteria, an action, a record written): with two `withXxx` or
  more, `new Unit()` alone on its line and each call on one of its own below, the first too; with one, all on one line
  (`new Pet().withId(PV.i64)`), unless it passes 120 columns. A criteria declared so sets every field by its
  `withXxx` (framework FR-46): a value, `withUnitId(unitId)`; any other condition, `withStart(start -> start.ge(day))`,
  two on a field two lines; a test with no argument, `withParentId(Criterion::isNull)`. Each criteria gives each field
  that `withXxx(Consumer<…> condition)` beside its value's, `return Criteria.with(this, start, condition);` (framework
  ADR 0136); a criterion of the pet shop's overrides `or()` and `and()` to return its own type (`WordsCriterion`), so
  `search -> search.or().words(text)` chains. The getters (`start()`) are the repositories'. A projection's values are `PV`'s (framework ADR 0135,
  `import static …ProjectionValues.PV`). A projection that takes five lines or more in a query has a name: a
  `xxxProjection()` beside the method that reads it (`detailProjection`, `AuxVisitRows.rowProjection`), with what it
  reads in its Javadoc, and the query asks for it by name. The formatter keeps the lines as they are
  (`join_wrapped_lines` off), so the rule is the code's, not the formatter's.
- **Entities have no codec** (framework ADR 0109): an entity package holds `Xxx`, `XxxCriteria` and `XxxRepository`.
- **The request's ambient** (`PetshopAmbient`: language, reference day, the stock's unit; framework ADR 0111, pet shop
  D25): a repository that reads or writes what depends on it is an `AmbientRepository`, and so is one whose mapping
  reaches such a field through a relation (an order's items reach the product's translated name). Its `BEAN` answers in the
  defaults, and `XxxRepository.BEAN.get().with(ambient)` is a copy bound to a request's. The impl extends
  `AmbientRepositoryImpl` and asks `QUERY.withAmbient(ambient())`. An action reaches every repository through the
  request's `Repos` (`api.impl`, D76): the implementation's `this.repos`, made in its constructor, `this.repos.pets()`
  bound to the ambient, and the `Aux` that help it take `repos`, never the ambient nor a `BEAN`.
- **Transactions** (framework ADR 0009): a write action runs in the module's transaction by the framework's hand;
  an implementation or a repository never demarcates. `PetshopTransactions` is JDBC's by default, JTA's (Narayana, the
  pool over PostgreSQL's XA driver) with `database.transaction = "jta"` (`JtaSupport`, `DataSourceSupport`), the code the
  same in both. `TransactionsTest` holds the rules; `-Dpetshop.test.transaction=jta` runs the suite on JTA, as the CI
  does after the plain run.
- **Days and moments are written as the columns keep them** (framework ADRs 0142, 0145): the generated columns
  bind a day and a wall-clock time with no zone (`Zoneless`), and the data guard cuts a moment at its column's
  digits (the second, for the pet shop's `TIMESTAMP(0)`), so a write takes `LocalDateTime.now(this.context.clock())`
  as it is; a cut to the minute is a choice of the screen (a visit's time). A day or a moment bound by hand, with no
  column, is `Zoneless.value(...)`; an answer is read back from the database, never the value written.
- **Reading many rows**: a set bounded by its nature (a customer's pets, the units, a week of a unit's visits) is one
  `fetch(criteria)`, the repositories' cap (`RowCap`, 1000) its guard: past it the fetch refuses, it never cuts. A set
  that is not bounded is not read whole: it is summed or picked in the database (a repository's totals, an
  `INSERT … SELECT`), read by the keys at hand (`Blocks.ofKeys`), or paged in the contract (`fetchPage`, a
  `XxxPage`; the repository's `fetchAndCount` over its `QUERY`, the page and its total in one statement). A
  limit is a choice of the screen ("the 5 newest"), never the cap.
- **No read per row**: what a row needs of another table comes in the same query, the projection's (a related bean, a
  list, a derived count: `Breed.petCount`, `Category.productCount`); what many lines name is read by keys at once
  (`Blocks.ofKeys`, `AuxStockMovement.levelsAt`); a panel's counts are one `countEach`, its sums one `sumsEach`. A
  list too large to hold is paged by the action, its sums in the query (the stock). `QueriesTest` counts the
  statements an action runs (`Statements`) and holds each to its number; `ScreensTest`, the actions each screen asks
  for as it opens (`ActionLog`) and their statements.
- **An update sets what changed** (framework ADR 0133): a repository's `update` lists its columns on one
  `ChangedColumns` (`set`, `setIf` for an extra condition, `setAll` for a translated text's columns), with no `if` per
  column, and `execute(where)`; an owned part is rewritten when `columns.changed(XxxRepositoryImpl::partOf)`, by
  `OwnedChildren`. An insert lists them the same on one `NewColumns` (framework ADRs 0149 to 0151), with the update's
  lines: the key by `put`, a related key by `keyOf(Pet::breed, Breed::id)`, a code by `orNull(Enum::name)`, a value
  for none by a plain conversion (`v -> Boolean.TRUE.equals(v)`), a translated text by `setAll` with
  `write(v, true, ambient())`. A child row written by hand cuts its moment with `DataGuardListener.cut`.
- **Codes are enums** (ADR 0009, framework ADR 0123). The actions' contract has its own, nested in the subject's
  `XxxStructs` (`SaleStructs.PaymentMethod`: `CODEC = Codecs.enumOf`, `PARAM = ParamType.enumOf`), and an
  implementation translates the domain's by name (`Codes.as`). An action's `ROLES` is `Profile.roles(...)`; the
  session's roles are read with `Profile.holds(...)`. The screens' codes (a tab, a view, a metric, the theme) are the
  presentation's enums. The address and the browser's store hold an enum by its code, its name in lower camel case
  unless it is the framework's `Coded` (framework ADR 0125): a key reads `intent().getParameterAsEnum(name,
  Type.class, byDefault)` and writes `intent().setParameter(name, constant)`, `null` for the default. A view takes the
  values from the generated contract (`Object.values(X)`, `X.CONST`), never a list of strings, and builds a catalog
  key with `segmentOf(name)` (`i18n.ts`).
- **A list's order is typed terms** (framework ADR 0125): the framework's `SortTerm` over an enum of the list's fields
  in the contract (`CustomerStructs.CustomerSort`, read by `sortList`), of the criteria's `Field` names, mapped with
  `SortTerm.as` (`SortFieldsTest`); the keys read and write it with `getParameterAsSort` and `setSortParameter`,
  a screen takes it with `FormParam.asSort`, and the grid's columns name their field (`sortBy`).
- **The languages** are the catalog's enum, `PetshopMessages.Language` (framework ADR 0124): the ambient's language,
  and the switches over the translated columns and the collations.
- **A form field is one declaration** (framework ADR 0126, D65): `FieldProp`, `field(param, initial)` when it matters
  only to the next event (a save), `liveField(code, param, initial)` when the presenter follows the typing, with its
  reaction `scope.xxx.onInput(this::onXxx)` (`EventBindingTest`). The value is the field's before the reaction runs:
  the reaction writes back only a normalized value (it goes out only when it differs) and marks the form changed. A
  field goes in the form data under its own name (`FormParam.asString("street")`, framework ADR 0127), and its writer
  keeps the view's state too: a view binds it directly, `value={s.street ?? ""} onInput={send.street}`, with no state
  of its own. A view test that types into a field takes its scope from `scoped(...)` (`test/support.tsx`), which writes
  a field back as the bridge does; a presenter test writes with `scope.xxx.input(value)`. A secret is never a field
  nor a prop: it goes ciphered as the value of the event that uses it (`FormParam.ciphered`). An event of several
  values (a row's) stays an event.
- **What a presenter keeps for itself is its own state** (framework ADR 0167): what no view reads and a failed
  navigation must take back (the live tabs, the record as the action answered it, who it tells of a change) is a field of
  the presenter, `private final Prop<CustomerRow> row = state("row")`, never a prop of the scope, whose props all go to
  the browser. The test host writes each scope on show as the remote host does, and fails naming the prop.
  So is whatever `applyParameters`, or what it calls, changes and a later trip reads (what is loaded, `loadedFor`; the
  unit, the period): a plain field keeps the failed trip's value, and the next trip takes the record for loaded. A map
  or a list is replaced, never changed in place. Plain fields are what is given once (the owner, the modal slot), a
  counter that only goes up, and what only an answer or an event changes. The presenters' tests try and undo
  each navigation (`PetshopTestApplication.probe`, framework ADR 0168), and its `release()` fails naming what did not
  come back; `FailedNavigationTest` takes such a trip on every screen: a new one gets its line there.
- **A field's mark goes beside it** (framework ADR 0132): a field that shows what is wrong with it is a
  `MarkedField<…, Message>` (`markedField`/`markedLiveField`), the view reading `s.cpfError`; a form's checks are one
  `FormChecks<Message>` (`atOnce` for a wrong value, `onSubmit` for a required one, `tracks` the other fields,
  `changedIn(scope.dirty)` where an input is a change), and the reactions only normalize. `submit()` on a save,
  `reset()` on a record shown or saved, `check()` after the presenter set fields, `markChanged()` for a part outside the
  fields. What is chosen and not typed (a category, the owner, a list of contacts) keeps a `xxxError` prop, set from
  `isSubmitted()`. A component (the address) keeps its own `FormChecks`.
- **Days are typed** (framework ADR 0131): a key reads `getParameterAsDate`/`AsDateTime`, a scope holds `LocalDate`, a
  field or an event is `FormParam.asDate`, and the view writes an `IsoDate` (`isoOf(date)` of `dates.ts`, or
  `IsoDate.of(text)`; `day("...")` in a test). The moments of the actions' contract (a free slot's) stay its text,
  compared as moments (`IsoTimes`). A list's page is the framework's too (`getParameterAsPage`, `PageCount`, ADR 0130).
- **The species are data** (D62): the rows of `EN_SPECIES`, with their translated names, the one source. The
  application reads them with the profile (`PetshopApplication.species()`); a screen offers them as `SpeciesOption`
  and checks a choice against them, and the views word one by its name. No list of species in the code, and no
  catalog key per species.
- **Translated texts** (`TranslatedColumns`): three columns, `NAME` (English, the default), `NAME_PT` and `NAME_IT`.
  A read and a criterion take the ambient's language, falling back to the default. A write goes to the language's
  column, and a new record also fills the default.
- **The seed** is a faithful port of the TypeScript pet shop's (D12), loaded into an empty database. Its data tables
  (the vocabulary it draws from) are written once by `.claude/tools/port-seed-data.mjs` into
  `petshop.scripts/src/main/resources/.../seed/*.json`; the script also records the golden file `SeedGoldenTest`
  compares with (`port-seed-data.mjs golden`). The generation is ported by hand, and loads in batches through
  jOOQ (`SeedTaxonomy`, ...).
- **Demonstration users:** the 24 of the TypeScript pet shop (`ana` manager of every unit, `bruno` front desk,
  `carla` veterinarian, `davi` groomer, `elisa` cashier, …), password `petshop`, seeded into an empty database.
- `work/`: the runtime folder. It holds `config/` (`application.toml`, `logback.xml`; `application.local.toml` and
  `jwt.secret` are never committed), `bin/start-server.sh`, and `data/`, `log/`, `tmp/`, `deployment/`.
- `compose.yaml`: the development database, PostgreSQL 19 on `127.0.0.1:5433`.
- `quality/sonar-rules.json`: the project's changes to the Sonar way (each with why), which `work/bin/sonar.sh` applies
  to the local SonarQube's profiles "Patas & Cia".
- `docs/`: the pet shop's architecture notes and ADRs; `docs/development.md`, what the build expects besides the
  repository (the framework's jars and its clone).
- `.claude/`: the working environment of the AI sessions, **not versioned** (`.gitignore`); the project depends
  on nothing in it except the framework's clone in `vendor/`, which the build reads (`docs/development.md`):
  - `plan/`: the plan, in Portuguese;
  - `requests/`: the requests made to the framework, and its reports;
  - `tools/`: scripts used once, such as the ports of the catalog and of the seed's data;
  - `vendor/`: a read-only clone of the framework, from which the web build takes the bridges' TypeScript sources.
- `.mcp.json`: the MCP servers of the AI sessions in this workspace (Playwright, for the browser checks; its files go to
  `.playwright-mcp/`, not versioned).

## Build & run

```bash
export JAVA_HOME=$JAVA25_HOME
docker compose up -d db                       # the development database (the tests bring their own)
cd sources && mvn clean install               # build and tests; fat JAR petshop.backend/target/*-server.jar
./work/bin/start-server.sh [port]             # from the repository root; 8080 by default
curl localhost:8080/health/ready
```

- **How it is tested** (ADR 0005): the presenters on the framework's test host (`ShellTest`; the test application
  runs the actions through their contracts' codecs, as over REST: `PetshopApiImpls.actionsThroughCodecs`; a component
  is tested on a section's presenter as its owner, `ComponentsTest`), each view over scopes its
  test writes (`cd sources/petshop.web && pnpm test`), one test of the server's composition over the WebSocket
  (`RemoteHostTest`). Nothing else runs over the transport, which the framework tests.
- **A view's layout** (ADR 0011): `pnpm test:layout` draws every screen, over literal states and with their real
  styles, in Chromium (`test/layout/`; once, `pnpm exec playwright install chromium`), with no server. It holds what only
  a browser computes, at 1440 px, in the three languages: the grids' column titles, the buttons, the tabs and the labels
  whole, and each grid within the page. A new screen gets its state in `test/layout/screens/` (`with-grids.tsx` or
  `without-grids.tsx`), which the test fails without.
- **A view** (ADR 0006): the pure component `XxxScreen` (props `scope: XxxState`, `send: XxxEvents`, a `Pick` of the
  generated emitter; `draw` when it draws child views), the one-line binding `XxxView`
  (`<XxxScreen {...bridge.bindView(props, XxxEmitter)} />`), a row in its module's `registry.ts`, its name in the module's
  `views.ts`, and its test over a literal state with a recording `send` (`test/support.tsx`).
- **A module's views come on demand** (ADR 0010): `views.ts` is a script of its own, fetched the first time one of its
  views is drawn, and only the module's `registry.ts` names it, in `onDemand(() => import("./views"))`. The
  registry names a scope by its id (`PetListId`, of `PetListScope.id.ts`; framework ADR 0171), never by its emitter. The page's frame
  (`FRAME` in `views/registry.ts`) is what comes with the page. A new module adds its two files and its line in
  `views/registry.ts`; `test/onDemand.test.tsx` fails when a module's view or emitter is back in the first script.
- **Tests and the database** (`TestPostgres`, `TestDatabase`): the run's PostgreSQL is embedded
  (`io.zonky.test:embedded-postgres`, binaries of the compose's version), started once on a free port and stopped at
  the end; no Docker. The schema and the demonstration's data are made once, in the run's template, and each test's
  database (`petshop_test_<random>`) is a copy of it, dropped at its end (`TestDatabase.empty()` for one with
  nothing). `PETSHOP_TEST_PG_URL`, `PETSHOP_TEST_PG_USER` and `PETSHOP_TEST_PG_PASSWORD` use an external server
  instead (to look into a test's data).
- **Accessibility** (ADR 0005): every view test ends with axe over what it drew (`test/support.tsx`, the WCAG 2.1 AA
  rules a view can be held to); the contrast is the design tokens', checked pair by pair in both themes
  (`test/tokens.test.ts`). No test runs the server with a browser.
- **The demonstration's data again:** `./work/bin/restore-data.sh` (the server stopped; `--yes` skips the question), or
  the JAR's `--restore-data` (`DBRestore`). A server's operation, never a screen's (D54).
- **The web client:** `cd sources/petshop.web && pnpm install && pnpm build` (into `work/deployment/remote.web`, served
  at `/remote.web/`); `pnpm typecheck`; `pnpm dev` (port 5183, proxying `/api` and `/dispatcher` to
  `PETSHOP_SERVER`, `http://127.0.0.1:8080` by default). The bridges need the vendor clone's install:
  `pnpm install --frozen-lockfile --filter "wdc-cube-java-remote-bridge-solid..."` in its `fontes/`.
- **The code's analysis** (D71): `./work/bin/sonar.sh [java|web]` starts the local SonarQube (compose profile
  `quality`, `127.0.0.1:9010`), rebuilds its profiles and the quality gate "Patas & Cia" from `quality/sonar-rules.json`,
  analyses the Java and the web client, and writes what it found and the gate's verdict to `work/tmp/sonar/issues.md`.
  It reports, it fails no build. The gate fails on any issue, a security hotspot not reviewed, or more than 3%
  duplicated lines, over the whole code: the project is at zero, so the analysis stays there. A rule the project
  disagrees with is changed in `quality/sonar-rules.json`, with why; one place where a rule does not hold gets an
  exception there, `@SuppressWarnings("java:Sxxx")` or `// NOSONAR`, with why. The IDE's SonarQube for IDE binds to it
  (connected mode, the projects `petshop` and `petshop-web`; `docs/development.md`), and the exclusions are on the
  server too, so it shows what the analysis does.
- **Generated files** are committed. `GeneratedFilesTest` fails while one is stale. To write them again:
  `cd sources && mvn -q install -DskipTests && mvn -q -pl petshop.scripts exec:java` (or `-Dexec.args="messages"`,
  `"tokens"`, `"openapi"`, `"contract"`). The jOOQ classes, after a schema change: `-Dexec.args="jooq"` (a scratch database on the
  development server, `PETSHOP_PG_URL` to point elsewhere).
- **The framework.** The jars come from `~/.m2`, installed by the framework's own sessions. The vendor clone is
  made and updated as `docs/development.md` says (a `clean` install after each pull). The CI builds the framework at the
  commit `.github/workflows/ci.yml` names, which adopting a newer one writes anew. The framework stays at
  2.0.0 while it is not published. This repository never edits the framework's: a need becomes a request in
  `.claude/requests/`.

## Conventions of the pet shop

- **Catalog keys are dotted camelCase.** A segment named after a code of the domain becomes camelCase:
  - snake_case is joined: `top_up` → `topUp`, `in_progress` → `inProgress`;
  - all capitals are lowered: `XL` → `xl`, `F` → `f`;
  - the period codes get names: `7d` → `days7`, `30d` → `days30`, `90d` → `days90`, `6m` → `months6`.

  The view or presenter that builds a key from a code applies the same rule.
- **Typed numbers** have one rule (`TypedNumbers` in `petshop.i18n`, `numbers.ts` in the web client, the same
  cases tested on both sides): the page's language's separators (`app.language()`), a single separator that groups
  nothing read as the other convention's decimal, no exponent or `NaN`; an amount in cents is never negative nor
  rounded. What a view's event carries as a program writes it (a grid's cell) is read `plain`; a field shows an amount
  with `reais(cents, language)`.
- **Plural.** pt-BR writes one as `=1 {…}`, because CLDR puts 0 in Portuguese's `one`. Inside a plural, the number is
  `#`.
- **Who a place talks to** (in its keys, attributes of the intent): `shell()` is the store's shell, which a section
  asks to enter and reads the unit from (`RestrictedKeys`); `owner()` is the section a dialog serves, which it reads
  from and tells of a change (`ScheduleKeys`, `SalesKeys`, …), as `ChildPresenter.owner` in the framework.
  A presenter reads and writes the intent through one keys, its own place's (`var keys = new XxxKeys(this.app,
  intent)`): a place's keys extend its parent's, so they hold every parameter and attribute of the path, wherever it
  is declared (`keys.owner()`, never `new ProductListKeys(this.app, intent).owner()`). A keys of another place stands
  for that place (its `flip`, its address), and naming the class that declares an attribute ties the caller to where
  it is declared today.
- **Events** (framework ADR 0045): a scope's event is bound to the presenter's method of its name,
  `scope.onXxx.bind(this::onXxx)`, never to a lambda or to a method named otherwise (a retry that reloads is
  `onRetry() { reload(); }`). A row's event, which names no row, hands its row to that method:
  `item.onSelect.bind(() -> onSelect(section))`. `EventBindingTest` guards it.
- **The Java's layout** is the Eclipse profile `we-do-code`'s (120 columns, a wrapped line never joined): a format
  changes nothing in a hand-written file. The generated ones (the jOOQ `scheme`, `PetshopMessages`, `Messages`,
  `PetshopTokens`) stay as their generators write them, which `GeneratedFilesTest` compares. In a Javadoc, a
  placeholder is `<name>`, not an HTML tag (`{@code seed/<table>.json}` the formatter reads as a table).
- **Styles and classes** (ADR 0007, framework ADR 0122): one SCSS per module beside its views, BEM with
  the `ps-` prefix (`ps-pets__card-photo`, `ps-btn--primary`), nested with `&__`/`&--`, silent `//` comments. A view
  takes every class from its module's `xxx-sel.ts` (`class={Sel.cardPhoto}`, `class={[Sel.flexCol, Sel.gap12]}`),
  which imports the sheet and is written `moduleSel({ ... })` over `GlobalSel` (a key `GlobalSel` has is a type error;
  `src/global-sel.ts`: the framework's utilities, the page's classes, the shared components of
  `styles/_components.scss`, the kit's sels; framework ADR 0122). A class chosen at run time comes
  from a typed map of sel keys. Only the sels import stylesheets; `test/selectors.test.ts` guards it.
- **Design tokens.** Only what the generator knows (`#rrggbb` colors, pixel dimensions, font family) is a token. The
  shadows, the focus ring and the dialog backdrop stay in the views' SCSS.
