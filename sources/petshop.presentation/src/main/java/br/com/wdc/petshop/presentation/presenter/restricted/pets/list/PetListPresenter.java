package br.com.wdc.petshop.presentation.presenter.restricted.pets.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.PetFacetsGet.PetFacets;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetQuery.PetPage;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetLayout;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsWhere;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.detail.PetDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListScope.FacetCount;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/**
 * The pets' list, by name. The filters, the page and the view are the section's ({@link PetsPresenter}): the list
 * changes them, hands them back to it and the address follows. Beside the page, each filter's counts under the other
 * filters, asked for only when the filters change; switching the view reloads nothing.
 */
public class PetListPresenter extends AbstractCubePresenter<PetshopApplication, PetListScope> {

    /** Pets per page. */
    public static final int PAGE_SIZE = 25;

    private PetsPresenter concept;

    /** Where the page at hand (or on its way) is, the view aside; {@code null} before the first, or after a failure. */
    private final Prop<PetsWhere> loadedFor = state("loadedFor");

    /** The filters whose counts are at hand (or on their way). */
    private final Prop<PetsWhere> facetsFor = state("facetsFor");

    /** The rows of the page at hand, which the record opens with before its pet comes. */
    private List<PetRow> rawRows = List.of();

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private final Delivery<PetFacets> facets = this.<PetFacets>delivery(this::facetsLoaded, this::facetsFailed)
            .complementary();

    public PetListPresenter(PetshopApplication app) {
        super(app, new PetListScope());
        var s = this.scope;
        s.onSearch.bind(this::onSearch);
        s.onSpecies.bind(this::onSpecies);
        s.onSize.bind(this::onSize);
        s.onPage.bind(this::onPage);
        s.onView.bind(this::onView);
        s.onClearFilters.bind(this::onClearFilters);
        s.onRetry.bind(this::onRetry);
        s.onNew.bind(this::onNew);
        s.onOpen.bind(this::onOpen);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PetListKeys(this.app, intent);
        this.concept = keys.concept();
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canCreate.set(profile != null && PetStructs.WRITERS.contains(profile.profile()));
        }
        var where = this.concept.where();
        show(where);
        keys.showInParent(this.scope);
        // the same page as the one at hand: the record over it closed, or only the view changed
        if (!sameData(where, this.loadedFor.get())) {
            reload(where);
        }
        return true;
    }

    // :: Events

    private void onSearch(String text) {
        var search = TypedText.search(text);
        var where = where();
        if (!Objects.equals(search, where.search())) {
            moveTo(new PetsWhere(search, where.species(), where.size(), 1, where.view()));
        }
    }

    private void onSpecies(String species) {
        var chosen = species != null && this.app.species(species) != null ? species : null;
        var where = where();
        if (!Objects.equals(chosen, where.species())) {
            moveTo(new PetsWhere(where.search(), chosen, where.size(), 1, where.view()));
        }
    }

    private void onSize(AnimalSize size) {
        var where = where();
        if (size != where.size()) {
            moveTo(new PetsWhere(where.search(), where.species(), size, 1, where.view()));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(where.onPage(to));
        }
    }

    /** Only the view: the page at hand serves. */
    private void onView(PetLayout view) {
        var where = where();
        if (view == null || view == where.view()) {
            return;
        }
        var moved = new PetsWhere(where.search(), where.species(), where.size(), where.page(), view);
        show(moved);
        this.concept.moveTo(moved);
    }

    private void onClearFilters() {
        var where = where();
        if (where.filtered()) {
            moveTo(new PetsWhere(null, null, null, 1, where.view()));
        }
    }

    private void onRetry() {
        this.facetsFor.set(null);
        reload(where());
    }

    /** The record of a new pet, whose customer is chosen in it. */
    private void onNew() {
        if (Boolean.TRUE.equals(this.scope.canCreate.get())) {
            new PetDetailKeys(this.app).withPetId(null)
                    .flip();
        }
    }

    /** From the state: the record goes back to the list as it is. */
    private void onOpen(Long petId) {
        var row = this.rawRows.stream()
                .filter(each -> Objects.equals(each.id(), petId))
                .findFirst()
                .orElse(null);
        if (row != null) {
            new PetDetailKeys(this.app).withPetId(petId)
                    .withPet(row)
                    .flip();
        }
    }

    // :: State

    private PetsWhere where() {
        var s = this.scope;
        var search = s.search.get();
        return new PetsWhere(search.isEmpty() ? null : search, s.species.get(), s.size.get(), s.page.get(), s.view
                .get());
    }

    private void show(PetsWhere where) {
        var s = this.scope;
        s.search.set(where.search() == null ? "" : where.search());
        s.species.set(where.species());
        s.size.set(where.size());
        s.page.set(where.page());
        s.view.set(where.view());
    }

    private void moveTo(PetsWhere where) {
        show(where);
        this.concept.moveTo(where);
        reload(where);
    }

    /** Whether two places of the list show the same page (the view aside). */
    private static boolean sameData(PetsWhere a, PetsWhere b) {
        return b != null && Objects.equals(a.search(), b.search()) && Objects.equals(a.species(), b.species())
                && Objects.equals(a.size(), b.size()) && a.page() == b.page();
    }

    // :: Loading

    private record Loaded(PetsWhere where, PetPage page) {
    }

    private void reload(PetsWhere where) {
        reloadFacets(where);
        this.loadedFor.set(where);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(where, this.app.actions()
                .run(new PetQuery()
                        .withSearch(where.search())
                        .withSpeciesId(where.species())
                        .withAnimalSize(where.size())
                        .withPage(where.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void reloadFacets(PetsWhere where) {
        var filters = where.filters();
        if (filters.equals(this.facetsFor.get())) {
            return;
        }
        this.facetsFor.set(filters);
        this.facets.start(() -> this.app.actions()
                .run(new PetFacetsGet()
                        .withSearch(where.search())
                        .withSpeciesId(where.species())
                        .withAnimalSize(where.size()))
                .facets());
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.total.set(page.totalItems());
        // past the last page the actions answer the last: the list follows, and the address is set right in place
        var served = page.page() + 1;
        if (served != loaded.where()
                .page() && page.totalItems() > 0) {
            var where = where().onPage(served);
            s.page.set(served);
            this.loadedFor.set(where);
            this.concept.moveTo(where);
            this.app.replaceHistoryEntry();
        }
        this.rawRows = page.items();
        var pictures = this.app.pictures();
        s.pets.set(page.items()
                .stream()
                .map(row -> PetCard.of(row, pictures))
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.petsListLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    private void facetsLoaded(PetFacets facets) {
        this.scope.speciesCounts.set(facets.species()
                .stream()
                .map(each -> new FacetCount(each.id(), each.name(), each.count()))
                .toList());
        this.scope.sizeCounts.set(facets.sizes()
                .stream()
                .map(each -> new FacetCount(each.size()
                        .name(), "", each.count()))
                .toList());
    }

    private void facetsFailed(Exception caught) {
        this.facetsFor.set(null);
        this.scope.speciesCounts.set(List.of());
        this.scope.sizeCounts.set(List.of());
    }
}
