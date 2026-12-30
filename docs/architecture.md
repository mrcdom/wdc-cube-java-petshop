# The architecture

Patas & Cia is a [wdc-cube-java](https://github.com/mrcdom/wdc-cube-java) application. This page shows its shape:
what runs where, what happens on a click, and what each module holds. The framework's own guides go deeper; links to
them are at the end.

## The idea in one paragraph

The **presentation runs on the server, in Java**. Each piece of screen has a **presenter**, which fills a **scope**:
plain observable fields (`Prop`) and the events the view may fire. The browser keeps a copy of each scope and draws it
with **pure components** (Solid). When the user acts, the view fires an event; the presenter runs it, calls the
server's **actions** for data, and sets fields; the framework sends what changed back to the browser. The view never
calls the server, holds no rule and returns nothing.

```mermaid
graph LR
    subgraph Browser
        V["Views<br/><small>Solid components<br/>draw a scope, fire its events</small>"]
    end
    subgraph Server["Java process"]
        P["Presentation<br/><small>places · presenters · scopes</small>"]
        A["Actions<br/><small>contract · roles · implementation</small>"]
        D["Domain + persistence<br/><small>entities · criteria · repositories (jOOQ)</small>"]
    end
    DB[("PostgreSQL")]
    C["Other clients<br/><small>integrations, apps</small>"]
    V <-->|"scopes and events<br/>WebSocket, as patches"| P
    P -->|"in the process"| A
    C -->|"REST, OpenAPI"| A
    A --> D --> DB
```

## A click, from the browser to the database and back

The user types a supplier's name in the search box of the suppliers' list and presses Enter:

```mermaid
sequenceDiagram
    participant View as SupplierListScreen (browser)
    participant Scope as SupplierListScope
    participant Presenter as SupplierListPresenter
    participant Action as SupplierQueryImpl
    participant Repo as SupplierRepository
    View->>Scope: onSearch("sabiá")   (over the WebSocket)
    Scope->>Presenter: onSearch(text)
    Presenter->>Presenter: the address becomes suppliers-list?fo-q=sabiá
    Presenter->>Action: run(new SupplierQuery().withSearch(...).withPage(0))
    Action->>Action: requireUser()
    Action->>Repo: fetchPage(criteria with its projection)
    Repo-->>Action: the page and its total (one SQL statement)
    Action-->>Presenter: SupplierPage
    Presenter->>Scope: rows.set(...), total.set(...)
    Scope-->>View: the fields that changed (a patch)
```

What to notice:

- **The browser sends intent, not data.** An event carries what the user did ("search for this"), never a query or a
  record to save as it is. What happens is decided on the server.
- **The address is the screen's state.** `#suppliers-list?fo-q=sabiá` rebuilds the same screen after a reload or from a
  shared link: each presenter on the path reads its parameters through its **keys** class.
- **The action runs in the process.** The presenter calls `this.app.actions().run(...)`; there is no HTTP between the
  presentation and the actions on the server. The same action is a REST endpoint for any other client, with the same
  checks.
- **The answer is a patch.** Only the fields that changed travel back; the view redraws what reads them.

## The layers, as modules

| Module | Holds | Knows about |
|---|---|---|
| `petshop.design` | Design tokens (colors, sizes, fonts) and their generated Java and CSS | nothing |
| `petshop.i18n` | The texts in three languages and the generated `Messages` | nothing |
| `petshop.domain` | Entities, their criteria and their repositories' interfaces | i18n |
| `petshop.persistence` | The repositories over jOOQ, the generated schema | domain |
| `petshop.api` | The actions' contract: their parameters, answers, errors and roles | nothing of the pet shop's |
| `petshop.api.impl` | One implementation per action | api, domain |
| `petshop.presentation` | Places, presenters, keys and scopes | api, i18n |
| `petshop.remote`, `petshop.backend` | The WebSocket host, the HTTP server, the sign-in, the health checks | everything |
| `petshop.web` | The views, in Solid, and the generated TypeScript contract of the scopes | the scopes' contract |

The presentation never sees a repository: it reaches data only through actions. So a screen behaves the same whether
its presenter runs on the server (as here) or elsewhere, and the rules are enforced in one place. A build rule keeps
server code (the database, the HTTP server) out of the tokens, the texts, the actions' contract and the presentation.

## What is generated

Nothing generated is written by hand, and every generated file is committed and checked by a test
(`GeneratedFilesTest`) that fails while one is stale:

- **The scopes' TypeScript contract** (`petshop.web/src/generated/contract`): each scope's state and its emitter of
  events, so a view that reads a missing field, or fires an event with the wrong argument, does not compile.
- **The texts** (`Messages`, and the web's catalog): one method per text, so a missing translation is a build error.
- **The design tokens**, as Java constants and CSS variables, their contrast checked pair by pair in both themes.
- **The actions' codecs** (JSON) and the **OpenAPI document**.
- **The schema's jOOQ classes**, from the database the migrations build.

## Where to go next

- [A feature, end to end](walkthrough.md): the suppliers' list, from the address to the SQL, with its tests.
- [Places, keys and packages](places-and-keys.md): the tree of screens, the class that owns each one's address, and
  the packages that follow it.
- [The practices](practices.md): the conventions that keep a large application readable.
- The framework's [tutorial](https://github.com/mrcdom/wdc-cube-java/blob/main/fontes/br.com.wdc.framework/docs/tutorial.md),
  [glossary](https://github.com/mrcdom/wdc-cube-java/blob/main/fontes/br.com.wdc.framework/docs/glossary.md),
  [remote protocol](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/bridge-skeleton-protocol.md) and
  [security architecture](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/security-architecture.md).
