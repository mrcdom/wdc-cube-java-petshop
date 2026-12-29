package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.FieldMismatchStrategy;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportError;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportProgress;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportResult;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.i18n.ApiErrorKeys;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.i18n.TypedNumbers;

/**
 * Imports products from a spreadsheet, as the TypeScript pet shop does: a header ({@code sku;name;category;price;cost;
 * supplier;ean;tags}; {@code ;} or {@code ,}, double quotes; name, category and price required), then a product a line:
 * with a SKU, that product changes, an empty column keeping its value; with none, a product is registered (cost 60% of
 * the price, supplier 1, when absent). Prices in reais, with a comma or a dot; category and supplier by key; tags
 * separated by {@code |}. A line's errors do not stop the others: they come in the result, in the request's language.
 * It reports each line done, at the demo's pace (pet shop D42); a caller who no longer wants the answer stops it, and
 * nothing it wrote stays.
 */
public final class ProductImportImpl implements ApiCall<ProductImport, ImportResult> {

    /** How long a line takes at the demo's pace, in milliseconds. */
    static final int LINE_MILLIS = 40;

    /** The two ways of writing a number: a decimal comma, a decimal point. */
    private static final List<String> CONVENTIONS = List.of("pt-BR", "en-US");

    private final ApiContext context;

    private final Repos repos;

    ProductImportImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ImportResult run(ProductImport action) {
        this.context.requireRole(ProductImport.ROLES);
        var records = recordsOf(action);
        var header = records.get(0)
                .cells()
                .stream()
                .map(cell -> cell.toLowerCase(Locale.ROOT))
                .toList();
        requireColumns(header);
        var categories = AuxCategoryTree.read(this.repos);
        var reader = new AuxProductFieldsReader(this.repos);
        var registration = new AuxProductRegistration(this.repos);
        var bySku = productsOf(records, header);
        var language = PetshopMessages.language(this.context.language());
        var progress = this.context.progress(action);
        var rows = records.size() - 1;
        var created = 0;
        var updated = 0;
        var errors = new ArrayList<ImportError>();
        progress.report(new ImportProgress(0, rows));
        for (var index = 1; index < records.size(); index++) {
            if (!progress.wanted()) {
                throw new ApiException(Api.Error.UNAVAILABLE);
            }
            pause();
            var cells = records.get(index);
            try {
                if (importLine(lineOf(header, cells), bySku, reader, registration, categories, language)) {
                    created++;
                } else {
                    updated++;
                }
            } catch (ApiException refused) {
                errors.add(new ImportError(cells.line(), textOf(refused, language)));
            }
            progress.report(new ImportProgress(index, rows));
        }
        return new ImportResult(created, updated, List.copyOf(errors));
    }

    /** The file's records, its byte-order mark aside; a file with none is refused. */
    private static List<Cells> recordsOf(ProductImport action) {
        var text = action.file() == null || action.file()
                .csv() == null ? ""
                        : action.file()
                                .csv();
        var records = records(text.startsWith("\uFEFF") ? text.substring(1) : text);
        if (records.isEmpty()) {
            throw new ApiException(CatalogStructs.Error.FILE_EMPTY);
        }
        return records;
    }

    /** The products of the SKUs the file names, not the catalog: what is read follows the file. */
    private Map<String, Product> productsOf(List<Cells> records, List<String> header) {
        var products = this.repos.products();
        var bySku = new HashMap<String, Product>();
        Blocks.ofKeys(skusOf(records, header), block -> products.fetch(new ProductCriteria()
                .withSku(sku -> sku.in(block))
                .withProjection(AuxProductRows.recordProjection())))
                .forEach(product -> bySku.put(product.sku(), product));
        return bySku;
    }

    /** A record's cells by their column's name. */
    private static Map<String, String> lineOf(List<String> header, Cells cells) {
        var line = new LinkedHashMap<String, String>();
        for (var column = 0; column < header.size(); column++) {
            line.put(header.get(column), cells.get(column));
        }
        return line;
    }

    /** The SKUs the file's lines name, each once; none when it has no SKU column. */
    private static List<String> skusOf(List<Cells> records, List<String> header) {
        var column = header.indexOf("sku");
        if (column < 0) {
            return List.of();
        }
        return records.stream()
                .skip(1)
                .map(cells -> cells.get(column))
                .filter(sku -> !sku.isEmpty())
                .distinct()
                .toList();
    }

    /** The header has the columns a new product needs. */
    private static void requireColumns(List<String> header) {
        for (var required : List.of("name", "category", "price")) {
            if (!header.contains(required)) {
                throw new ApiException(CatalogStructs.Error.COLUMN_MISSING, Map.of("column", required));
            }
        }
    }

    /**
     * Writes a line: the product of its SKU, changed, or a new one when it has none; answers whether it is new.
     *
     * @throws ApiException when the line is refused
     */
    private static boolean importLine(Map<String, String> line, Map<String, Product> bySku,
            AuxProductFieldsReader reader, AuxProductRegistration registration, AuxCategoryTree categories,
            String language) {
        var sku = line.getOrDefault("sku", "");
        var current = sku.isEmpty() ? null : bySku.get(sku);
        if (!sku.isEmpty() && current == null) {
            throw new ApiException(CatalogStructs.Error.SKU_MISSING, Map.of("sku", sku));
        }
        var fields = fieldsOf(line, current, language);
        if (current == null) {
            registration.insert(reader.read(fields, null, categories));
            return true;
        }
        var next = reader.read(fields, current.id(), categories);
        registration.update(current, next);
        bySku.put(sku, next.withSku(sku));
        return false;
    }

    /** A line's fields: a new product's, or the current one's with the columns the line fills. */
    private static Fields fieldsOf(Map<String, String> line, Product current, String language) {
        var name = line.getOrDefault("name", "");
        var category = line.getOrDefault("category", "");
        var price = line.getOrDefault("price", "");
        var cost = line.getOrDefault("cost", "");
        var supplier = line.getOrDefault("supplier", "");
        var ean = line.getOrDefault("ean", "");
        var tags = line.getOrDefault("tags", "");
        if (current == null && price.isEmpty()) {
            throw new ApiException(CatalogStructs.Error.PRICE_EMPTY);
        }
        if (current == null && name.isEmpty()) {
            throw new ApiException(CatalogStructs.Error.NAME_EMPTY);
        }
        if (current == null && category.isEmpty()) {
            throw new ApiException(CatalogStructs.Error.CATEGORY_EMPTY);
        }
        var base = current == null ? new Fields(null, "", null, 1L, List.of(), null, null, true) : Fields.of(current);
        var cents = price.isEmpty() ? base.price() : money(price, language);
        return new Fields(name.isEmpty() ? base.name() : name, ean.isEmpty() ? base.ean() : ean,
                category.isEmpty() ? base.categoryId() : key(category, CatalogStructs.Error.CATEGORY_MISSING), supplier
                        .isEmpty() ? base.supplierId() : key(supplier, CatalogStructs.Error.SUPPLIER_MISSING),
                tags.isEmpty() ? base.tags() : List.of(tags.split("\\|")), cents, costOf(cost, current, base, cents,
                        language),
                base.active());
    }

    /** A refusal's text in the language, as the presentation words it. */
    static String textOf(ApiException refused, String language) {
        return new Message(ApiErrorKeys.keyOf(refused.code()), new LinkedHashMap<String, Object>(refused.params())).in(
                language);
    }

    /**
     * Reais, as the request's language types them ({@link TypedNumbers}), else in either convention: a spreadsheet is
     * in its author's ({@code 1.234,56} and {@code 1,234.56} both read; {@code 1.234} as the request's language does).
     */
    static int money(String text, String language) {
        var cents = TypedNumbers.cents(text, language);
        for (var other = CONVENTIONS.iterator(); cents == null && other.hasNext();) {
            cents = TypedNumbers.cents(text, other.next());
        }
        if (cents == null) {
            throw new ApiException(CatalogStructs.Error.PRICE_INVALID);
        }
        return cents;
    }

    /** A key the line names, or the refusal of a record it cannot be. */
    private static long key(String text, CatalogStructs.Error missing) {
        try {
            return Long.parseLong(text.strip());
        } catch (NumberFormatException _) {
            throw new ApiException(missing);
        }
    }

    /** A record of the file: its cells, trimmed, and the line it starts at. */
    record Cells(List<String> cells, int line) {

        /** The cell of a column; empty past the line's last. */
        String get(int column) {
            return column < this.cells.size() ? this.cells.get(column) : "";
        }
    }

    /**
     * The file's records, by FastCSV: the separator the header uses most ({@code ;} or {@code ,}), double quotes around
     * a cell (a separator or a line break inside it) and doubled inside it, a line with fewer cells read as empty ones,
     * blank lines skipped (a line of separators only is a record, with every cell empty).
     */
    static List<Cells> records(String csv) {
        var firstLine = csv.lines()
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse("");
        var separator = count(firstLine, ';') >= count(firstLine, ',') ? ';' : ',';
        var reader = CsvReader.builder()
                .fieldSeparator(separator)
                .skipEmptyLines(true)
                .missingFieldStrategy(FieldMismatchStrategy.IGNORE)
                .extraFieldStrategy(FieldMismatchStrategy.IGNORE)
                .allowUnclosedQuote(true)
                .ofCsvRecord(csv);
        var records = new ArrayList<Cells>();
        for (var read : reader) {
            var cells = read.getFields()
                    .stream()
                    .map(String::strip)
                    .toList();
            if (cells.size() > 1 || !cells.get(0)
                    .isEmpty()) {
                records.add(new Cells(cells, (int) read.getStartingLineNumber()));
            }
        }
        return records;
    }

    private static long count(String text, char c) {
        return text.chars()
                .filter(each -> each == c)
                .count();
    }

    private static void pause() {
        var millis = Pace.millis(LINE_MILLIS);
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException _) {
                Thread.currentThread()
                        .interrupt();
            }
        }
    }

    /** The cost typed; when none, the current one, or 60% of the price for a new product. */
    private static Integer costOf(String typed, Product current, Fields base, Integer cents, String language) {
        if (!typed.isEmpty()) {
            return money(typed, language);
        }
        return current == null ? (Integer) (int) Math.round(cents * 0.6) : base.cost();
    }
}
