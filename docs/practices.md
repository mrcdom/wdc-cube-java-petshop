# The practices behind the code

A large business application stays readable when every screen is written the same way, and stays fast when its
database work is measured. These are the conventions Patas & Cia follows, each with why, an example from its code,
and what guards it. Most come from wdc-cube-java's decision records; the full set the pet shop's AI sessions and
developers work by is in [CLAUDE.md](../CLAUDE.md).

## The database: measured, not assumed

**No read per row.** What a row needs of another table comes in the same query: the projection asks for the related
bean, the list or the derived count, and the repository answers it in one statement.

```java
new Breed()
        .withId(PV.i64)
        .withName(PV.str)
        .withPetCount(PV.i32)        // a derived count, in the same query
```

What many lines name is read by their keys at once (`Blocks.ofKeys`); a panel's counts are one `countEach` (a
`count(*) FILTER (WHERE …)` per criteria); a page and its total are one `fetchAndCount`.

**Guarded by** two tests that count the SQL statements: `QueriesTest` holds each action to its number, and
`ScreensTest` holds each screen to the actions it asks for as it opens and their statements:

```java
atMost("price table of " + services.size() + " services", 2, () -> ana.run(new ServicePriceUpdate() …));
opens("suppliers", 1, "SupplierQuery");
opens("stock", 3, "StockQuery");
```

When the pet shop measured its screens, the breeds' list went from 127 statements to 1, the category editor's save from
62 to 3, and the stock, which read a store's 5,000 rows to show 50, now reads the page of 50, with its sums, in 3.

**A list too large to hold is paged by the action**, its sums computed in the database. A set bounded by its nature
(a customer's pets, a week of visits) is one fetch, and the repositories' row cap refuses rather than silently cuts.

## Fluent code reads as a list

A bean, a criteria or an action with two `withXxx` or more puts each on a line of its own, below the `new`; with one,
everything stays on one line. A criteria sets every field the same way, a value or a condition:

```java
new VisitCriteria()
        .withUnitId(unitId -> unitId.in(scope.units()))
        .withStart(start -> start.ge(today.atStartOfDay()))
        .withStart(start -> start.lt(today.plusDays(1).atStartOfDay()))
        .withProjection(todaysVisitProjection())
```

A projection of five lines or more gets a name (`detailProjection()`, `todaysVisitProjection()`) beside the method
that reads it, so the query says what it asks and the projection says what it brings.

**Guarded by** the formatter profile, which keeps wrapped lines as written, and by review.

## An action is a small class with named steps

Each action's implementation is made for one call: the context and the repositories bound to the request's language
and day are final fields, set in the constructor. The `run` reads as the action's steps, each step a method named for
what it gives:

```java
public Dashboard run(DashboardGet action) {
    var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
    var today = scope.to();
    var todays = todaysVisits(scope);
    var units = unitsOf(scope);
    var sales = paidSales(scope);
    …
    return new Dashboard(today.toString(), countsOf(todays), occupancyOf(units, todays, today), sales.today(),
            new Goal(goal, sales.monthRevenue()), sales.daily(), topProducts(scope), banners(), nextVisits(scope),
            alertsOf(scope));
}
```

Each action declares who may run it (`ROLES`) and checks it first (`this.context.requireRole(...)`), wherever its
caller runs. The checks keep their order, because the first failure is the answer.

## A form field is one declaration

A field is declared once in the scope, with its type and its mark (what is wrong with it); the checks of a form are
one object; the view binds the field directly, with no state of its own:

```java
public final MarkedField<String, Message> cnpj = markedLiveField(2, FormParam.asString("cnpj"), "");

new FormChecks<Message>(s)
        .onSubmit(s.name, name -> name.isBlank() ? Messages.suppliersDetailNameRequired() : null)
        .atOnce(s.cnpj, cnpj -> cnpj.length() == BrDocuments.CNPJ_LENGTH ? cnpjError(cnpj) : null)
        .onSubmit(s.cnpj, SupplierDetailPresenter::cnpjError);
```

```tsx
<TextField value={s.name ?? ""} onInput={(value) => send.name(value)} error={s.nameError ? tm(s.nameError) : undefined} />
```

A wrong CNPJ is marked as soon as it is whole; a missing name, only once the user tries to save. The rule lives on
the server, next to the field.

## Types all the way to the browser

- **Codes are enums**, in the domain, in the actions' contract and, generated, in the view's TypeScript: a view
  offers `Object.values(CustomerSituation)`, never a list of strings.
- **Days are days** (`LocalDate` in a scope, an `IsoDate` in the view), **pages are pages** (`getParameterAsPage`),
  **an order is typed terms** (`SortTerm<SupplierSort>`).
- **The address is typed**: a keys class reads `getParameterAsEnum`, `getParameterAsDate`, `getParameterAsSort`, and
  writes nothing for a default, so addresses stay short.

**Guarded by** the compiler on both sides: the scopes' TypeScript contract is generated from the Java scopes.

## Texts, tokens and accessibility are built in

- **Every text is in a catalog**, in Portuguese, English and Italian, and generated as one method per text
  (`Messages.suppliersDetailNameRequired()`); a text missing from a language, or with other placeholders, stops the
  generation and fails the build's test of the generated files. Plurals and numbers follow each language's rules.
- **Every color, size and font is a design token**, generated as Java constants and CSS variables; the contrast of
  every pair of foreground and background is tested in both themes.
- **Every view test ends with axe** over what it drew, against the WCAG 2.1 AA rules a view can be held to.

## Tests in layers, none over the wire

| Layer | How it is tested |
|---|---|
| The screens | On the framework's test host: sign in, navigate by address, fire the scope's events, check the scope and the address |
| The actions | Through their contracts, as over REST, each test on its own copy of the demonstration's database |
| The repositories | Against PostgreSQL, embedded in the test run (no Docker) |
| The views | Each over a state the test writes, its events recorded, its accessibility checked |
| The server | One test of its composition over the WebSocket |

Carrying a scope to the browser and an event back is the framework's job, and the framework tests it; the
application's tests never need a browser.

## Quality is a gate, not a report

- **SonarQube's quality gate** fails on any issue, any security hotspot not reviewed, or more than 3% duplicated
  lines, over the whole code. The project is at zero, so it stays there. A rule the project disagrees with is changed
  in [quality/sonar-rules.json](../quality/sonar-rules.json), with the reason.
- **The formatter's profile** is the layout: a format changes nothing in a hand-written file.
- **Generated files are committed** and a test fails while one is stale.
- **The continuous integration** builds the framework from its `main`, then runs every test of the pet shop, Java and
  web, on each push.

## A gap of the framework is closed in the framework

When the pet shop needs something the framework does not do, it does not work around it: it writes a request to the
framework, with the case and a proposal, and adopts the answer
([ADR 0002](adr/0002-a-gap-of-the-framework-is-closed-in-the-framework.md)). The page and its total in one statement,
the criteria's conditions as `withXxx`, an implementation made per call and the short name for projection values
all came that way. The application stays a faithful reference, and every application on the framework gets the fix.
