package br.com.wdc.petshop.domain.product;



/** A tag of a product: a child of the product, written with it. */
public class ProductTag {

    private Product product;

    public Product product() {
        return product;
    }

    public ProductTag withProduct(Product product) {
        this.product = product;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public ProductTag withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** A code ({@code caes}, {@code premium}, ...). */
    private String tag;

    public String tag() {
        return tag;
    }

    public ProductTag withTag(String tag) {
        this.tag = tag;
        return this;
    }
}
