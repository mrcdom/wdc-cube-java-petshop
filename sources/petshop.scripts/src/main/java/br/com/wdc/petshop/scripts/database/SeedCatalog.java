package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY_ATTRIBUTE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY_RELATION;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT_TAG;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_LEVEL;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER_CONTACT;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.jooq.DSLContext;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The catalog: the 60 categories (in three levels, with their attributes and ontology relations), the 80 suppliers, the
 * 5000 products and each product's stock in each unit: the TypeScript seed's {@code catalog/}, draw by draw in the same
 * order. The categories and the definitions of the leaves' products are a data table ({@code seed/catalog.json}).
 */
final class SeedCatalog {

    /** How a leaf category's products are made. */
    record Leaf(List<Text> nouns, List<Text> variants, List<Text> sizes, int priceMin, int priceMax, List<String> tags,
            boolean perishable, int weight) {
    }

    record Relation(String kind, long targetId) {
    }

    record Category(long id, Long parentId, Text name, List<Text> attributes, List<Relation> relations, Leaf leaf) {
    }

    record Contact(String name, String phone, String email) {
    }

    record Supplier(long id, String name, String cnpj, int leadDays, List<Contact> contacts) {
    }

    record Product(long id, String sku, String ean, Text name, Text line, long categoryId, List<String> tags, int price,
            int cost, long supplierId, boolean active) {
    }

    record StockLevel(long productId, long unitId, int quantity, int minimum, String batch, LocalDate expires) {
    }

    record Catalog(List<Category> categories, List<Supplier> suppliers, List<Product> products,
            List<StockLevel> stock) {
    }

    static final int SUPPLIER_COUNT = 80;

    static final int PRODUCT_COUNT = 5000;

    /** The tags a product may get besides its leaf's, each with its chance. */
    private static final List<Map.Entry<String, Double>> EXTRA_TAGS = List.of(Map.entry("premium", 0.18),
            Map.entry("super-premium", 0.06), Map.entry("natural", 0.1), Map.entry("hipoalergenico", 0.05),
            Map.entry("grain-free", 0.04), Map.entry("sem-corantes", 0.08), Map.entry("promocao", 0.1),
            Map.entry("lancamento", 0.06), Map.entry("importado", 0.07), Map.entry("eco", 0.05));

    // :: Categories

    private static List<Category> categories;

    /** The categories, ids from 1 in the tree's traversal order. */
    static synchronized List<Category> categories() {
        if (categories == null) {
            var list = new ArrayList<Category>();
            for (var element : SeedData.table("catalog")
                    .getAsJsonArray("categories")) {
                list.add(category(element.getAsJsonObject()));
            }
            categories = List.copyOf(list);
        }
        return categories;
    }

    private static Category category(JsonObject json) {
        var relations = new ArrayList<Relation>();
        for (var element : json.getAsJsonArray("relations")) {
            var relation = element.getAsJsonObject();
            relations.add(new Relation(relation.get("kind")
                    .getAsString(),
                    relation.get("targetId")
                            .getAsLong()));
        }
        Leaf leaf = null;
        if (json.has("leaf")) {
            var l = json.getAsJsonObject("leaf");
            var price = l.getAsJsonArray("price");
            leaf = new Leaf(texts(l.getAsJsonArray("nouns")), texts(l.getAsJsonArray("variants")), texts(l
                    .getAsJsonArray("sizes")), price.get(0)
                            .getAsInt(),
                    price.get(1)
                            .getAsInt(),
                    SeedNames.strings(l.getAsJsonArray("tags")), l.get("perishable")
                            .getAsBoolean(),
                    l.get("weight")
                            .getAsInt());
        }
        var parent = json.get("parentId");
        return new Category(json.get("id")
                .getAsLong(), parent == null || parent.isJsonNull() ? null : parent.getAsLong(),
                Text.of(json
                        .getAsJsonObject("name")),
                texts(json.getAsJsonArray("attributes")), List.copyOf(relations), leaf);
    }

    private static List<Text> texts(JsonArray array) {
        return array.asList()
                .stream()
                .map(element -> Text.of(element.getAsJsonObject()))
                .toList();
    }

    // :: Generation

    static Catalog generate(SeedContext ctx) {
        var categories = categories();
        var roots = categories.stream()
                .filter(category -> category.parentId() == null)
                .map(Category::id)
                .toList();
        var specialties = new LinkedHashMap<Long, List<Long>>();
        var suppliers = suppliers(ctx, roots, specialties);
        var products = products(ctx, categories, specialties);
        var stock = stock(ctx, categories, products, popularity(ctx, products));
        return new Catalog(categories, suppliers, products, stock);
    }

    /** The suppliers, each with one or two root categories it specializes in. */
    private static List<Supplier> suppliers(SeedContext ctx, List<Long> roots, Map<Long, List<Long>> specialties) {
        var rng = ctx.rng("fornecedores");
        var words = SeedNames.get();
        var suppliers = new ArrayList<Supplier>();
        var names = new HashSet<String>();
        for (long id = 1; id <= SUPPLIER_COUNT; id++) {
            String name;
            do {
                name = rng.pick(words.supplierPrefixes) + " " + rng.pick(words.supplierCores) + " " + rng.pick(List.of(
                        "Ltda", "S.A.", "Eireli", "Ltda ME"));
            } while (names.contains(name));
            names.add(name);
            var slug = SeedText.normalize(name.split(" ")[1])
                    .replaceAll("[^a-z]", "");
            var contacts = new ArrayList<Contact>();
            var count = rng.integer(1, 3);
            for (var i = 0; i < count; i++) {
                var first = rng.pick(rng.chance(0.5) ? words.firstNamesF : words.firstNamesM);
                var contactName = first + " " + rng.pick(words.lastNames);
                var phone = rng.pick(List.of("11", "19", "41", "31", "21", "51")) + "3" + rng.digits(7);
                var email = SeedText.normalize(first)
                        .replaceAll("[^a-z]", "") + "@" + slug + id + ".example";
                contacts.add(new Contact(contactName, phone, email));
            }
            var cnpj = SeedText.randomCnpj(rng);
            var leadDays = rng.pick(List.of(2, 3, 5, 7, 10, 15));
            suppliers.add(new Supplier(id, name, cnpj, leadDays, List.copyOf(contacts)));
            specialties.put(id, rng.sample(roots, rng.integer(1, 2)));
        }
        return List.copyOf(suppliers);
    }

    private static Text compose(UnaryOperator<String> build) {
        return new Text(build.apply("en"), build.apply("pt"), build.apply("it"));
    }

    private static String of(Text text, String language) {
        return switch (language) {
        case "pt" -> text.pt();
        case "it" -> text.it();
        default -> text.en();
        };
    }

    /** The products, in the leaf categories (by their weights), from the suppliers of the category's root. */
    private static List<Product> products(SeedContext ctx, List<Category> categories,
            Map<Long, List<Long>> specialties) {
        var rng = ctx.rng("produtos");
        var brands = SeedNames.get().brands;
        var suppliersByRoot = new LinkedHashMap<Long, List<Long>>();
        specialties.forEach((supplierId, roots) -> roots.forEach(root -> suppliersByRoot.computeIfAbsent(root,
                _ -> new ArrayList<>())
                .add(supplierId)));
        var allSuppliers = List.copyOf(specialties.keySet());
        var leafWeights = categories.stream()
                .filter(category -> category.leaf() != null)
                .map(category -> Map.entry(category, category.leaf()
                        .weight()))
                .toList();
        var names = new HashSet<String>();
        var products = new ArrayList<Product>();
        for (long id = 1; id <= PRODUCT_COUNT; id++) {
            var category = rng.weighted(leafWeights);
            var leaf = category.leaf();
            var named = nameOf(rng, leaf, brands, names, id);
            var name = named.name();
            var line = named.line();
            var price = (int) (Math.round((leaf.priceMin() + (leaf.priceMax() - leaf.priceMin()) * StrictMath.pow(rng
                    .next(), 1.7)) / 100) * 100 - 10);
            var tags = tagsOf(rng, leaf);
            var suppliers = suppliersByRoot.getOrDefault(rootOf(categories, category), allSuppliers);
            var ean = SeedText.randomEan(rng);
            var cost = (int) (Math.round(price * (0.52 + rng.next() * 0.18) / 10) * 10);
            var supplierId = rng.pick(suppliers);
            var active = rng.chance(0.96);
            products.add(new Product(id, "PC-%05d".formatted(id), ean, name, line, category.id(), List.copyOf(tags),
                    price, cost, supplierId, active));
        }
        return List.copyOf(products);
    }

    private static long rootOf(List<Category> categories, Category category) {
        var current = category;
        while (current.parentId() != null) {
            current = categories.get((int) (current.parentId() - 1));
        }
        return current.id();
    }

    /** Each product's popularity (0 to 1, by id): a few sell a lot; an inactive one, nothing. */
    static double[] popularity(SeedContext ctx, List<Product> products) {
        var rng = ctx.rng("popularidade");
        var values = new double[products.size() + 1];
        for (var product : products) {
            values[(int) product.id()] = product.active() ? StrictMath.pow(rng.next(), 4) : 0;
        }
        return values;
    }

    /** Each product's stock in each unit; a perishable one with a batch and an expiry. */
    private static List<StockLevel> stock(SeedContext ctx, List<Category> categories, List<Product> products,
            double[] popularity) {
        var rng = ctx.rng("estoque");
        var levels = new ArrayList<StockLevel>(products.size() * 4);
        for (var product : products) {
            var leaf = categories.get((int) (product.categoryId() - 1))
                    .leaf();
            var perishable = leaf != null && leaf.perishable();
            for (long unitId = 1; unitId <= 4; unitId++) {
                var minimum = (int) Math.max(2, Math.round(3 + popularity[(int) product.id()] * 25 + rng.integer(0,
                        4)));
                var quantity = quantityOf(rng, minimum);
                var batch = perishable ? (char) ('A' + rng.integer(0, 25)) + rng.digits(5) : "";
                LocalDate expires = null;
                if (perishable) {
                    expires = ctx.anchor()
                            .plusDays(rng.chance(0.04) ? rng.integer(-5, 20) : rng.integer(21, 540));
                }
                levels.add(new StockLevel(product.id(), unitId, quantity, minimum, batch, expires));
            }
        }
        return List.copyOf(levels);
    }

    private record Named(Text name, Text line) {
    }

    /**
     * A product's name, not taken yet (fifty tries, then the id after it), and its line; the brand (a proper name) is
     * the same in every language, first in English.
     */
    private static Named nameOf(SeedRng rng, Leaf leaf, List<String> brands, Set<String> names, long id) {
        Text name;
        Text line;
        var tries = 0;
        do {
            var noun = rng.pick(leaf.nouns());
            var brand = rng.pick(brands);
            line = compose(l -> "en".equals(l) ? brand + " " + noun.en() : of(noun, l) + " " + brand);
            var variant = rng.pick(leaf.variants());
            var size = rng.pick(leaf.sizes());
            var base = line;
            name = compose(l -> of(base, l) + " " + of(variant, l) + " " + of(size, l));
        } while (names.contains(name.pt()) && ++tries < 50);
        if (names.contains(name.pt())) {
            var repeated = name;
            name = compose(l -> of(repeated, l) + " (" + id + ")");
        }
        names.add(name.pt());
        return new Named(name, line);
    }

    /** A product's tags: most of its leaf's (one at least), now and then an extra one. */
    private static List<String> tagsOf(SeedRng rng, Leaf leaf) {
        var tags = new ArrayList<String>();
        for (var tag : leaf.tags()) {
            if (leaf.tags()
                    .size() == 1 || rng.chance(0.7)) {
                tags.add(tag);
            }
        }
        if (tags.isEmpty()) {
            tags.add(leaf.tags()
                    .get(0));
        }
        for (var extra : EXTRA_TAGS) {
            if (rng.chance(extra.getValue())) {
                tags.add(extra.getKey());
            }
        }
        return tags;
    }

    /** A stock's quantity: out of stock, low (under the minimum), or a healthy one, the draws in that order. */
    private static int quantityOf(SeedRng rng, int minimum) {
        var roll = rng.next();
        if (roll < 0.03) {
            return 0;
        }
        if (roll < 0.11) {
            return rng.integer(1, minimum - 1);
        }
        return (int) Math.round(minimum * (1.1 + rng.next() * 3.5));
    }

    // :: Loading

    /**
     * Loads the categories (the relations after every category), the suppliers, the products and the stock levels, and
     * fills the products' sums of their levels; answers the counts of the categories, suppliers and products.
     */
    static int[] load(DSLContext dsl, Catalog catalog) {
        var c = EN_CATEGORY;
        SeedLoad.rows(dsl, c, List.of(c.ID, c.PARENT_ID, c.NAME, c.NAME_PT, c.NAME_IT), catalog.categories(),
                row -> Arrays.asList(row.id(), row.parentId(), row.name()
                        .en(),
                        row.name()
                                .pt(),
                        row.name()
                                .it()));
        var attributes = new ArrayList<Object[]>();
        var relations = new ArrayList<Object[]>();
        for (var category : catalog.categories()) {
            for (var i = 0; i < category.attributes()
                    .size(); i++) {
                var name = category.attributes()
                        .get(i);
                attributes.add(new Object[] { category.id(), i + 1, name.en(), name.pt(), name.it() });
            }
            for (var i = 0; i < category.relations()
                    .size(); i++) {
                var relation = category.relations()
                        .get(i);
                relations.add(new Object[] { category.id(), i + 1, relation.kind()
                        .toUpperCase(Locale.ROOT), relation.targetId() });
            }
        }
        var a = EN_CATEGORY_ATTRIBUTE;
        SeedLoad.rows(dsl, a, List.of(a.CATEGORY_ID, a.POSITION, a.NAME, a.NAME_PT, a.NAME_IT), attributes,
                Arrays::asList);
        var r = EN_CATEGORY_RELATION;
        SeedLoad.rows(dsl, r, List.of(r.CATEGORY_ID, r.POSITION, r.KIND, r.TARGET_ID), relations, Arrays::asList);

        var s = EN_SUPPLIER;
        SeedLoad.rows(dsl, s, List.of(s.ID, s.NAME, s.CNPJ, s.LEAD_DAYS), catalog.suppliers(), row -> Arrays.asList(row
                .id(), row.name(), row.cnpj(), row.leadDays()));
        var contacts = new ArrayList<Object[]>();
        for (var supplier : catalog.suppliers()) {
            for (var i = 0; i < supplier.contacts()
                    .size(); i++) {
                var contact = supplier.contacts()
                        .get(i);
                contacts.add(new Object[] { supplier.id(), i + 1, contact.name(), contact.phone(), contact.email() });
            }
        }
        var sc = EN_SUPPLIER_CONTACT;
        SeedLoad.rows(dsl, sc, List.of(sc.SUPPLIER_ID, sc.POSITION, sc.NAME, sc.PHONE, sc.EMAIL), contacts,
                Arrays::asList);

        var p = EN_PRODUCT;
        SeedLoad.rows(dsl, p, List.of(p.ID, p.SKU, p.EAN, p.NAME, p.NAME_PT, p.NAME_IT, p.LINE, p.LINE_PT, p.LINE_IT,
                p.CATEGORY_ID, p.PRICE, p.COST, p.SUPPLIER_ID, p.ACTIVE), catalog.products(),
                row -> Arrays.asList(row
                        .id(), row.sku(), row.ean(),
                        row.name()
                                .en(),
                        row.name()
                                .pt(),
                        row.name()
                                .it(),
                        row.line()
                                .en(),
                        row.line()
                                .pt(),
                        row.line()
                                .it(),
                        row.categoryId(), row.price(), row.cost(), row.supplierId(), row.active()));
        var tags = new ArrayList<Object[]>();
        for (var product : catalog.products()) {
            for (var i = 0; i < product.tags()
                    .size(); i++) {
                tags.add(new Object[] { product.id(), i + 1, product.tags()
                        .get(i) });
            }
        }
        var g = EN_PRODUCT_TAG;
        SeedLoad.rows(dsl, g, List.of(g.PRODUCT_ID, g.POSITION, g.TAG), tags, Arrays::asList);

        var l = EN_STOCK_LEVEL;
        SeedLoad.rows(dsl, l, List.of(l.PRODUCT_ID, l.UNIT_ID, l.QUANTITY, l.MINIMUM, l.BATCH, l.EXPIRES), catalog
                .stock(),
                row -> Arrays.asList(row.productId(), row.unitId(), row.quantity(), row.minimum(), row
                        .batch(), row.expires()));
        dsl.execute("""
                UPDATE EN_PRODUCT p SET STOCK_TOTAL = s.QUANTITY, MINIMUM_TOTAL = s.MINIMUM
                FROM (SELECT PRODUCT_ID, SUM(QUANTITY)::INT AS QUANTITY, SUM(MINIMUM)::INT AS MINIMUM
                      FROM EN_STOCK_LEVEL GROUP BY PRODUCT_ID) s
                WHERE s.PRODUCT_ID = p.ID""");

        SeedLoad.sequenceAfter(dsl, "sq_category", "en_category");
        SeedLoad.sequenceAfter(dsl, "sq_supplier", "en_supplier");
        SeedLoad.sequenceAfter(dsl, "sq_product", "en_product");
        return new int[] { catalog.categories()
                .size(),
                catalog.suppliers()
                        .size(),
                catalog.products()
                        .size(),
                catalog.stock()
                        .size() };
    }
}
