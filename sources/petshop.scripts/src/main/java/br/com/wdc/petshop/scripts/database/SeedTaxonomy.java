package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_BREED;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SPECIES;

import java.util.ArrayList;
import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The species and the breeds of the TypeScript pet shop's seed ({@code taxonomy.ts}): 6 species, 126 breeds, each text
 * in the three languages. Loaded in batches, every column at once.
 */
final class SeedTaxonomy {

    /** A species of the seed: its share of the generated pets, and its coats. */
    record Species(String id, Text name, int share, List<Text> coats) {
    }

    /** A breed of the seed, with its typical size. */
    record Breed(long id, String speciesId, Text group, Text name, String size) {
    }

    /** The species and breeds of {@code seed/taxonomy.json}, and the group of the mixed breeds. */
    record Taxonomy(List<Species> species, List<Breed> breeds, Text srdGroup) {

        private static Taxonomy instance;

        static synchronized Taxonomy get() {
            if (instance == null) {
                var json = SeedData.table("taxonomy");
                var species = new ArrayList<Species>();
                for (var element : json.getAsJsonArray("species")) {
                    var row = element.getAsJsonObject();
                    var coats = new ArrayList<Text>();
                    row.getAsJsonArray("coats")
                            .forEach(coat -> coats.add(Text.of(coat.getAsJsonObject())));
                    species.add(new Species(row.get("id")
                            .getAsString(), Text.of(row.getAsJsonObject("name")),
                            row.get("share")
                                    .getAsInt(),
                            List.copyOf(coats)));
                }
                var breeds = new ArrayList<Breed>();
                for (var element : json.getAsJsonArray("breeds")) {
                    var row = element.getAsJsonObject();
                    breeds.add(new Breed(row.get("id")
                            .getAsLong(),
                            row.get("speciesId")
                                    .getAsString(),
                            Text.of(row.getAsJsonObject("group")), Text.of(row.getAsJsonObject("name")), row.get("size")
                                    .getAsString()));
                }
                instance = new Taxonomy(List.copyOf(species), List.copyOf(breeds),
                        Text.of(json.getAsJsonObject("srdGroup")));
            }
            return instance;
        }

        Species species(String id) {
            return this.species.stream()
                    .filter(candidate -> candidate.id()
                            .equals(id))
                    .findFirst()
                    .orElseThrow();
        }
    }

    private SeedTaxonomy() {
    }

    /** Loads them; answers how many species and breeds. */
    static int[] load(DSLContext dsl) {
        var taxonomy = Taxonomy.get();

        var species = dsl.insertInto(EN_SPECIES, EN_SPECIES.ID, EN_SPECIES.NAME, EN_SPECIES.NAME_PT,
                EN_SPECIES.NAME_IT);
        for (var row : taxonomy.species()) {
            species = species.values(row.id(), row.name()
                    .en(),
                    row.name()
                            .pt(),
                    row.name()
                            .it());
        }
        species.execute();

        var breeds = dsl.insertInto(EN_BREED, EN_BREED.ID, EN_BREED.SPECIES_ID, EN_BREED.BREED_GROUP,
                EN_BREED.BREED_GROUP_PT, EN_BREED.BREED_GROUP_IT, EN_BREED.NAME, EN_BREED.NAME_PT, EN_BREED.NAME_IT,
                EN_BREED.SIZE);
        for (var row : taxonomy.breeds()) {
            breeds = breeds.values(row.id(), row.speciesId(), row.group()
                    .en(),
                    row.group()
                            .pt(),
                    row.group()
                            .it(),
                    row.name()
                            .en(),
                    row.name()
                            .pt(),
                    row.name()
                            .it(),
                    row.size());
        }
        breeds.execute();
        dsl.execute("SELECT setval('sq_breed', (SELECT max(id) FROM en_breed))");
        return new int[] { taxonomy.species()
                .size(),
                taxonomy.breeds()
                        .size() };
    }
}
