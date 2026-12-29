package br.com.wdc.petshop.scripts.database;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The seed's vocabulary of names (the TypeScript seed's {@code names.ts}): people's and pets' names, and the
 * suppliers' and the brands' words. Read from {@code seed/names.json}; the CEPs are the domain's
 * ({@code CepDirectory}).
 */
final class SeedNames {

    final List<String> firstNamesF;

    final List<String> firstNamesM;

    final List<String> lastNames;

    final List<String> petNamesM;

    final List<String> petNamesF;

    /** The products' brands. */
    final List<String> brands;

    /** The suppliers' names: a prefix, a core and a company type. */
    final List<String> supplierPrefixes;

    final List<String> supplierCores;

    private static SeedNames instance;

    static synchronized SeedNames get() {
        if (instance == null) {
            instance = new SeedNames(SeedData.table("names"));
        }
        return instance;
    }

    private SeedNames(JsonObject json) {
        this.firstNamesF = strings(json.getAsJsonArray("FIRST_NAMES_F"));
        this.firstNamesM = strings(json.getAsJsonArray("FIRST_NAMES_M"));
        this.lastNames = strings(json.getAsJsonArray("LAST_NAMES"));
        this.petNamesM = strings(json.getAsJsonArray("PET_NAMES_M"));
        this.petNamesF = strings(json.getAsJsonArray("PET_NAMES_F"));
        this.brands = strings(json.getAsJsonArray("BRANDS"));
        this.supplierPrefixes = strings(json.getAsJsonArray("SUPPLIER_PREFIXES"));
        this.supplierCores = strings(json.getAsJsonArray("SUPPLIER_CORES"));
    }

    static List<String> strings(JsonArray array) {
        return array.asList()
                .stream()
                .map(JsonElement::getAsString)
                .toList();
    }
}
