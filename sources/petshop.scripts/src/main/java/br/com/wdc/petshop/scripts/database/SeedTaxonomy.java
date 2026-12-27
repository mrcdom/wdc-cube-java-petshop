package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_BREED;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SPECIES;

import org.jooq.DSLContext;

import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The species and the breeds of the TypeScript pet shop's seed ({@code taxonomy.ts}): 6 species, 126 breeds, each text
 * in the three languages. Loaded in batches, every column at once.
 */
final class SeedTaxonomy {

    private SeedTaxonomy() {
    }

    /** Loads them; answers how many species and breeds. */
    static int[] load(DSLContext dsl) {
        var taxonomy = SeedData.table("taxonomy");

        var species = dsl.insertInto(EN_SPECIES, EN_SPECIES.ID, EN_SPECIES.NAME, EN_SPECIES.NAME_PT, EN_SPECIES.NAME_IT);
        var speciesCount = 0;
        for (var element : taxonomy.getAsJsonArray("species")) {
            var row = element.getAsJsonObject();
            var name = Text.of(row.getAsJsonObject("name"));
            species = species.values(row.get("id")
                    .getAsString(), name.en(), name.pt(), name.it());
            speciesCount++;
        }
        species.execute();

        var breeds = dsl.insertInto(EN_BREED, EN_BREED.ID, EN_BREED.SPECIES_ID, EN_BREED.BREED_GROUP,
                EN_BREED.BREED_GROUP_PT, EN_BREED.BREED_GROUP_IT, EN_BREED.NAME, EN_BREED.NAME_PT, EN_BREED.NAME_IT,
                EN_BREED.SIZE);
        var breedCount = 0;
        for (var element : taxonomy.getAsJsonArray("breeds")) {
            var row = element.getAsJsonObject();
            var group = Text.of(row.getAsJsonObject("group"));
            var name = Text.of(row.getAsJsonObject("name"));
            breeds = breeds.values(row.get("id")
                    .getAsLong(),
                    row.get("speciesId")
                            .getAsString(),
                    group.en(), group.pt(), group.it(), name.en(), name.pt(), name.it(), row.get("size")
                            .getAsString());
            breedCount++;
        }
        breeds.execute();
        dsl.execute("SELECT setval('sq_breed', (SELECT max(id) FROM en_breed))");
        return new int[] { speciesCount, breedCount };
    }
}
