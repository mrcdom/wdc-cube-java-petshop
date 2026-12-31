package br.com.wdc.petshop.presentation.presenter.restricted.breeds;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * The breeds ({@link BreedsPresenter}): the taxonomy species, group, breed, the node the chart centers on, and the
 * breed in focus with its figures. The view words the numbers.
 */
public class BreedsScope extends Scope {

    public static final String CLASS_ID = "f6ef5b29753a";

    public final Prop<Boolean> loading = prop("loading", true);

    /** Why the taxonomy did not come. */
    public final ErrorProp<Message> error = errorProp("error");

    /** The taxonomy, once it comes. */
    public final Prop<TaxonNode> tree = prop("tree");

    /** How many species, breeds and pets there are. */
    public final Prop<Integer> speciesCount = prop("speciesCount", 0);

    public final Prop<Integer> breedCount = prop("breedCount", 0);

    public final Prop<Integer> petCount = prop("petCount", 0);

    /** The breed in focus (from the address). */
    public final Prop<Long> breedId = prop("breedId");

    /** The node the chart centers on: the breed in focus, or a species or group picked. */
    public final Prop<String> centerId = prop("centerId", "root");

    /** The breed in focus: its name, species, group, pets, its share of its species', and its group's pets. */
    public final Prop<String> focusName = prop("focusName", "");

    public final Prop<String> focusSpecies = prop("focusSpecies", "");

    public final Prop<String> focusGroup = prop("focusGroup", "");

    public final Prop<Integer> focusPets = prop("focusPets", 0);

    /** In percent, one decimal. */
    public final Prop<Double> focusShare = prop("focusShare", 0.0);

    public final Prop<Integer> focusGroupPets = prop("focusGroupPets", 0);

    /** A breed, by its id. */
    public final EventOf<Long> onFocusBreed = eventOf(1, FormParam.asLong("p.breedId"));

    /** Any node (species, group or breed), by its id in the chart. */
    public final EventOf<String> onFocusNode = eventOf(2, FormParam.asString("p.nodeId"));

    public final Event onRetry = event(3);

    /** What a node of the taxonomy stands for. */
    public enum TaxonKind {

        /** Every species. */
        ROOT,

        /** A species. */
        SPECIES,

        /** A group of a species' breeds. */
        GROUP,

        /** A breed. */
        BREED;
    }

    /** A node of the taxonomy: the root, a species, a group or a breed (the list and the chart draw the same tree) */
    public static final class TaxonNode {

        /** root, s:dog, g:dog:Companion or b:12 */
        public String id;

        /** Its name; empty for the root, which the view words */
        public String name;

        /** The pets under it */
        public Integer pets;

        /** What it stands for */
        public TaxonKind kind;

        public List<TaxonNode> children;

        public TaxonNode() {
        }

        public TaxonNode(String id, String name, Integer pets, TaxonKind kind, List<TaxonNode> children) {
            this.id = id;
            this.name = name;
            this.pets = pets;
            this.kind = kind;
            this.children = children;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TaxonNode that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.name, that.name) && Objects.equals(this.pets, that.pets)
                    && Objects.equals(this.kind, that.kind) && Objects.equals(this.children, that.children);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.pets, this.kind, this.children);
        }
    }
}
