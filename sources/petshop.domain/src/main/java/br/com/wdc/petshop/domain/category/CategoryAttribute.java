package br.com.wdc.petshop.domain.category;



/** An attribute of a category: a child of the category, written with it. */
public class CategoryAttribute {

    private Category category;

    public Category category() {
        return category;
    }

    public CategoryAttribute withCategory(Category category) {
        this.category = category;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public CategoryAttribute withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public CategoryAttribute withName(String name) {
        this.name = name;
        return this;
    }
}
