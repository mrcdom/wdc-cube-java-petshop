package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportError;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportProgress;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportResult;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.i18n.ApiErrorKeys;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.PetshopMessages;

/**
 * Imports products from a spreadsheet, as the TypeScript pet shop does: a header ({@code sku;name;category;price;cost;
 * supplier;ean;tags}; {@code ;} or {@code ,}, double quotes; name, category and price required), then a product a line:
 * with a SKU, that product changes, an empty column keeping its value; with none, a product is registered (cost 60% of
 * the price, supplier 1, when absent). Prices in reais, with a comma or a dot; category and supplier by key; tags
 * separated by {@code |}. A line's errors do not stop the others: they come in the result, in the request's language.
 * It reports each line done, at the demo's pace (pet shop D42); a caller who no longer wants the answer stops it, and
 * nothing it wrote stays.
 */
public final class ProductImportImpl implements ApiImpl<ProductImport, ImportResult> {

    /** How long a line takes at the demo's pace, in milliseconds. */
    static final int LINE_MILLIS = 40;

    @Override
    public ImportResult run(ProductImport action, ApiContext context) {
        context.requireRole(ProductImport.ROLES);
        var text = action.file() == null || action.file()
                .csv() == null ? ""
                        : action.file()
                                .csv();
        var lines = Arrays.stream(text.replaceFirst("^﻿", "")
                .split("\\r?\\n"))
                .filter(line -> !line.isBlank())
                .toList();
        if (lines.isEmpty()) {
            throw new ApiException(CatalogStructs.Error.FILE_EMPTY);
        }
        var separator = count(lines.get(0), ';') >= count(lines.get(0), ',') ? ';' : ',';
        var header = cells(lines.get(0), separator).stream()
                .map(cell -> cell.toLowerCase(java.util.Locale.ROOT))
                .toList();
        for (var required : List.of("name", "category", "price")) {
            if (!header.contains(required)) {
                throw new ApiException(CatalogStructs.Error.COLUMN_MISSING, Map.of("column", required));
            }
        }
        var ambient = PetshopAmbients.of(context);
        var categories = AuxCategoryTree.read(ambient);
        var reader = new AuxProductFieldsReader(ambient);
        var registration = new AuxProductRegistration(ambient);
        var products = ProductRepository.BEAN.get()
                .with(ambient);
        var bySku = new HashMap<String, Product>();
        var total = products.count(new ProductCriteria());
        for (var offset = 0; offset < total; offset += 1000) {
            products.fetch(new ProductCriteria().withProjection(AuxProductRows.recordProjection()), offset, 1000)
                    .forEach(product -> bySku.put(product.sku(), product));
        }
        var language = PetshopMessages.language(context.language());
        var progress = context.progress(action);
        var rows = lines.size() - 1;
        var created = 0;
        var updated = 0;
        var errors = new ArrayList<ImportError>();
        progress.report(new ImportProgress(0, rows));
        for (var index = 1; index < lines.size(); index++) {
            if (!progress.wanted()) {
                throw new ApiException(Api.Error.UNAVAILABLE);
            }
            pause();
            var cells = cells(lines.get(index), separator);
            var line = new LinkedHashMap<String, String>();
            for (var column = 0; column < header.size(); column++) {
                line.put(header.get(column), column < cells.size() ? cells.get(column) : "");
            }
            try {
                var sku = line.getOrDefault("sku", "");
                var current = sku.isEmpty() ? null : bySku.get(sku);
                if (!sku.isEmpty() && current == null) {
                    throw new ApiException(CatalogStructs.Error.SKU_MISSING, Map.of("sku", sku));
                }
                var fields = fieldsOf(line, current);
                if (current != null) {
                    var next = reader.read(fields, current.id(), categories);
                    registration.update(current, next);
                    bySku.put(sku, next.withSku(sku));
                    updated++;
                } else {
                    registration.insert(reader.read(fields, null, categories));
                    created++;
                }
            } catch (ApiException refused) {
                errors.add(new ImportError(index + 1, textOf(refused, language)));
            }
            progress.report(new ImportProgress(index, rows));
        }
        return new ImportResult(created, updated, List.copyOf(errors));
    }

    /** A line's fields: a new product's, or the current one's with the columns the line fills. */
    private static Fields fieldsOf(Map<String, String> line, Product current) {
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
        var cents = price.isEmpty() ? base.price() : money(price);
        return new Fields(name.isEmpty() ? base.name() : name, ean.isEmpty() ? base.ean() : ean,
                category.isEmpty() ? base.categoryId() : number(category), supplier.isEmpty() ? base.supplierId()
                        : number(supplier),
                tags.isEmpty() ? base.tags() : List.of(tags.split("\\|")), cents, cost.isEmpty() ? current == null
                        ? (int) Math.round(cents * 0.6)
                        : base.cost() : money(cost),
                base.active());
    }

    /** A refusal's text in the language, as the presentation words it. */
    static String textOf(ApiException refused, String language) {
        return new Message(ApiErrorKeys.keyOf(refused.code()), new LinkedHashMap<String, Object>(refused.params())).in(
                language);
    }

    /** Reais, with a comma or a dot for the cents: {@code 1.234,56}, {@code 12.5}. */
    static int money(String text) {
        var clean = text.strip();
        var normalized = clean.contains(",") ? clean.replace(".", "")
                .replace(',', '.') : clean;
        try {
            return (int) Math.round(Double.parseDouble(normalized) * 100);
        } catch (NumberFormatException wrong) {
            throw new ApiException(CatalogStructs.Error.PRICE_INVALID);
        }
    }

    private static long number(String text) {
        try {
            return Long.parseLong(text.strip());
        } catch (NumberFormatException wrong) {
            throw new ApiException(CatalogStructs.Error.PRICE_INVALID);
        }
    }

    /** A line's cells, by the separator, double quotes around a cell and doubled inside it. */
    static List<String> cells(String line, char separator) {
        var cells = new ArrayList<String>();
        var cell = new StringBuilder();
        var quoted = false;
        for (var i = 0; i < line.length(); i++) {
            var c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == separator) {
                cells.add(cell.toString()
                        .strip());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString()
                .strip());
        return cells;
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
            } catch (InterruptedException interrupted) {
                Thread.currentThread()
                        .interrupt();
            }
        }
    }
}
