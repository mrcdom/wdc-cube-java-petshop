package br.com.wdc.petshop.domain.product;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** A product of the catalog. */
public class Product implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Product withId(Long id) {
        this.id = id;
        return this;
    }

    private String sku;

    public String sku() {
        return sku;
    }

    public Product withSku(String sku) {
        this.sku = sku;
        return this;
    }

    private String ean;

    public String ean() {
        return ean;
    }

    public Product withEan(String ean) {
        this.ean = ean;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Product withName(String name) {
        this.name = name;
        return this;
    }

    /** Translated; {@code null} when none. */
    private String line;

    public String line() {
        return line;
    }

    public Product withLine(String line) {
        this.line = line;
        return this;
    }

    /** By key. */
    private Category category;

    public Category category() {
        return category;
    }

    public Product withCategory(Category category) {
        this.category = category;
        return this;
    }

    /** In order (owned: written with the product). */
    private List<ProductTag> tags;

    public List<ProductTag> tags() {
        return tags;
    }

    public Product withTags(List<ProductTag> tags) {
        this.tags = tags;
        return this;
    }

    /** In cents. */
    private Integer price;

    public Integer price() {
        return price;
    }

    public Product withPrice(Integer price) {
        this.price = price;
        return this;
    }

    /** In cents. */
    private Integer cost;

    public Integer cost() {
        return cost;
    }

    public Product withCost(Integer cost) {
        this.cost = cost;
        return this;
    }

    /** By key. */
    private Supplier supplier;

    public Supplier supplier() {
        return supplier;
    }

    public Product withSupplier(Supplier supplier) {
        this.supplier = supplier;
        return this;
    }

    private Boolean active;

    public Boolean active() {
        return active;
    }

    public Product withActive(Boolean active) {
        this.active = active;
        return this;
    }

    /** Its levels, by unit: a relation the stock writes, not an owned list. */
    private List<StockLevel> stockLevels;

    public List<StockLevel> stockLevels() {
        return stockLevels;
    }

    public Product withStockLevels(List<StockLevel> stockLevels) {
        this.stockLevels = stockLevels;
        return this;
    }

    /** Derived, read-only: the sum of the levels' quantities (of the ambient's stock unit, or of every unit). */
    private Integer stock;

    public Integer stock() {
        return stock;
    }

    public Product withStock(Integer stock) {
        this.stock = stock;
        return this;
    }

    /** Derived, read-only: the sum of the levels' minimums (likewise). */
    private Integer minimum;

    public Integer minimum() {
        return minimum;
    }

    public Product withMinimum(Integer minimum) {
        this.minimum = minimum;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
