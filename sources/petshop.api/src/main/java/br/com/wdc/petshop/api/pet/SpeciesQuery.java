package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/** The species, by name in the request's language, with their breed and pet counts. */
public final class SpeciesQuery implements ApiAction<SpeciesQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param species the species
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<SpeciesRow> species, ApiTiming timing) {
    }

    /**
     * A species, with its breed and pet counts
     *
     * @param id the species (dog, cat...)
     * @param name its name, in the request's language
     * @param breedCount how many breeds it has
     * @param petCount how many pets it has
     */
    @Schema(description = "A species, with its breed and pet counts")
    public record SpeciesRow(
            @Schema(description = "The species (dog, cat...)") String id,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "How many breeds it has") Integer breedCount,
            @Schema(description = "How many pets it has") Integer petCount) {

        public static final JsonCodec<SpeciesRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SpeciesRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.STRING.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("breedCount");
                Codecs.INT.write(out, value.breedCount);
                out.name("petCount");
                Codecs.INT.write(out, value.petCount);
                out.endObject();
            }

            @Override
            public SpeciesRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String id = null;
                String name = null;
                Integer breedCount = null;
                Integer petCount = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "breedCount" -> breedCount = Codecs.INT.read(in);
                    case "petCount" -> petCount = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SpeciesRow(id, name, breedCount, petCount);
            }
        };
    }

    /** {@code GET /species}. */
    public static final class Contract extends ActionContract<SpeciesQuery, List<SpeciesRow>, Outcome> {


        private Contract() {
            super(HttpMethod.GET, "/species", "pet",
                    "The species",
                    ActionAnswer.listOf(SpeciesRow.CODEC, SpeciesRow.class));
        }

        @Override
        protected void write(ActionRequest request, SpeciesQuery action) {
            // the action has no parameters
        }

        @Override
        protected SpeciesQuery read(ActionRequest request) {
            return new SpeciesQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<SpeciesRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
