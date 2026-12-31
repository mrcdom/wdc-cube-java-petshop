package br.com.wdc.petshop.presentation.presenter.restricted.products.categories;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.EventOf3;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRelationKind;
import br.com.wdc.petshop.i18n.Message;

/**
 * The category model's editor ({@link ProductCategoriesPresenter}): the working copy's tree, the graph it draws (the
 * branch of the category in focus or the whole catalog), and the form of the category in focus (its name, attributes,
 * parent and relations). The view words the relations' kinds.
 */
public class ProductCategoriesScope extends Scope {

    /** How the graph links two concepts. */
    public enum LinkKind {

        /** A category holds the child: the tree. */
        CONTAINS,

        /** The child is a kind of the parent. */
        IS_A,

        /** They go together. */
        COMPATIBLE_WITH;
    }

    /** What a concept's menu offers, in the menu's order. */
    public enum MenuOption {

        /** Show it. */
        FOCUS,

        /** Add a category under it. */
        ADD_CHILD,

        /** Show its products. */
        PRODUCTS,

        /** Delete it. */
        DELETE;
    }

    public static final String CLASS_ID = "6a6f2479b8c5";

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the model did not come. */
    public final ErrorProp<Message> error = errorProp("error");

    /** How the last change or save went (kept: a failed navigation does not take it back). */
    public final Prop<Message> notice = keptProp("notice", null);

    /** Changes not saved. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    /** The user changes the model (a manager). */
    public final Prop<Boolean> canWrite = prop("canWrite", false);

    /** The working copy's categories, for the tree. */
    public final Prop<List<Item>> items = prop("items", List.of());

    /** The category in focus; {@code null}: none. */
    public final Prop<Long> focus = prop("focus");

    /** What the graph shows (the user's preference). */
    public final Prop<GraphExtent> graphView = prop("graphView", GraphExtent.BRANCH);

    public final Prop<Graph> graph = prop("graph", new Graph(List.of(), List.of(), true));

    /** The focus's name and attributes (one per line), as typed. */
    public final FieldProp<String> name = liveField(2, FormParam.asString("name"), "");

    public final FieldProp<String> attributes = liveField(3, FormParam.asString("attributes"), "");

    /** The focus's parent; {@code null}: the top level. */
    public final Prop<Long> parentId = prop("parentId");

    /** Where the focus may go: the top level, and every category neither it nor one of its descendants. */
    public final Prop<List<ParentOption>> parentOptions = prop("parentOptions", List.of());

    public final Prop<List<RelationItem>> relations = prop("relations", List.of());

    /** The focus's products, and whether it has subcategories. */
    public final Prop<Integer> focusCount = prop("focusCount", 0);

    public final Prop<Boolean> focusHasChildren = prop("focusHasChildren", false);

    /** Only a category with no products and no subcategories leaves the model. */
    public final Prop<Boolean> canDelete = prop("canDelete", false);

    /** Why the focus cannot leave; {@code null}: it can, or there is no focus. */
    public final Prop<Message> deleteHint = prop("deleteHint");

    /** Focuses a category; none, or 0, for none. */
    public final EventOf<Long> onSelect = eventOf(1, FormParam.asLong("p.categoryId"));

    /** The focus goes inside another category; 0 for the top level. */
    public final EventOf<Long> onParent = eventOf(4, FormParam.asLong("p.parentId"));

    /** A new category inside the focus. */
    public final Event onAddChild = event(5);

    /** A new top-level category. */
    public final Event onAddRoot = event(6);

    /** The focus leaves the model. */
    public final Event onDelete = event(7);

    /** A relation of the focus leaves: its kind and its target. */
    public final EventOf2<CategoryRelationKind, Long> onRemoveRelation = eventOf2(8, FormParam.asEnum("p.kind",
            CategoryRelationKind.class),
            FormParam.asLong(
                    "p.targetId"));

    /** Two concepts linked in the graph: the first becomes compatible with the second. */
    public final EventOf2<String, String> onConnect = eventOf2(9, FormParam.asString("p.from"), FormParam.asString(
            "p.to"));

    /** A concept renamed in the graph. */
    public final EventOf2<String, String> onRename = eventOf2(10, FormParam.asString("p.concept"), FormParam.asString(
            "p.name"));

    /** A concept moved in the whole catalog's graph: kept as the user's arrangement. */
    public final EventOf3<String, Integer, Integer> onMoveConcept = silentEventOf3(11, FormParam.asString("p.concept"),
            FormParam.asInt("p.x"), FormParam.asInt("p.y"));

    /** An option of a concept's menu, and the concept. */
    public final EventOf2<MenuOption, String> onMenu = eventOf2(12, FormParam.asEnum("p.option", MenuOption.class),
            FormParam.asString(
                    "p.concept"));

    public final EventOf<GraphExtent> onGraphView = eventOf(13, FormParam.asEnum("p.view", GraphExtent.class));

    public final Event onSave = event(14);

    public final Event onDiscard = event(15);

    /** Back to the list. */
    public final Event onBack = event(16);

    /** The list of the focus's products. */
    public final Event onShowProducts = event(17);

    /** A category of the tree */
    public static final class Item {

        public Long id;

        /** {@code null} for a top-level one */
        public Long parentId;

        public String name;

        /** Its products and its descendants' */
        public Integer count;

        public Item() {
        }

        public Item(Long id, Long parentId, String name, Integer count) {
            this.id = id;
            this.parentId = parentId;
            this.name = name;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Item that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.parentId, that.parentId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.parentId, this.name, this.count);
        }
    }

    /** A category as the graph draws it */
    public static final class Concept {

        /** c and the category's key: c12 */
        public String id;

        public String name;

        /** A top-level category */
        public Boolean root;

        public Double x;

        public Double y;

        /** The attributes it shows */
        public List<String> attributes;

        public Concept() {
        }

        public Concept(String id, String name, Boolean root, Double x, Double y, List<String> attributes) {
            this.id = id;
            this.name = name;
            this.root = root;
            this.x = x;
            this.y = y;
            this.attributes = attributes;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Concept that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.name, that.name) && Objects.equals(this.root, that.root)
                    && Objects.equals(this.x, that.x) && Objects.equals(this.y, that.y)
                    && Objects.equals(this.attributes, that.attributes);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.root, this.x, this.y, this.attributes);
        }
    }

    /** A line of the graph */
    public static final class Link {

        /** A concept's id */
        public String from;

        /** A concept's id */
        public String to;

        /** CONTAINS, IS_A or COMPATIBLE_WITH */
        public LinkKind kind;

        public Link() {
        }

        public Link(String from, String to, LinkKind kind) {
            this.from = from;
            this.to = to;
            this.kind = kind;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Link that && Objects.equals(this.from, that.from)
                    && Objects.equals(this.to, that.to) && Objects.equals(this.kind, that.kind);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.from, this.to, this.kind);
        }
    }

    /** What the graph draws, replaced whole when the model changes */
    public static final class Graph {

        public List<Concept> concepts;

        public List<Link> links;

        /** Every concept has its place; otherwise the editor arranges them as a tree */
        public Boolean positioned;

        public Graph() {
        }

        public Graph(List<Concept> concepts, List<Link> links, Boolean positioned) {
            this.concepts = concepts;
            this.links = links;
            this.positioned = positioned;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Graph that && Objects.equals(this.concepts, that.concepts)
                    && Objects.equals(this.links, that.links) && Objects.equals(this.positioned, that.positioned);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.concepts, this.links, this.positioned);
        }
    }

    /** A relation of the category in focus */
    public static final class RelationItem {

        /** IS_A or COMPATIBLE_WITH */
        public CategoryRelationKind kind;

        public Long targetId;

        public String targetName;

        public RelationItem() {
        }

        public RelationItem(CategoryRelationKind kind, Long targetId, String targetName) {
            this.kind = kind;
            this.targetId = targetId;
            this.targetName = targetName;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof RelationItem that && Objects.equals(this.kind, that.kind)
                    && Objects.equals(this.targetId, that.targetId) && Objects.equals(this.targetName, that.targetName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.kind, this.targetId, this.targetName);
        }
    }

    /** A category the one in focus may go inside */
    public static final class ParentOption {

        /** {@code null}: the top level */
        public Long id;

        /** Its names from the root; empty for the top level */
        public String path;

        public ParentOption() {
        }

        public ParentOption(Long id, String path) {
            this.id = id;
            this.path = path;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ParentOption that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.path, that.path);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.path);
        }
    }
}
