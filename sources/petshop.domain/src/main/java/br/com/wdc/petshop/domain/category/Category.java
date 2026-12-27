package br.com.wdc.petshop.domain.category;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;

/** A category of the product catalog: a tree. */
public class Category implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Category withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key; none for a root. */
    private Category parent;

    public Category parent() {
        return parent;
    }

    public Category withParent(Category parent) {
        this.parent = parent;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Category withName(String name) {
        this.name = name;
        return this;
    }

    /** In order (owned: written with the category); each name translated. */
    private List<CategoryAttribute> attributes;

    public List<CategoryAttribute> attributes() {
        return attributes;
    }

    public Category withAttributes(List<CategoryAttribute> attributes) {
        this.attributes = attributes;
        return this;
    }

    /** Its ontology relations, in order (owned: written with the category). */
    private List<CategoryRelation> relations;

    public List<CategoryRelation> relations() {
        return relations;
    }

    public Category withRelations(List<CategoryRelation> relations) {
        this.relations = relations;
        return this;
    }

    /** The categories under it. */
    private List<Category> children;

    public List<Category> children() {
        return children;
    }

    public Category withChildren(List<Category> children) {
        this.children = children;
        return this;
    }

    /** Derived, read-only: how many products it has (its own, not its descendants'). */
    private Integer productCount;

    public Integer productCount() {
        return productCount;
    }

    public Category withProductCount(Integer productCount) {
        this.productCount = productCount;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
