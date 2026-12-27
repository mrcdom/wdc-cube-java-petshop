package br.com.wdc.petshop.scripts.database;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * The seed's vocabulary of names (the TypeScript seed's {@code names.ts}): people's and pets' names, streets and
 * districts, and each unit's CEP range and area code. Read from {@code seed/names.json}.
 */
final class SeedNames {

    /** A unit's CEP range (the first five digits), its area code, city and state. */
    record CepRange(int from, int to, String ddd, String city, String state) {
    }

    final List<String> firstNamesF;

    final List<String> firstNamesM;

    final List<String> lastNames;

    final List<String> petNamesM;

    final List<String> petNamesF;

    final List<String> streets;

    /** The products' brands. */
    final List<String> brands;

    /** The suppliers' names: a prefix, a core and a company type. */
    final List<String> supplierPrefixes;

    final List<String> supplierCores;

    /** By unit id. */
    final Map<Integer, List<String>> districts = new TreeMap<>();

    /** By unit id, in the unit's order. */
    final Map<Integer, CepRange> cepRanges = new TreeMap<>();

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
        this.streets = strings(json.getAsJsonArray("STREETS"));
        this.brands = strings(json.getAsJsonArray("BRANDS"));
        this.supplierPrefixes = strings(json.getAsJsonArray("SUPPLIER_PREFIXES"));
        this.supplierCores = strings(json.getAsJsonArray("SUPPLIER_CORES"));
        for (var entry : json.getAsJsonObject("DISTRICTS")
                .entrySet()) {
            this.districts.put(Integer.valueOf(entry.getKey()), strings(entry.getValue()
                    .getAsJsonArray()));
        }
        for (var entry : json.getAsJsonObject("CEP_RANGES")
                .entrySet()) {
            var range = entry.getValue()
                    .getAsJsonObject();
            this.cepRanges.put(Integer.valueOf(entry.getKey()), new CepRange(range.get("from")
                    .getAsInt(),
                    range.get("to")
                            .getAsInt(),
                    range.get("ddd")
                            .getAsString(),
                    range.get("city")
                            .getAsString(),
                    range.get("state")
                            .getAsString()));
        }
    }

    static List<String> strings(JsonArray array) {
        return array.asList()
                .stream()
                .map(element -> element.getAsString())
                .toList();
    }

    /** A CEP's street and district (the seed's {@code cep.ts}); {@code null} outside the units' ranges. */
    String[] cepInfo(String cep) {
        if (cep.length() != 8) {
            return null;
        }
        var prefix = Integer.parseInt(cep.substring(0, 5));
        for (var entry : this.cepRanges.entrySet()) {
            var range = entry.getValue();
            if (prefix < range.from() || prefix > range.to()) {
                continue;
            }
            var districtsOfUnit = this.districts.get(entry.getKey());
            var hash = SeedRng.unsignedHash(cep);
            return new String[] { this.streets.get((int) (hash % this.streets.size())),
                    districtsOfUnit.get(Math.floorDiv(prefix, 7) % districtsOfUnit.size()) };
        }
        return null;
    }
}
