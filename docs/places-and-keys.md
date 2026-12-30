# Places, keys and packages

Every screen of Patas & Cia is a **place** in a tree, and each place has a **keys** class. This page says why the keys
classes exist, how to write one, and how the packages follow the tree. The framework's decision is its
[ADR 0003](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/adr/0003-places-declared-by-keys-classes.md).

## Why the keys classes exist

**The address is the screen's state.** Reload the page, bookmark it or send the link, and the same screen comes back,
filters and page included:

```
#suppliers-detail?fo-q=sabia&ff-supplier=3
```

That makes the address an input from outside, typed by anyone. Something has to own each name in it, read it safely,
and write it back. That is a keys class, and only it:

- **One class per place, the only one that knows its names.** `fo-q` and `fo-page` are written in `SuppliersKeys` and
  nowhere else. Renaming a parameter touches one class; no presenter, view or test spells the string.
- **Typed, and never trusting the address.** A getter answers a `Long`, an enum, a `LocalDate`, a page, a list of sort
  terms. A value it cannot use (`ff-supplier=abc`, a page of `-3`, an unknown enum) gives the default; a getter never
  throws. A setter given the default removes the name, so addresses stay short.
- **Navigation is typed too.** Going to a screen is building its keys and flipping to them:

  ```java
  new SupplierDetailKeys(this.app).withSupplier(supplierId)
          .flip();
  ```

  The compiler checks the parameters. The keys start from the current state, so the parameters of the places on the
  way (the search of the list, the store being worked in) stay as they are.
- **The class tree is the place tree.** A place's keys extends its parent's: `SupplierListKeys extends SuppliersKeys
  extends RestrictedKeys extends RootKeys`. So in any presenter one keys object reaches every parameter and attribute of
  its path: the list reads the section's search from it, and the section reads the store being worked in.
- **A unique two-letter prefix per class.** All the places on a path share one query string; the prefix (`fo-` for the
  suppliers' section, `ff-` for the supplier's record) keeps two places from ever using the same name.
- **Attributes for what the address must not carry.** Live objects travel along the path in the intent, never in the
  address: the shell a section asks to enter, the section a dialog reports to, the slot where a child shows its scope.

## How to write one

The suppliers' section, as the pattern:

```java
/**
 * The section {@code suppliers}: the owner of the list's state (the search and the page), which the list reads and
 * hands back to it ({@link SuppliersPresenter}).
 */
public class SuppliersKeys extends RestrictedKeys {                       // 1. extends the parent place's keys

    public static final String PREFIX = "fo";                             // 2. two letters, unique in the application

    public static final CubePlace PLACE = RestrictedKeys.PLACE            // 3. the place, a child of the parent's
            .child("suppliers", SuppliersPresenter::new);

    private static final class P {                                        // 4. the parameters: in the address
        static final String SEARCH = PREFIX + "-q";
        static final String PAGE = PREFIX + "-page";
    }

    private static final class A {                                        // 5. the attributes: in memory only
        /** The section, which the list finds here. */
        static final String CONCEPT = PREFIX + "-concept";
    }

    public SuppliersKeys(PetshopApplication app) {                        // 6. from the current state, to navigate
        this(app, null);
    }

    public SuppliersKeys(PetshopApplication app, CubeIntent intent) {     //    over an intent, to read it
        super(app, intent, PLACE);
    }

    protected SuppliersKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {  // for the children's keys
        super(app, intent, place);
    }

    /** The search, trimmed, up to {@link TypedText#MAX_SEARCH} letters; {@code null} for none. */
    public String search() {                                              // 7. a typed getter that never throws
        return TypedText.search(intent().getParameterAsString(P.SEARCH, null));
    }

    public SuppliersKeys withSearch(String search) {                      // 8. a setter: the default writes nothing
        intent().setParameter(P.SEARCH, search == null || search.isBlank() ? null : search);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        return intent().getParameterAsPage(P.PAGE);
    }

    public SuppliersKeys withPage(int page) {
        intent().setPageParameter(P.PAGE, page);
        return this;
    }

    /** The section, which its list reads and hands its state back to. */
    public SuppliersPresenter concept() {                                 // 9. a typed attribute
        return (SuppliersPresenter) intent().getAttribute(A.CONCEPT);
    }

    public SuppliersKeys withConcept(SuppliersPresenter concept) {
        intent().setAttribute(A.CONCEPT, concept);
        return this;
    }
}
```

And a child, which adds only its own place:

```java
public class SupplierListKeys extends SuppliersKeys {

    public static final String PREFIX = "fl";

    public static final CubePlace PLACE = SuppliersKeys.PLACE.child("suppliers-list", SupplierListPresenter::new);

    public SupplierListKeys(PetshopApplication app) {
        this(app, null);
    }

    public SupplierListKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
```

The rules:

1. **Extend the parent place's keys**, and declare the place from the parent's: `Parent.PLACE.child(name, factory)`.
2. **Two letters of prefix**, not used by any other keys class; every parameter and attribute name starts with it.
3. **The place's name is its address**: lower case, hyphenated, a child named after its section (`suppliers-list`,
   `suppliers-detail`, `stock-count`).
4. **Parameters in `P`, attributes in `A`**, private, each with a line saying what it holds.
5. **Getters read typed** (`getParameterAsLong`, `getParameterAsEnum`, `getParameterAsDate`, `getParameterAsPage`,
   `getParameterAsSort`), check the range, and answer `null` or the default for anything they cannot use.
6. **Setters `withXxx` write the default as nothing** (`null`), and return the keys, so they chain.
7. **List the place** in `PetshopApplication.PLACES`, so an address finds it before anything loads the class.

## How the presenters use them

- **A presenter reads and writes the intent through its own place's keys**, built over the intent it is given:

  ```java
  @Override
  public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
      var keys = new SupplierListKeys(this.app, intent);
      this.concept = keys.concept();            // an attribute its parent set
      …
  }

  @Override
  public void publishParameters(CubeIntent intent) {        // the section's presenter writes its part of the address
      var where = where();
      new SuppliersKeys(this.app, intent).withSearch(where.search())
              .withPage(where.page());
  }
  ```

  Because the keys extend their parents', `keys.shell()` and `keys.owner()` come from the same object, wherever on the
  path the attribute was declared. Never `new SomeOtherKeys(this.app, intent).owner()`: naming the class that declares
  an attribute ties the caller to where it is declared today.
- **Another place's keys stand for that place:** to go there (`new SupplierDetailKeys(this.app).withSupplier(id).flip()`),
  or to leave a dialog for the screen under it, in place of the dialog's history entry
  (`new StockKeys(this.app).flipReplacing()`).
- **Inside `applyParameters`, a redirect uses the intent in transit**, so nothing of the request is lost:
  `this.app.flip(SupplierListKeys.PLACE, intent)`.
- **The parameters come in the order of the path** (framework ADR 0115): the section's `fo-q` before the record's
  `ff-supplier`, in every session and test, so an address can be compared as text.

## The packages follow the path

The package of a place is inside its parent's, and holds the place's keys, presenter and scope together. Part of the
pet shop's tree, with each place's keys and prefix:

```
presenter                                   root                 RootKeys            rt
├── account                                 account              AccountKeys         co
│   ├── signin                              sign-in              SignInKeys          en
│   └── forgot                              forgot-password      ForgotPasswordKeys  rs
└── restricted                              store                RestrictedKeys      lj
    ├── suppliers                           suppliers            SuppliersKeys       fo
    │   ├── list                            suppliers-list       SupplierListKeys    fl
    │   └── detail                          suppliers-detail     SupplierDetailKeys  ff
    │       └── order                       suppliers-order      SupplierOrderKeys   fp
    ├── customers                           customers            CustomersKeys       cl
    │   ├── list                            customers-list       CustomerListKeys    cq
    │   │   └── newcustomer                 customers-new        CustomerNewKeys     cn
    │   └── detail                          customers-detail     CustomerDetailKeys  cf
    │       ├── pet                         customers-pet        CustomerPetKeys     cp
    │       └── delete                      customers-delete     CustomerDeleteKeys  ck
    └── stock                               stock                StockKeys           es
        ├── count                           stock-count          StockCountKeys      ei
        └── movement                        stock-movement       StockMovementKeys   em
```

So `restricted.customers.detail.delete` is the dialog that deletes a customer, opened from the customer's record,
inside the customers' section, inside the store. Reading the package tells where a screen sits; reading the address
tells which package to open.

Around the places:

- **What only a section uses** sits in the section's package: `SuppliersWhere` (where the list is), the section's
  enums, its helpers.
- **A child presenter that is not a place** (a tab of a record, a form inside a screen) sits in the package of the
  place that shows it: `customers.detail.CustomerPetsTabPresenter`, `customers.form.CustomerFormPresenter`.
- **What several sections use** is a component in `component/`, outside the tree: the period, customer and product
  pickers, the address form, the pet's picture.
- **The views mirror the same tree** (`petshop.web/src/views/restricted/suppliers/`), and so does the scopes' generated
  TypeScript contract (`src/generated/contract/presenter/restricted/suppliers/list/SupplierListScope.ts`).
- **The names follow the place:** a section is plural (`SuppliersKeys`, `SuppliersPresenter`), what is inside it
  singular (`SupplierListKeys`, `SupplierDetailPresenter`, `SupplierOrderScope`).

## What guards it

- `KeysPrefixTest`: every keys class has a prefix of its own, and every name it declares starts with it.
- The compiler: a place exists only through its keys class, and navigation goes through typed setters.
- The framework's `AddressOrderTest`: the parameters come in the order of the path.
