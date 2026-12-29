package br.com.wdc.petshop.scripts.database;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The seed's data tables: the vocabulary the TypeScript pet shop's generation draws from, written once from its sources
 * into this package's resources ({@code seed/<name>.json}), which are the source from then on
 * ({@code docs/development.md}).
 */
final class SeedData {

    private SeedData() {
    }

    /** The table {@code name}: {@code seed/<name>.json}. */
    static JsonObject table(String name) {
        var resource = "seed/" + name + ".json";
        try (var in = SeedData.class.getResourceAsStream("/br/com/wdc/petshop/scripts/" + resource)) {
            if (in == null) {
                throw new IllegalStateException("No seed table " + resource);
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /** A text in the three languages: {@code {en, pt, it}}. */
    record Text(String en, String pt, String it) {

        static Text of(JsonObject json) {
            return new Text(json.get("en")
                    .getAsString(),
                    json.get("pt")
                            .getAsString(),
                    json.get("it")
                            .getAsString());
        }
    }
}
