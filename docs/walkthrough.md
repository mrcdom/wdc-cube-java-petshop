# A feature, end to end: the suppliers' list

This page follows one real screen of Patas & Cia through every layer: the suppliers' list, with its search and its
pages. Each excerpt is the pet shop's code, trimmed (`…`) to what the step shows. Read it with the
[architecture](architecture.md) at hand.

The screen: a manager opens **Suppliers**, sees 25 suppliers a page with their first contact, lead time, products and
open orders, searches by name, CNPJ or contact, and opens one.

| Layer | Piece | Lines |
|---|---|---|
| Address | `SuppliersKeys`, `SupplierListKeys` | 92 |
| Presentation | `SuppliersPresenter`, `SupplierListPresenter`, `SupplierListScope` | 335 |
| Action | `SupplierQuery` (contract), `SupplierQueryImpl` | 216 |
| Data | `SupplierCriteria`, `SupplierRepositoryImpl`, the projection | (shared by the subject) |
| View | `SupplierListView.tsx` | 99 |

## 1. The address: a place and its keys

Every screen is a **place** in a tree, and its parameters live in the address. A **keys** class is the only one that
knows a place's parameters, their names and their types:

```java
public class SuppliersKeys extends RestrictedKeys {

    public static final String PREFIX = "fo";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("suppliers", SuppliersPresenter::new);

    private static final class P {
        static final String SEARCH = PREFIX + "-q";
        static final String PAGE = PREFIX + "-page";
    }

    /** The search, trimmed, up to {@link TypedText#MAX_SEARCH} letters; {@code null} for none. */
    public String search() {
        return TypedText.search(intent().getParameterAsString(P.SEARCH, null));
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        return intent().getParameterAsPage(P.PAGE);
    }
    …
}

public class SupplierListKeys extends SuppliersKeys {

    public static final CubePlace PLACE = SuppliersKeys.PLACE.child("suppliers-list", SupplierListPresenter::new);
    …
}
```

So `#suppliers-list?fo-q=sabiá&fo-page=2` is a screen anyone can bookmark, share or reload ([why, and how a keys
class is written](places-and-keys.md)). The section's presenter
reads the search and the page, and the list and the supplier's record, its children, both read them from it: back from
a record, the list is where it was.

## 2. The scope: what the view may read and do

A scope is plain data. Its fields are observed (`Prop`); its events are what the view may fire, each with its
parameters' types:

```java
public class SupplierListScope extends Scope {

    /** The search applied; empty for none. */
    public final Prop<String> search = prop("search", "");

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** The suppliers the search finds. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the page did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Searches for what the user typed (Enter). */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(3, FormParam.asInt("p.page"));

    /** Opens a supplier's record. */
    public final EventOf<Long> onOpen = eventOf(6, FormParam.asLong("p.supplierId"));
    …
}
```

From this class the build generates its TypeScript contract (`SupplierListState`, `SupplierListEmitter`): the view
is type-checked against the presenter.

## 3. The presenter: the screen's behavior

Each event is bound to the presenter's method of its name. The presenter reads the address, shows it, and loads what
the screen needs, off the user's turn, through a **delivery**:

```java
public class SupplierListPresenter extends AbstractCubePresenter<PetshopApplication, SupplierListScope> {

    public static final int PAGE_SIZE = 25;

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public SupplierListPresenter(PetshopApplication app) {
        super(app, new SupplierListScope());
        var s = this.scope;
        s.onSearch.bind(this::onSearch);
        s.onPage.bind(this::onPage);
        s.onOpen.bind(this::onOpen);
        …
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SupplierListKeys(this.app, intent);
        this.concept = keys.concept();
        var where = this.concept.where();
        show(where);
        keys.showInParent(this.scope);
        if (!where.equals(this.loadedFor)) {
            reload(where);
        }
        return true;
    }

    private void onSearch(String text) {
        var search = TypedText.search(text);
        if (!Objects.equals(search, where().search())) {
            moveTo(new SuppliersWhere(search, 1));
        }
    }

    private void onOpen(Long supplierId) {
        if (supplierId != null) {
            new SupplierDetailKeys(this.app).withSupplier(supplierId)
                    .flip();
        }
    }

    private void reload(SuppliersWhere where) {
        this.loadedFor = where;
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(where, this.app.actions()
                .run(new SupplierQuery()
                        .withSearch(where.search())
                        .withPage(where.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.total.set(page.totalItems());
        s.rows.set(page.items()
                .stream()
                .map(SupplierListPresenter::rowOf)
                .toList());
        …
    }
    …
}
```

Nothing here is about HTML or HTTP. Opening a record is a navigation (`flip`) to another place with its keys; the
address follows by itself.

## 4. The action's contract: one request, two ways in

An action is one request a screen makes. Its contract declares its parameters, how it goes over REST and what it
answers; the same object runs in the server's process for the presenter and over HTTP for any other client:

```java
/**
 * A page of suppliers: those every word of the search finds in their name, CNPJ or contacts, in the order asked (by
 * name when none is).
 */
public final class SupplierQuery implements ApiAction<SupplierQuery.Outcome> {

    public static final int DEFAULT_SIZE = 25;

    public static final int MAX_SIZE = 100;

    /** The words to find, each in the name, the CNPJ or a contact, accents aside. */
    public SupplierQuery withSearch(String search) { … }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public SupplierQuery withPage(Integer page) { … }

    /** {@code GET /suppliers}. */
    public static final class Contract extends ActionContract<SupplierQuery, SupplierPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the CNPJ or a contact, accents aside");
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many rows a page has, 1 to 100; 25 when absent")
                        .atLeast(1)
                        .atMost(MAX_SIZE);
        …
    }
}
```

The bounds (`atLeast`, `atMost`) are checked when a request is read, before the implementation runs: over REST, and in
the tests, which run every action through its contract as REST would. The descriptions become the
[OpenAPI document](openapi.json).

## 5. The implementation: one instance per call

The implementation is made for each call from its context, so what belongs to the call (the user, the language, the
repositories bound to them) is in final fields, and its `run` reads as the action's steps:

```java
public final class SupplierQueryImpl implements ApiCall<SupplierQuery, SupplierPage> {

    private final ApiContext context;

    private final Repos repos;

    SupplierQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SupplierPage run(SupplierQuery action) {
        this.context.requireUser();
        var criteria = new SupplierCriteria()
                .withSearch(action.search())
                .withOrderBy(orderOf(action.sort()));
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), SupplierQuery.DEFAULT_SIZE);
        var page = this.repos.suppliers()
                .fetchPage(criteria.withProjection(AuxSupplierRows.projection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxSupplierRows::rowOf)
                .toList();
        return new SupplierPage(rows, page.page(), page.totalPages(), page.totalItems());
    }
}
```

It is registered once, by its factory: `registry.register(SupplierQuery.CONTRACT, SupplierQueryImpl::new)`.

## 6. The data: a criteria and a projection, one statement

The **criteria** says which rows; the **projection** says which fields, related rows and derived counts come with each
one. The repository turns both into one SQL statement that answers JSON, so the page, each supplier's first contacts,
its product count and its open orders come in one trip, with the page's total:

```java
static Supplier projection() {
    return new Supplier()
            .withId(PV.i64)
            .withName(PV.str)
            .withCnpj(PV.str)
            .withLeadDays(PV.i32)
            .withContacts(PV.singletonList(new SupplierContact()
                    .withName(PV.str)
                    .withPhone(PV.str)
                    .withEmail(PV.str), null))
            .withProductCount(PV.i32)
            .withOpenOrderCount(PV.i32);
}
```

The search folds accents and case in the database (`wdc_fold`), each word in the name, the CNPJ or a contact.

## 7. The view: a pure component and a one-line binding

The view draws the state and fires the events. It is split in two: the **screen**, a pure function of its `scope` and
its `send`, and the **view**, one line that binds it to the bridge:

```tsx
export function SupplierListScreen(props: { scope: SupplierListState; send: SupplierListEvents }): Element {
  const s = props.scope
  const send = props.send
  …
  return (
    <div class={Sel.pageFill}>
      <PageHeader title={t("suppliers.title")} subtitle={t("suppliers.total", { count: String(s.total ?? 0) })} … />
      <TextField type="search" value={text()} onInput={setText} onEnter={() => send.onSearch(text())} … />
      <DataGrid
        columns={columns()}
        rows={s.rows ?? []}
        onRowClick={(row) => send.onOpen(row.id ?? 0)}
        loading={s.loading}
        footer={<Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />}
      />
    </div>
  )
}

export function SupplierListView(props: ViewProps): Element {
  return <SupplierListScreen {...bridge.bindView(props, SupplierListEmitter)} />
}
```

The view formats (the CNPJ, the phone) and words (the catalog's texts), and nothing else: no fetch, no rule, no state
of the server's.

## 8. The tests: the screen, the view, the database's work

**The screen**, on the framework's test host: the test signs in, navigates by address, fires the scope's events as
the user would, and checks what the scope shows and where the address went. No browser, no HTTP:

```java
@Test
public void theSuppliers_searchAndOpen_andTheRecordGoesBack_toTheListAsItWas() {
    signIn("ana");
    this.app.flip("suppliers");
    var list = suppliers();
    assertEquals(SupplierListPresenter.PAGE_SIZE, list.rows.get().size());

    list.onPage.run(2);
    assertEquals("suppliers-list?fo-page=2", address());
    var row = list.rows.get().get(0);
    list.onSearch.run("  " + row.cnpj + " ");
    assertEquals("suppliers-list?fo-q=" + row.cnpj, address());
    assertEquals(List.of(row), list.rows.get());

    list.onOpen.run(row.id);
    assertSame(SupplierDetailKeys.PLACE, this.app.lastPlace());
    …
    detail.onBack.run();
    assertEquals("suppliers-list?fo-q=" + row.cnpj, address());
}
```

**The view**, over a state the test writes, with a recording `send`, and its accessibility checked by axe:

```tsx
test("the list formats the CNPJ and the phone, searches on Enter and opens a row", () => {
  const { send, sent } = recorder<SupplierListEvents>()
  const state: SupplierListState = { search: "", page: 1, pageSize: 25, rows: [SUPPLIER], total: 1, loading: false }
  const host = draw(() => <SupplierListScreen scope={state} send={send} />)
  expect(host.textContent).toContain(formatCnpj(SUPPLIER.cnpj))
  type(host.querySelector("input[type=search]") as HTMLInputElement, "sabiá")
  click(button(host, t("suppliers.list.search")))
  click(host.querySelector(`.${GlobalSel.gridRowClick}`))
  expect(sent).toEqual([
    { event: "onSearch", args: ["sabiá"] },
    { event: "onOpen", args: [3] },
  ])
})
```

**The database's work**, held to its number: opening the section runs one action, `SupplierQuery`, in at most one SQL
statement. If someone adds a query per row, this line fails:

```java
opens("suppliers", 1, "SupplierQuery");
```

## What it took

About 750 lines, the tests aside, for a screen with its address, its search, its pages, its action (also a REST
endpoint), its data and its view, written in the same shape as every other screen of the pet shop. The next screen
starts from this one.
