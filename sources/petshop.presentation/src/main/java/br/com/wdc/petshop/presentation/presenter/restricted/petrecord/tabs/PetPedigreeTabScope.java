package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.i18n.Message;

/** The pet record's Pedigree tab: the pet and its ancestors up to the great-grandparents, and its offspring. */
public class PetPedigreeTabScope extends Scope {

    public static final String CLASS_ID = "b5e1c7a39d02";

    /** The tree, the pet at its root; {@code null} until it comes. */
    public final Prop<PedigreeItem> tree = prop("tree");

    public final Prop<List<Relative>> offspring = prop("offspring", List.of());

    /** The known ancestors, the pet aside. */
    public final Prop<Integer> knownCount = prop("knownCount", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** Opens a relative's record, in the same place. */
    public final EventOf<Long> onOpenPet = eventOf(1, FormParam.asLong("p.petId"));

    public final Event onRetry = event(2);

    /** A node of the tree. */
    public static final class PedigreeItem {

        /** Where the node is from the root ({@code father.mother}); empty at the root. The view words its role. */
        public String path;

        /** The pet; {@code null} for an unknown ancestor. */
        public Long petId;

        public String name;

        /** Empty when none. */
        public String breedName;

        /** {@code YYYY-MM-DD}; {@code null} when unknown. */
        public String birth;

        /** M or F. */
        public Sex sex;

        public Download picture;

        /** The father and the mother, in this order: the unknown ones only as far as the parents. */
        public List<PedigreeItem> parents;

        public PedigreeItem() {
            // a row the presenter fills field by field
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PedigreeItem that && Objects.equals(this.path, that.path) && Objects.equals(
                    this.petId, that.petId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.breedName,
                            that.breedName)
                    && Objects.equals(this.birth, that.birth) && Objects.equals(this.sex,
                            that.sex)
                    && this.picture == that.picture && Objects.equals(this.parents,
                            that.parents);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.path, this.petId, this.name);
        }
    }

    /** An offspring. */
    public static final class Relative {

        public Long petId;

        public String name;

        public Sex sex;

        public String birth;

        public Download picture;

        public Relative() {
            // a row the presenter fills field by field
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Relative that && Objects.equals(this.petId, that.petId) && Objects.equals(
                    this.name, that.name) && Objects.equals(this.sex, that.sex)
                    && Objects.equals(this.birth,
                            that.birth)
                    && this.picture == that.picture;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.petId, this.name);
        }
    }
}
