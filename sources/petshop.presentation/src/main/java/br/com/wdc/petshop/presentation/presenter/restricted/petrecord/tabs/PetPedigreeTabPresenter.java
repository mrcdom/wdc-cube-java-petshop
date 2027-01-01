package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.pet.PedigreeGet;
import br.com.wdc.petshop.api.pet.PedigreeGet.Pedigree;
import br.com.wdc.petshop.api.pet.PedigreeGet.PedigreeNode;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.picture.Pictures;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPedigreeTabScope.PedigreeItem;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPedigreeTabScope.Relative;

/**
 * The pet record's Pedigree tab: the tree up to the great-grandparents (an unknown ancestor shown only as far as the
 * parents) and the offspring; a relative opens in the same record.
 */
public class PetPedigreeTabPresenter
        extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetPedigreeTabScope> implements PetRecordTab {

    /** The generations shown above the pet. */
    static final int GENERATIONS = 3;

    private final Prop<Long> loadedFor = state("loadedFor");

    private final Delivery<Pedigree> load = this.<Pedigree>delivery(this::loaded, this::loadFailed)
            .complementary();

    public PetPedigreeTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetPedigreeTabScope());
        this.scope.onOpenPet.bind(this::onOpenPet);
        this.scope.onRetry.bind(this::onRetry);
    }

    @Override
    public void enter(boolean created) {
        var petId = this.owner.petId();
        if (petId != null && !petId.equals(this.loadedFor.get())) {
            reload(petId);
        }
    }

    /** The root is the pet itself: a change of its name, breed or photo follows. */
    @Override
    public void showPet(PetRow pet) {
        var tree = this.scope.tree.get();
        if (tree == null || !Objects.equals(tree.petId, pet.id())) {
            return;
        }
        var root = new PedigreeItem();
        root.path = tree.path;
        root.petId = pet.id();
        root.name = pet.name();
        root.breedName = pet.breedName();
        root.birth = pet.birth();
        root.sex = pet.sex();
        root.picture = this.app.pictures()
                .pet(pet.id(), pet.mainPhotoId(), null);
        root.parents = tree.parents;
        this.scope.tree.set(root);
    }

    private void onOpenPet(Long petId) {
        if (petId != null) {
            this.owner.openPet(petId);
        }
    }

    private void onRetry() {
        var petId = this.owner.petId();
        if (petId != null) {
            reload(petId);
        }
    }

    private void reload(long petId) {
        this.loadedFor.set(petId);
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new PedigreeGet().withPetId(petId))
                .pedigree());
    }

    private void loaded(Pedigree pedigree) {
        if (pedigree.pet() == null || !Objects.equals(pedigree.pet()
                .id(), this.loadedFor.get())) {
            return;
        }
        var s = this.scope;
        s.loading.set(false);
        s.error.clear();
        var pictures = this.app.pictures();
        var tree = itemOf(pedigree.pet(), "", pedigree.pet()
                .sex(), pictures);
        s.tree.set(tree);
        s.knownCount.set(known(tree));
        s.offspring.set(pedigree.children()
                .stream()
                .map(child -> {
                    var relative = new Relative();
                    relative.petId = child.id();
                    relative.name = child.name();
                    relative.sex = child.sex();
                    relative.birth = child.birth();
                    relative.picture = pictures.pet(child.id(), child.mainPhotoId(), null);
                    return relative;
                })
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.petsPedigreeLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    /** The node at {@code path}: an unknown one (no pet) only as far as the parents. */
    static PedigreeItem itemOf(PedigreeNode node, String path, Sex sex, Pictures pictures) {
        var item = new PedigreeItem();
        item.path = path;
        item.sex = sex;
        var depth = path.isEmpty() ? 0 : path.split("\\.").length;
        if (node == null) {
            item.name = "";
            item.breedName = "";
            item.parents = List.of();
            return item;
        }
        item.petId = node.id();
        item.name = node.name();
        item.breedName = node.breedName();
        item.birth = node.birth();
        item.sex = node.sex();
        item.picture = pictures.pet(node.id(), node.mainPhotoId(), null);
        var parents = new ArrayList<PedigreeItem>();
        if (depth < GENERATIONS) {
            var father = itemOf(node.father(), path.isEmpty() ? "father" : path + ".father", Sex.M, pictures);
            var mother = itemOf(node.mother(), path.isEmpty() ? "mother" : path + ".mother", Sex.F, pictures);
            // past the parents, an unknown ancestor is worth no node
            for (var parent : List.of(father, mother)) {
                if (depth == 0 || parent.petId != null) {
                    parents.add(parent);
                }
            }
        }
        item.parents = List.copyOf(parents);
        return item;
    }

    private static int known(PedigreeItem item) {
        var count = 0;
        for (var parent : item.parents) {
            count += (parent.petId != null ? 1 : 0) + known(parent);
        }
        return count;
    }
}
