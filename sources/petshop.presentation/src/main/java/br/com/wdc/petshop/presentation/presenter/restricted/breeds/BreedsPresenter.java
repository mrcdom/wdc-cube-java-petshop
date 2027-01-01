package br.com.wdc.petshop.presentation.presenter.restricted.breeds;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.BreedQuery.BreedRow;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsScope.TaxonKind;
import br.com.wdc.petshop.presentation.presenter.restricted.breeds.BreedsScope.TaxonNode;

/**
 * The breeds: the taxonomy (read once) as a tree species, group, breed, and the breed in focus, in the address. Picking
 * a breed, in the tree or in the chart, moves the focus; a species or a group only moves the chart.
 */
public class BreedsPresenter extends AbstractCubePresenter<PetshopApplication, BreedsScope> {

    private static final Pattern BREED_NODE = Pattern.compile("b:(\\d+)");

    private record Taxonomy(List<SpeciesRow> species, List<BreedRow> breeds) {
    }

    /** The taxonomy, once it comes. */
    private Taxonomy taxonomy;

    private final Prop<Boolean> requested = state("requested", false);

    private final Delivery<Taxonomy> load = this.<Taxonomy>delivery(this::loaded, this::loadFailed);

    public BreedsPresenter(PetshopApplication app) {
        super(app, new BreedsScope());
        var s = this.scope;
        s.onFocusBreed.bind(this::onFocusBreed);
        s.onFocusNode.bind(this::onFocusNode);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new BreedsKeys(this.app, intent);
        if (!keys.shell()
                .allowEntry(Section.BREEDS, intent)) {
            return false;
        }
        this.scope.breedId.set(keys.breed());
        showFocus();
        keys.showInParent(this.scope);
        // the taxonomy does not change with the address: read once
        if (!Boolean.TRUE.equals(this.requested.get())) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new BreedsKeys(this.app, intent).withBreed(this.scope.breedId.get());
    }

    // :: Events

    private void onRetry() {
        reload();
    }

    private void onFocusBreed(Long breedId) {
        if (this.taxonomy == null || breedId == null || breedId.equals(this.scope.breedId.get()) || this.taxonomy
                .breeds()
                .stream()
                .noneMatch(breed -> breed.id()
                        .equals(breedId))) {
            return;
        }
        this.scope.breedId.set(breedId);
        showFocus();
    }

    private void onFocusNode(String nodeId) {
        if (nodeId == null) {
            return;
        }
        var breed = BREED_NODE.matcher(nodeId);
        if (breed.matches()) {
            onFocusBreed(Long.valueOf(breed.group(1)));
            return;
        }
        // a species or a group: only the chart goes to it (it is not the screen's identity)
        if (find(this.scope.tree.get(), nodeId) != null) {
            this.scope.centerId.set(nodeId);
        }
    }

    // :: Loading

    private void reload() {
        this.requested.set(true);
        this.scope.loading.set(true);
        this.load.start(() -> {
            var actions = this.app.actions();
            return new Taxonomy(actions.run(new SpeciesQuery())
                    .species(),
                    actions.run(new BreedQuery())
                            .breeds());
        });
    }

    private void loaded(Taxonomy taxonomy) {
        this.taxonomy = taxonomy;
        var s = this.scope;
        s.loading.set(false);
        s.error.clear();
        s.tree.set(treeOf(taxonomy));
        s.speciesCount.set(taxonomy.species()
                .size());
        s.breedCount.set(taxonomy.breeds()
                .size());
        s.petCount.set(taxonomy.species()
                .stream()
                .mapToInt(SpeciesRow::petCount)
                .sum());
        showFocus();
    }

    private void loadFailed(Exception caught) {
        this.requested.set(false);
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.breedsLoadFailed());
    }

    /** The breed in focus, once the taxonomy came; an id it does not have stays only in the address. */
    private void showFocus() {
        var s = this.scope;
        var breed = this.taxonomy == null ? null
                : this.taxonomy.breeds()
                        .stream()
                        .filter(each -> each.id()
                                .equals(s.breedId.get()))
                        .findFirst()
                        .orElse(null);
        if (breed == null) {
            s.focusName.set("");
            s.focusSpecies.set("");
            s.focusGroup.set("");
            s.focusPets.set(0);
            s.focusShare.set(0.0);
            s.focusGroupPets.set(0);
            s.centerId.set("root");
            return;
        }
        var species = this.taxonomy.species()
                .stream()
                .filter(each -> each.id()
                        .equals(breed.speciesId()))
                .findFirst()
                .orElse(null);
        var groupPets = this.taxonomy.breeds()
                .stream()
                .filter(each -> each.speciesId()
                        .equals(breed.speciesId()) && Objects.equals(each.group(), breed.group()))
                .mapToInt(BreedRow::petCount)
                .sum();
        var speciesPets = species == null ? 0 : species.petCount();
        s.focusName.set(breed.name());
        s.focusSpecies.set(species == null ? breed.speciesId() : species.name());
        s.focusGroup.set(breed.group());
        s.focusPets.set(breed.petCount());
        s.focusShare.set(speciesPets == 0 ? 0.0 : Math.round(breed.petCount() * 1000.0 / speciesPets) / 10.0);
        s.focusGroupPets.set(groupPets);
        s.centerId.set("b:" + breed.id());
    }

    /** The tree root, species, group, breed. */
    static TaxonNode treeOf(Taxonomy taxonomy) {
        var species = new ArrayList<TaxonNode>();
        for (var each : taxonomy.species()) {
            var breeds = taxonomy.breeds()
                    .stream()
                    .filter(breed -> breed.speciesId()
                            .equals(each.id()))
                    .toList();
            var groups = new ArrayList<TaxonNode>();
            var names = new LinkedHashSet<String>();
            breeds.forEach(breed -> names.add(breed.group()));
            for (var group : names) {
                var children = breeds.stream()
                        .filter(breed -> Objects.equals(breed.group(), group))
                        .map(breed -> new TaxonNode("b:" + breed.id(), breed.name(), breed.petCount(), TaxonKind.BREED,
                                List
                                        .of()))
                        .toList();
                groups.add(new TaxonNode("g:" + each.id() + ":" + group, group, children.stream()
                        .mapToInt(child -> child.pets)
                        .sum(), TaxonKind.GROUP, children));
            }
            species.add(new TaxonNode("s:" + each.id(), each.name(), each.petCount(), TaxonKind.SPECIES,
                    List.copyOf(groups)));
        }
        return new TaxonNode("root", "", species.stream()
                .mapToInt(each -> each.pets)
                .sum(), TaxonKind.ROOT, List.copyOf(species));
    }

    private static TaxonNode find(TaxonNode node, String id) {
        if (node == null) {
            return null;
        }
        if (node.id.equals(id)) {
            return node;
        }
        for (var child : node.children) {
            var found = find(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
