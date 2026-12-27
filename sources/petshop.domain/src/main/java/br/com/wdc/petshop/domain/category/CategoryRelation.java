package br.com.wdc.petshop.domain.category;



/** A relation of a category with another: a child of the category, written with it. */
public class CategoryRelation {

    private Category category;

    public Category category() {
        return category;
    }

    public CategoryRelation withCategory(Category category) {
        this.category = category;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public CategoryRelation withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private CategoryRelationKind kind;

    public CategoryRelationKind kind() {
        return kind;
    }

    public CategoryRelation withKind(CategoryRelationKind kind) {
        this.kind = kind;
        return this;
    }

    /** By key. */
    private Category target;

    public Category target() {
        return target;
    }

    public CategoryRelation withTarget(Category target) {
        this.target = target;
        return this;
    }
}
